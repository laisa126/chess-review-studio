import { Chess, SQUARES, type PieceSymbol, type Square } from 'chess.js';
import type { GameRecord, MultiPVLine, TacticalInsight } from '../types';
import { CLASSIFICATION_META, expectedScoreWhite } from './classification';
import { detectTactics, PIECE_NAMES, PIECE_VALUES } from './tactics';
import { moveDeepDive } from './insights';
import { formatEngineEval } from '../engine/engineClient';
import { pvToSan, uciToSan } from './gameModel';

export interface CoachAlternative {
  rank: number;
  uci: string;
  san: string;
  evaluation: string;
  line: string[];
}

export interface CoachExplanation {
  headline: string;
  classification: string;
  symbol: string;
  summary: string;
  whyItMatters: string;
  bestAlternative: string | null;
  whyAlternative: string;
  opponentThreat: string;
  whatHappensNext: string;
  lesson: string;
  evaluationBefore: string;
  evaluationAfter: string;
  alternatives: CoachAlternative[];
  tactics: TacticalInsight[];
  terminalNote: string | null;
  /** Short position themes (material, castling, development, hanging pieces). */
  themes: string[];
  /** Engine-guided plan for the side that just moved. */
  plan: string;
  /** Concrete things to double-check in this position. */
  checklist: string[];
  /** Suggested follow-up questions for the coach dialogue. */
  followUps: string[];
}

function sideName(color: 'w' | 'b'): string {
  return color === 'w' ? 'White' : 'Black';
}

function materialBalance(fen: string): number {
  const chess = new Chess(fen);
  let white = 0;
  let black = 0;
  for (const square of SQUARES) {
    const piece = chess.get(square);
    if (!piece || piece.type === 'k') continue;
    if (piece.color === 'w') white += PIECE_VALUES[piece.type];
    else black += PIECE_VALUES[piece.type];
  }
  return white - black;
}

function positionSpecificMoveText(game: GameRecord, nodeId: string): string {
  const node = game.nodes[nodeId];
  const parent = node?.parentId ? game.nodes[node.parentId] : null;
  if (!node?.uci || !parent) return 'Select a move to inspect its purpose.';
  const chess = new Chess(parent.fen);
  const from = node.uci.slice(0, 2) as Square;
  const to = node.uci.slice(2, 4) as Square;
  const piece = chess.get(from);
  if (!piece) return `${sideName(node.color)} played ${node.san ?? node.uci}.`;
  let move;
  try {
    move = chess.move({
      from,
      to,
      promotion: (node.uci[4] as PieceSymbol | undefined) ?? 'q',
    });
  } catch {
    return `${sideName(node.color)} played ${node.san ?? node.uci}.`;
  }

  const facts: string[] = [];
  if (move.isKingsideCastle() || move.isQueensideCastle()) {
    facts.push('castles to connect the rooks and move the king away from the center');
  } else {
    facts.push(`moves the ${PIECE_NAMES[piece.type]} from ${from} to ${to}`);
  }
  if (move.isCapture() && move.captured) facts.push(`captures a ${PIECE_NAMES[move.captured]}`);
  if (move.san.includes('#')) facts.push('delivers checkmate');
  else if (move.san.includes('+')) facts.push('gives check');
  if (move.isPromotion()) facts.push(`promotes to a ${PIECE_NAMES[move.promotion ?? 'q']}`);
  if (['d4', 'e4', 'd5', 'e5'].includes(to)) facts.push('contests a central square');
  const homeRank = piece.color === 'w' ? '1' : '8';
  if ((piece.type === 'n' || piece.type === 'b') && from[1] === homeRank) facts.push('develops a minor piece');
  return `${sideName(node.color)} ${facts.join(', and ')}.`;
}

