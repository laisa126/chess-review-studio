import { Chess, type Color, type PieceSymbol, type Square } from 'chess.js';
import type { Classification, EngineEval, GameNode, GameRecord } from '../types';
import { isKnownBookPrefix } from './openings';
import { isSacrificeMove } from './tactics';
import { pathToNode } from './gameModel';

export interface ClassificationThresholds {
  best: number;
  excellent: number;
  good: number;
  inaccuracy: number;
  mistake: number;
}

/** Expected-score-loss thresholds. They are multiplied by a rating factor. */
export const BASE_THRESHOLDS: ClassificationThresholds = {
  best: 0.006,
  excellent: 0.022,
  good: 0.055,
  inaccuracy: 0.105,
  mistake: 0.205,
};

export const CLASSIFICATION_META: Record<
  Classification,
  { label: string; symbol: string; color: string; severity: number }
> = {
  brilliant: { label: 'Brilliant', symbol: '!!', color: '#1fb6aa', severity: 0 },
  great: { label: 'Great', symbol: '!', color: '#55a6d9', severity: 0 },
  best: { label: 'Best', symbol: '★', color: '#79b64c', severity: 0 },
  excellent: { label: 'Excellent', symbol: '!', color: '#8dbd55', severity: 1 },
  good: { label: 'Good', symbol: '✓', color: '#96a0a7', severity: 2 },
  book: { label: 'Book', symbol: '⌁', color: '#b49b78', severity: 0 },
  inaccuracy: { label: 'Inaccuracy', symbol: '?!', color: '#e9b949', severity: 3 },
  mistake: { label: 'Mistake', symbol: '?', color: '#e99042', severity: 4 },
  miss: { label: 'Miss', symbol: '○', color: '#dc7ba5', severity: 4 },
  blunder: { label: 'Blunder', symbol: '??', color: '#e05a4f', severity: 5 },
  forced: { label: 'Forced', symbol: '□', color: '#9aa5ad', severity: 0 },
  none: { label: 'Not analyzed', symbol: '·', color: '#7c858b', severity: 0 },
};

/** White's expected game score (win + half draw) in [0, 1]. */
export function expectedScoreWhite(evaluation: EngineEval | null): number {
  if (!evaluation) return 0.5;
  if (evaluation.wdl) return clamp(evaluation.wdl.win + evaluation.wdl.draw * 0.5, 0, 1);
  if (evaluation.mate !== null) return evaluation.mate > 0 ? 1 : 0;
  // Logistic approximation calibrated in centipawns. This is documented as our
  // own model; it is not Chess.com's proprietary win-probability formula.
  const cp = clamp(evaluation.cp ?? 0, -1800, 1800);
  return 1 / (1 + 10 ** (-cp / 400));
}

export function moverExpected(evaluation: EngineEval | null, mover: Color): number {
  const white = expectedScoreWhite(evaluation);
  return mover === 'w' ? white : 1 - white;
}

export function evaluationToCp(evaluation: EngineEval | null): number {
  if (!evaluation) return 0;
  if (evaluation.mate !== null) return evaluation.mate > 0 ? 100_000 : -100_000;
  return evaluation.cp ?? 0;
}

function ratingFactor(rating: number | null): number {
  if (rating === null) return 1;
  if (rating < 900) return 1.22;
  if (rating < 1300) return 1.12;
  if (rating < 1900) return 1;
  if (rating < 2300) return 0.94;
  return 0.9;
}

function tacticalBestMove(parent: GameNode, bestUci: string | undefined): boolean {
  if (!bestUci || !/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(bestUci)) return false;
  try {
    const chess = new Chess(parent.fen);
    const move = chess.move({
      from: bestUci.slice(0, 2) as Square,
      to: bestUci.slice(2, 4) as Square,
      promotion: (bestUci[4] as PieceSymbol | undefined) ?? 'q',
    });
    return Boolean(move && (move.isCapture() || move.san.includes('+') || move.san.includes('#') || move.isPromotion()));
  } catch {
    return false;
  }
}

function isMissedMate(before: EngineEval | null, after: EngineEval | null, mover: Color): boolean {
  if (before?.mate === null || before?.mate === undefined) return false;
  const moverHadMate = mover === 'w' ? before.mate > 0 : before.mate < 0;
  if (!moverHadMate) return false;
  if (after?.mate === null || after?.mate === undefined) return true;
  const afterMateForOpponent = mover === 'w' ? after.mate < 0 : after.mate > 0;
  if (afterMateForOpponent) return false; // handing the opponent mate is a Blunder, not a Miss
  return mover === 'w' ? after.mate <= 0 : after.mate >= 0;
}

export interface MoveClassificationResult {
  classification: Classification;
  evalLoss: number;
  expectedLoss: number;
  isTopEngineMove: boolean;
  onlyMove: boolean;
}

