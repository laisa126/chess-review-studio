import { Chess, type PieceSymbol, type Square } from 'chess.js';
import type { GameRecord } from '../types';
import { moverExpected } from './classification';
import { PIECE_NAMES } from './tactics';
import { uciToSan } from './gameModel';

export interface RetryHint {
  level: number;
  text: string;
  squares: string[];
}

export function buildRetryHints(game: GameRecord, originalNodeId: string): RetryHint[] {
  const original = game.nodes[originalNodeId];
  const parent = original?.parentId ? game.nodes[original.parentId] : null;
  const bestUci = parent?.analysis?.best?.pv[0];
  if (!original || !parent || !bestUci) {
    return [{ level: 1, text: 'Analyze this position before requesting a hint.', squares: [] }];
  }

  const from = bestUci.slice(0, 2) as Square;
  const to = bestUci.slice(2, 4) as Square;
  const chess = new Chess(parent.fen);
  const piece = chess.get(from);
  let move;
  try {
    move = chess.move({ from, to, promotion: (bestUci[4] as PieceSymbol | undefined) ?? 'q' });
  } catch {
    move = null;
  }
  const theme = move?.san.includes('#')
    ? 'There is a forced checkmate.'
    : move?.san.includes('+')
      ? 'Start with a forcing check.'
      : move?.isCapture()
        ? 'A forcing capture changes the position.'
        : move?.isPromotion()
          ? 'A pawn can promote.'
          : 'Look for the move that best limits the opponent’s reply.';
  const targetArea = `Focus on the ${to[0]}-file and the ${to[1]}th rank.`;
  const pieceHint = piece ? `Use the ${PIECE_NAMES[piece.type]} on ${from}.` : `The key piece begins on ${from}.`;
  const san = uciToSan(parent.fen, bestUci) ?? bestUci;

  return [
    { level: 1, text: theme, squares: [] },
    { level: 2, text: targetArea, squares: [to] },
    { level: 3, text: pieceHint, squares: [from, to] },
    { level: 4, text: `The best move is ${san}.`, squares: [from, to] },
  ];
}

export interface RetryVerdict {
  correct: boolean;
  exact: boolean;
  expectedScoreGap: number;
  message: string;
}

/** An attempt is accepted if exact or within 2.5 expected-score points of best. */
export function evaluateRetryAttempt(
  game: GameRecord,
  originalNodeId: string,
  attemptNodeId: string,
): RetryVerdict {
  const original = game.nodes[originalNodeId];
  const attempt = game.nodes[attemptNodeId];
  const parent = original?.parentId ? game.nodes[original.parentId] : null;
  if (!original || !attempt || !parent?.analysis?.evalWhite || !attempt.analysis?.evalWhite) {
    return {
      correct: false,
      exact: false,
      expectedScoreGap: 1,
      message: 'The attempt needs engine analysis before it can be checked.',
    };
  }

  const bestUci = parent.analysis.best?.pv[0];
  const exact = Boolean(bestUci && attempt.uci === bestUci);
  const bestExpected = moverExpected(parent.analysis.evalWhite, original.color);
  const attemptExpected = moverExpected(attempt.analysis.evalWhite, original.color);
  const gap = Math.max(0, bestExpected - attemptExpected);
  const correct = exact || gap <= 0.025;
  return {
    correct,
    exact,
    expectedScoreGap: gap,
    message: correct
      ? exact
        ? 'Excellent — you found Stockfish’s first choice.'
        : 'Good solution — your move preserves nearly the same expected result as the engine’s first choice.'
      : `This move gives up ${(gap * 100).toFixed(1)} percentage points of expected score compared with the best continuation.`,
  };
}