function classificationReason(classification: string, loss: number): string {
  const pawns = loss >= 99_000 ? 'a forced result' : `${(loss / 100).toFixed(2)} pawns of engine evaluation`;
  switch (classification) {
    case 'brilliant': return 'Stockfish confirms it as the top choice, and the move offers meaningful material without giving up the objective result.';
    case 'great': return 'It is the engine’s clear first choice; the next-best candidate loses substantial winning chances.';
    case 'tricky': return 'Stockfish preferred a different move, but this one poses a tactical problem that is hard to face over the board.';
    case 'best': return 'It matches Stockfish’s first principal variation.';
    case 'excellent': return `It stays very close to the engine’s best outcome, conceding only ${pawns}.`;
    case 'good': return `The idea is sound, though the position gives up about ${pawns} compared with best play.`;
    case 'book': return 'This position and move remain inside the app’s verified offline opening index.';
    case 'forced': return 'There was only one legal move in the position.';
    case 'inaccuracy': return `The move causes a small but measurable expected-score drop (${pawns}).`;
    case 'mistake': return `The move substantially worsens the expected result (${pawns}).`;
    case 'miss': return 'A concrete tactical chance or forced mating line was available, but this move did not use it.';
    case 'blunder': return `The move causes a decisive expected-score loss (${pawns}).`;
    default: return 'Run engine analysis to classify this move from the actual position.';
  }
}

function alternativeFromLine(fen: string, line: MultiPVLine): CoachAlternative | null {
  const uci = line.pv[0];
  if (!uci) return null;
  const san = uciToSan(fen, uci);
  if (!san) return null;
  return {
    rank: line.multipv,
    uci,
    san,
    evaluation: formatEngineEval(line.eval),
    line: pvToSan(fen, line.pv, 10),
  };
}

function terminalDescription(kind: string | null): string | null {
  switch (kind) {
    case 'checkmate': return 'The game is over by checkmate.';
    case 'stalemate': return 'The position is a draw by stalemate.';
    case 'insufficient-material': return 'The position is drawn because checkmate is impossible with the remaining material.';
    case 'fifty-move-draw': return 'The position is claimable as a draw under the fifty-move rule.';
    case 'threefold-repetition': return 'This branch has repeated the same position three times.';
    default: return null;
  }
}

