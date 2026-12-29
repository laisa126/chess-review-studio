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
  excellent: 0.02,
  good: 0.05,
  inaccuracy: 0.1,
  mistake: 0.2,
};

export const CLASSIFICATION_META: Record<
  Classification,
  { label: string; symbol: string; color: string; severity: number }
> = {
  // Colours/glyphs of the official published classification icon set
  // (Brilliant #26c2a3, Great #749bbf, Tricky #7a66f4, Best/Excellent/
  // Forced #81b64c, Good #95b776, Book #d5a47d, Inaccuracy #f7c631,
  // Mistake #ffa459, Miss #ff7769, Blunder #fa412d). Badge rendering
  // uses ClassificationIcon; `symbol` remains for inline text contexts
  // (graph labels, move list fallbacks).
  brilliant: { label: 'Brilliant', symbol: '!!', color: '#26c2a3', severity: 0 },
  great: { label: 'Great', symbol: '!', color: '#749bbf', severity: 0 },
  tricky: { label: 'Tricky', symbol: '!?', color: '#7a66f4', severity: 2 },
  best: { label: 'Best', symbol: '\u2605', color: '#81b64c', severity: 0 },
  excellent: { label: 'Excellent', symbol: '\ud83d\udc4d', color: '#81b64c', severity: 1 },
  good: { label: 'Good', symbol: '\u2713', color: '#95b776', severity: 2 },
  book: { label: 'Book', symbol: '\ud83d\udcd6', color: '#d5a47d', severity: 0 },
  inaccuracy: { label: 'Inaccuracy', symbol: '?!', color: '#f7c631', severity: 3 },
  mistake: { label: 'Mistake', symbol: '?', color: '#ffa459', severity: 4 },
  miss: { label: 'Miss', symbol: '\u2716', color: '#ff7769', severity: 4 },
  blunder: { label: 'Blunder', symbol: '??', color: '#fa412d', severity: 5 },
  forced: { label: 'Forced', symbol: '\u2794', color: '#81b64c', severity: 0 },
  none: { label: 'Not analyzed', symbol: '\u00b7', color: '#7c858b', severity: 0 },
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

/** Outcome band from the mover's expected points: 0 losing, 1 equal, 2 winning. */
export function outcomeBand(expectedPoints: number): number {
  if (expectedPoints < 0.4) return 0;
  if (expectedPoints <= 0.6) return 1;
  return 2;
}

/**
 * Base band from expected-points loss using the cutoffs Chess.com
 * publishes for Classification V2 (Excellent <=0.02, Good <=0.05,
 * Inaccuracy <=0.10, Mistake <=0.20), widened by the rating factor.
 * The engine's top move is labelled best by the caller.
 */
export function expectedBandLabel(expectedLoss: number, factor = 1): Classification {
  if (expectedLoss <= 0) return 'best';
  if (expectedLoss <= 0.02 * factor) return 'excellent';
  if (expectedLoss <= 0.05 * factor) return 'good';
  if (expectedLoss <= 0.1 * factor) return 'inaccuracy';
  if (expectedLoss <= 0.2 * factor) return 'mistake';
  return 'blunder';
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

/**
 * Does this move create a concrete tactical problem (the published
 * Tricky ingredients): a sound sacrifice, a check, or a fork?
 */
function threatMove(fen: string, uci: string | undefined): boolean {
  if (!uci || !/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(uci)) return false;
  try {
    if (isSacrificeMove(fen, uci, [])) return true;
    const chess = new Chess(fen);
    const from = uci.slice(0, 2) as Square;
    const to = uci.slice(2, 4) as Square;
    const moving = chess.get(from);
    const move = chess.move({ from, to, promotion: (uci[4] as PieceSymbol | undefined) ?? 'q' });
    if (!move) return false;
    if (move.san.includes('+') || move.san.includes('#')) return true;
    if (!moving || moving.type === 'k') return false;
    const parts = chess.fen().split(' ');
    parts[1] = move.color;
    const attacker = new Chess(parts.join(' '));
    const targets = attacker
      .moves({ square: to, verbose: true })
      .map((reply) => attacker.get(reply.to))
      .filter((piece): piece is NonNullable<typeof piece> => Boolean(piece) && piece!.color !== move.color);
    if (targets.length < 2) return false;
    const values: Record<PieceSymbol, number> = { p: 1, n: 3, b: 3.15, r: 5, q: 9, k: 100 };
    const nonKing = targets.filter((piece) => piece.type !== 'k');
    return (
      moving.type === 'p' ||
      targets.some((piece) => piece.type === 'k') ||
      nonKing.filter((piece) => values[piece.type] >= 3).length >= 2
    );
  } catch {
    return false;
  }
}

/** A non-capture step backwards towards the mover's home rank. */
function isRetreatMove(fen: string, uci: string | undefined): boolean {
  if (!uci || !/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(uci)) return false;
  try {
    const chess = new Chess(fen);
    const from = uci.slice(0, 2) as Square;
    const moving = chess.get(from);
    if (!moving || moving.type === 'p' || moving.type === 'k') return false;
    const move = chess.move({ from, to: uci.slice(2, 4) as Square, promotion: (uci[4] as PieceSymbol | undefined) ?? 'q' });
    if (!move || move.isCapture()) return false;
    const fromRank = Number(uci[1]);
    const toRank = Number(uci[3]);
    return moving.color === 'w' ? toRank < fromRank : toRank > fromRank;
  } catch {
    return false;
  }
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

  // Brilliant is deliberately strict: top engine move, sound outcome,
  // not already completely winning, and a meaningful capturable
  // material offer (a plain mate is Best/Great, not Brilliant).
  const sacrifice = isSacrificeMove(parent.fen, node.uci, parent.analysis.best?.pv ?? []);
  if (
    isTop &&
    sacrifice &&
    expectedLoss <= threshold.excellent &&
    afterExpected >= 0.45 &&
    beforeExpected <= 0.9
  ) {
    return { classification: 'brilliant', evalLoss, expectedLoss, isTopEngineMove: true, onlyMove };
  }

  // A Great move must be uniquely important. MultiPV provides objective proof
  // that the runner-up loses a meaningful amount of expected score.
  if (isTop && expectedLoss <= threshold.excellent && parent.analysis.lines.length >= 2) {
    const runnerUp = parent.analysis.lines[1]?.eval ?? null;
    const runnerUpExpected = moverExpected(runnerUp, node.color);
    const uniquenessGap = moverExpected(parent.analysis.lines[0]?.eval ?? null, node.color) - runnerUpExpected;
    const outcomeSwing =
      outcomeBand(runnerUpExpected) < outcomeBand(beforeExpected) && uniquenessGap >= 0.05;
    if (uniquenessGap >= 0.08 || outcomeSwing) {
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
  const missedWin =
    !isTop && expectedLoss >= threshold.good && beforeExpected >= 0.65 && afterExpected >= 0.4 && afterExpected < 0.6;
  if (missedMate || missedTactic || missedWin) {
    return { classification: 'miss', evalLoss, expectedLoss, isTopEngineMove: isTop, onlyMove };
  }

  // Tricky: a Good/Inaccuracy sacrifice or tactical threat (fork/check)
  // that is not a retreat or simple recapture, and not the same kind of
  // threat as the engine's own best move.
  const isRecapture = Boolean(
    node.uci &&
      parent.uci &&
      node.uci.slice(2, 4) === parent.uci.slice(2, 4) &&
      node.san?.includes('x') &&
      parent.san?.includes('x'),
  );
  const tricky =
    expectedLoss > threshold.excellent &&
    expectedLoss <= threshold.inaccuracy &&
    !isTop &&
    threatMove(parent.fen, node.uci) &&
    !threatMove(parent.fen, bestUci) &&
    !isRecapture &&
    !isRetreatMove(parent.fen, node.uci);

  let classification: Classification;
  if (isTop) classification = 'best';
  else if (tricky) classification = 'tricky';
  else classification = expectedBandLabel(expectedLoss, factor);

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