/** Classify one already-analysed move using before/after engine results. */
export function classifyMove(game: GameRecord, nodeId: string): MoveClassificationResult {
  const node = game.nodes[nodeId];
  const parent = node?.parentId ? game.nodes[node.parentId] : null;
  if (!node || !parent || !node.analysis || !parent.analysis || !node.uci) {
    return { classification: 'none', evalLoss: 0, expectedLoss: 0, isTopEngineMove: false, onlyMove: false };
  }

  const beforeEval = parent.analysis.evalWhite;
  const afterEval = node.analysis.evalWhite;
  const bestUci = parent.analysis.best?.pv[0];
  const isTop = Boolean(bestUci && bestUci === node.uci);
  const beforeExpected = moverExpected(beforeEval, node.color);
  const afterExpected = moverExpected(afterEval, node.color);
  const expectedLoss = Math.max(0, beforeExpected - afterExpected);

  const cpBefore = evaluationToCp(beforeEval);
  const cpAfter = evaluationToCp(afterEval);
  const rawCpLoss = node.color === 'w' ? cpBefore - cpAfter : cpAfter - cpBefore;
  const evalLoss = Math.max(0, Math.min(100_000, rawCpLoss));

  let legalMoves = 2;
  try {
    legalMoves = new Chess(parent.fen).moves().length;
  } catch {
    // The imported position was already validated; this is only a fallback.
  }
  const onlyMove = legalMoves === 1;

  const path = pathToNode(game, nodeId);
  const sans = path.slice(1).map((item) => item.san).filter((san): san is string => Boolean(san));
  const originalPly = game.originalNodeIds.indexOf(nodeId);
  const inBook =
    node.isMainLine &&
    originalPly > 0 &&
    originalPly <= 16 &&
    expectedLoss <= 0.03 &&
    isKnownBookPrefix(sans);
  if (inBook) {
    return { classification: 'book', evalLoss, expectedLoss, isTopEngineMove: isTop, onlyMove };
  }

  if (onlyMove) {
    return { classification: 'forced', evalLoss, expectedLoss, isTopEngineMove: isTop, onlyMove };
  }

  const rating = node.color === 'w' ? game.meta.whiteRating : game.meta.blackRating;
  const factor = ratingFactor(rating);
  const threshold = {
    best: BASE_THRESHOLDS.best * factor,
    excellent: BASE_THRESHOLDS.excellent * factor,
    good: BASE_THRESHOLDS.good * factor,
    inaccuracy: BASE_THRESHOLDS.inaccuracy * factor,
    mistake: BASE_THRESHOLDS.mistake * factor,
  };

  // Brilliant is deliberately strict: top engine move, sound outcome, not book,
  // beyond the opening, and a meaningful capturable material offer.
  const branchPly = path.length - 1;
  const sacrifice = isSacrificeMove(parent.fen, node.uci, parent.analysis.best?.pv ?? []);
  if (
    isTop &&
    branchPly > 8 &&
    sacrifice &&
    expectedLoss <= threshold.excellent &&
    afterExpected >= 0.45
  ) {
    return { classification: 'brilliant', evalLoss, expectedLoss, isTopEngineMove: true, onlyMove };
  }

  // A Great move must be uniquely important. MultiPV provides objective proof
  // that the runner-up loses a meaningful amount of expected score.
  if (isTop && expectedLoss <= threshold.excellent && parent.analysis.lines.length >= 2) {
    const runnerUp = parent.analysis.lines[1]?.eval ?? null;
    const uniquenessGap = moverExpected(parent.analysis.lines[0]?.eval ?? null, node.color) - moverExpected(runnerUp, node.color);
    if (uniquenessGap >= 0.08 && branchPly > 6) {
      return { classification: 'great', evalLoss, expectedLoss, isTopEngineMove: true, onlyMove };
    }
  }

  // Miss means a verified tactical winning chance or forced mate was available,
  // not merely that the move was weak.
  const missedMate = isMissedMate(beforeEval, afterEval, node.color);
  const missedTactic =
    expectedLoss >= threshold.good &&
    beforeExpected >= 0.62 &&
    tacticalBestMove(parent, bestUci) &&
    !isTop;
  if (missedMate || missedTactic) {
    return { classification: 'miss', evalLoss, expectedLoss, isTopEngineMove: isTop, onlyMove };
  }

  let classification: Classification;
  if (isTop && expectedLoss <= threshold.excellent) classification = 'best';
  else if (expectedLoss <= threshold.best) classification = isTop ? 'best' : 'excellent';
  else if (expectedLoss <= threshold.excellent) classification = 'excellent';
  else if (expectedLoss <= threshold.good) classification = 'good';
  else if (expectedLoss <= threshold.inaccuracy) classification = 'inaccuracy';
  else if (expectedLoss <= threshold.mistake) classification = 'mistake';
  else classification = 'blunder';

  return { classification, evalLoss, expectedLoss, isTopEngineMove: isTop, onlyMove };
}

/** Apply classifications without mutating any existing game or node object. */
export function classifyGame(game: GameRecord, nodeIds = game.originalNodeIds.slice(1)): GameRecord {
  let current = game;
  nodeIds.forEach((nodeId) => {
    const result = classifyMove(current, nodeId);
    const node = current.nodes[nodeId];
    const parent = node?.parentId ? current.nodes[node.parentId] : null;
    if (!node) return;
    current = {
      ...current,
      nodes: {
        ...current.nodes,
        [nodeId]: {
          ...node,
          analysisBefore: parent?.analysis ?? null,
          classification: result.classification,
          evalLoss: result.evalLoss,
        },
      },
    };
  });
  return current;
}

/** Convert expected-score loss into the app's transparent 0–100 move accuracy. */
export function moveAccuracy(expectedLoss: number): number {
  return clamp(100 * Math.exp(-8.5 * Math.max(0, expectedLoss)), 0, 100);
}

function clamp(value: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, value));
}