export function buildCoachExplanation(game: GameRecord, nodeId: string): CoachExplanation {
  const node = game.nodes[nodeId];
  const parent = node?.parentId ? game.nodes[node.parentId] : null;
  if (!node || !parent) {
    return {
      headline: 'Starting position',
      classification: 'Ready',
      symbol: '◈',
      summary: 'Choose a move in the score or play a legal move on the board to begin exploring.',
      whyItMatters: 'The imported main line remains immutable. Any different move creates a saved branch.',
      bestAlternative: null,
      whyAlternative: 'Run a review to receive real Stockfish candidates.',
      opponentThreat: 'There is no previous move to inspect from the starting position.',
      whatHappensNext: 'The board, graph, move list, and coach will stay synchronized.',
      lesson: 'Use the engine as a verification tool: compare ideas, not only numbers.',
      evaluationBefore: formatEngineEval(node?.analysis?.evalWhite ?? null),
      evaluationAfter: formatEngineEval(node?.analysis?.evalWhite ?? null),
      alternatives: [],
      tactics: [],
      terminalNote: terminalDescription(node?.analysis?.terminalKind ?? null),
      themes: [],
      plan: 'Play a move (or open one from the score) and the coach will build a plan from the engine lines.',
      checklist: [],
      followUps: ['How did the whole game go?', 'What should I look for in this position?'],
    };
  }

  const meta = CLASSIFICATION_META[node.classification];
  const tactics = detectTactics(node, parent);
  const grandparent = parent.parentId ? game.nodes[parent.parentId] : null;
  const previousTactics = grandparent
    ? detectTactics(parent, grandparent).filter((item) => item.type !== 'capture')
    : [];
  const opponentThreat = previousTactics[0]
    ? `${sideName(parent.color)}’s previous move created a verified ${previousTactics[0].title.toLowerCase()}: ${previousTactics[0].description}`
    : parent.san
      ? `No immediate forcing tactic from ${sideName(parent.color)}’s previous move (${parent.san}) is verified by the geometry detector. Stockfish’s best candidate still defines the position’s concrete demand.`
      : 'There is no previous move to inspect from this starting position.';
  const alternatives = (parent.analysis?.lines ?? [])
    .map((line) => alternativeFromLine(parent.fen, line))
    .filter((entry): entry is CoachAlternative => Boolean(entry));
  const best = alternatives[0] ?? null;
  const playedIsBest = best?.uci === node.uci;
  const responseLine = node.analysis?.best?.pv ?? [];
  const responseSan = pvToSan(node.fen, responseLine, 6);
  const balance = materialBalance(node.fen);
  const materialText = Math.abs(balance) < 0.5
    ? 'Material is level.'
    : `${balance > 0 ? 'White' : 'Black'} is ahead by about ${Math.abs(balance).toFixed(1)} material points.`;

  const beforeExpected = expectedScoreWhite(parent.analysis?.evalWhite ?? null);
  const afterExpected = expectedScoreWhite(node.analysis?.evalWhite ?? null);
  const swing = afterExpected - beforeExpected;
  const moverSwing = node.color === 'w' ? swing : -swing;
  const balanceText = Math.abs(moverSwing) < 0.015
    ? 'The expected result is essentially unchanged.'
    : moverSwing > 0
      ? `${sideName(node.color)} improves the expected result by ${(moverSwing * 100).toFixed(1)} percentage points.`
      : `${sideName(node.color)} loses ${Math.abs(moverSwing * 100).toFixed(1)} percentage points of expected score.`;

  const tacticText = tactics[0]
    ? ` The board geometry verifies ${tactics[0].title.toLowerCase()}: ${tactics[0].description}`
    : '';
  const summary = `${positionSpecificMoveText(game, nodeId)} ${classificationReason(node.classification, node.evalLoss)}${tacticText}`;
  const bestAlternative = best?.san ?? null;
  const whyAlternative = playedIsBest
    ? `${node.san} is already Stockfish’s first choice. The displayed continuation is the engine’s main line, not a claim that another move was better.`
    : best
      ? `${best.san} preserves an evaluation of ${best.evaluation}. Its verified line begins ${best.line.join(' ')}.`
      : 'No alternative line is available yet. Analyze the preceding position to generate MultiPV candidates.';

  const whatHappensNext = responseSan.length
    ? `${sideName(node.color === 'w' ? 'b' : 'w')}’s strongest engine response is ${responseSan[0]}. A main continuation is ${responseSan.join(' ')}.`
    : node.analysis?.terminal
      ? terminalDescription(node.analysis.terminalKind) ?? 'The position is terminal.'
      : 'Analyze this position to verify the opponent’s strongest response.';

  let lesson = 'Compare the move’s expected-score change with its concrete continuation before drawing a conclusion.';
  if (['inaccuracy', 'mistake', 'miss', 'blunder'].includes(node.classification)) {
    lesson = best
      ? `Before committing, check forcing moves—checks, captures, and threats. Here, ${best.san} was the concrete resource to calculate.`
      : 'Before committing, check forcing moves—checks, captures, and threats—and verify the opponent’s reply.';
  } else if (tactics.some((item) => item.type === 'pin' || item.type === 'fork' || item.type === 'skewer')) {
    lesson = 'When a move changes several attacks at once, map every attacked piece before evaluating material.';
  } else if (node.san?.startsWith('O-O')) {
    lesson = 'Castling is valuable when it improves king safety without allowing a concrete tactic.';
  }

  const deepDive = moveDeepDive(game, nodeId);

  return {
    headline: `${sideName(node.color)} played ${node.san ?? node.uci}`,
    classification: meta.label,
    symbol: meta.symbol,
    summary,
    whyItMatters: `${balanceText} ${materialText}`,
    bestAlternative,
    whyAlternative,
    opponentThreat,
    whatHappensNext,
    lesson,
    evaluationBefore: formatEngineEval(parent.analysis?.evalWhite ?? null),
    evaluationAfter: formatEngineEval(node.analysis?.evalWhite ?? null),
    alternatives,
    tactics,
    terminalNote: terminalDescription(node.analysis?.terminalKind ?? null),
    themes: deepDive.chips,
    plan: deepDive.plan,
    checklist: deepDive.checklist,
    followUps: deepDive.followUps,
  };
}
