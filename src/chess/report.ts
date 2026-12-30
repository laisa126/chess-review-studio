import { Chess, SQUARES } from 'chess.js';
import type {
  Classification,
  GameNode,
  GameRecord,
  GameReport,
  PhaseStats,
  PlayerStats,
} from '../types';
import {
  CLASSIFICATION_META,
  classifyMove,
  moveAccuracy,
} from './classification';
import { PIECE_VALUES } from './tactics';
import { computeGameInsights } from './insights';

const ALL_CLASSIFICATIONS: Classification[] = [
  'brilliant',
  'great',
  'tricky',
  'best',
  'excellent',
  'good',
  'book',
  'inaccuracy',
  'mistake',
  'miss',
  'blunder',
  'forced',
  'none',
];

function blankCounts(): Record<Classification, number> {
  return Object.fromEntries(ALL_CLASSIFICATIONS.map((classification) => [classification, 0])) as Record<Classification, number>;
}

function resultScore(result: string, color: 'w' | 'b'): number {
  if (result === '1/2-1/2') return 0.5;
  if (result === '1-0') return color === 'w' ? 1 : 0;
  if (result === '0-1') return color === 'b' ? 1 : 0;
  return 0.5;
}

function calculatePlayerStats(
  game: GameRecord,
  nodes: GameNode[],
  color: 'w' | 'b',
): PlayerStats {
  const playerNodes = nodes.filter((node) => node.color === color);
  const counts = blankCounts();
  const scored: Array<{ node: GameNode; accuracy: number; loss: number }> = [];

  playerNodes.forEach((node) => {
    counts[node.classification] += 1;
    if (node.classification === 'book' || node.classification === 'forced') {
      scored.push({ node, accuracy: 100, loss: 0 });
      return;
    }
    const result = classifyMove(game, node.id);
    if (result.classification !== 'none') {
      scored.push({ node, accuracy: moveAccuracy(result.expectedLoss), loss: result.expectedLoss });
    }
  });

  const accuracy = scored.length
    ? scored.reduce((sum, entry) => sum + entry.accuracy, 0) / scored.length
    : 0;
  const sortedWorst = [...scored].sort((a, b) => b.loss - a.loss);
  const sortedBest = [...scored].sort((a, b) => {
    const severity = CLASSIFICATION_META[a.node.classification].severity - CLASSIFICATION_META[b.node.classification].severity;
    return severity || a.loss - b.loss;
  });
  const worst = sortedWorst[0]?.node ?? null;
  const best = sortedBest[0]?.node ?? null;

  const ownRating = color === 'w' ? game.meta.whiteRating : game.meta.blackRating;
  const opponentRating = color === 'w' ? game.meta.blackRating : game.meta.whiteRating;
  const anchor = ownRating ?? opponentRating ?? 1200;
  const scoreAdjustment = (resultScore(game.meta.result, color) - 0.5) * 100;
  const performanceEstimate = Math.round(clamp(anchor + (accuracy - 75) * 10 + scoreAdjustment, 400, 3000));

  const toMoment = (node: GameNode | null) => node
    ? {
        ply: game.originalNodeIds.indexOf(node.id),
        san: node.san ?? '',
        classification: node.classification,
      }
    : null;

  return {
    accuracy: Math.round(accuracy * 10) / 10,
    performanceEstimate,
    counts,
    bestMoment: toMoment(best),
    worstMoment: toMoment(worst),
  };
}

function phaseFor(node: GameNode, ply: number): PhaseStats['phase'] {
  if (ply <= 16) return 'opening';
  try {
    const chess = new Chess(node.fen);
    let nonPawnMaterial = 0;
    let queens = 0;
    for (const square of SQUARES) {
      const piece = chess.get(square);
      if (!piece || piece.type === 'p' || piece.type === 'k') continue;
      nonPawnMaterial += PIECE_VALUES[piece.type];
      if (piece.type === 'q') queens += 1;
    }
    if (nonPawnMaterial <= 14 || (queens === 0 && nonPawnMaterial <= 24)) return 'endgame';
  } catch {
    // Validated game nodes should always load; default to middlegame if not.
  }
  return 'middlegame';
}

function phaseImprovement(white: PlayerStats, black: PlayerStats): string {
  const combined = (classification: Classification) => white.counts[classification] + black.counts[classification];
  if (combined('blunder') > 0) return 'Improvement focus: calculate the opponent’s forcing checks and captures before committing.';
  if (combined('miss') > 0) return 'Improvement focus: scan checks, captures, and promotion threats before choosing a quiet move.';
  if (combined('mistake') > 0) return 'Improvement focus: compare at least two candidate moves and verify the strongest reply.';
  if (combined('inaccuracy') > 0) return 'Improvement focus: refine move order and preserve small positional advantages.';
  return 'Improvement focus: keep using the same disciplined candidate-move process.';
}

function phaseSummary(phase: PhaseStats['phase'], white: PlayerStats, black: PlayerStats): string {
  const errors = (stats: PlayerStats) => stats.counts.mistake + stats.counts.miss + stats.counts.blunder;
  const whiteErrors = errors(white);
  const blackErrors = errors(black);
  const label = phase[0].toUpperCase() + phase.slice(1);
  if (whiteErrors === 0 && blackErrors === 0) return `${label}: both sides avoided major engine-verified errors.`;
  if (whiteErrors === blackErrors) return `${label}: both sides had ${whiteErrors} critical moment${whiteErrors === 1 ? '' : 's'}.`;
  const steadier = whiteErrors < blackErrors ? 'White' : 'Black';
  return `${label}: ${steadier} was more consistent in the critical positions.`;
}

export interface RecordSummary {
  whiteAccuracy: number;
  blackAccuracy: number;
  criticalCount: number;
}

/** Lightweight per-game accuracy summary for library rows (no insights mining). */
export function summarizeRecord(game: GameRecord): RecordSummary | null {
  if (!game.reviewed) return null;
  const mainline = game.originalNodeIds.slice(1).map((id) => game.nodes[id]).filter(Boolean);
  const accuracyFor = (color: 'w' | 'b'): number => {
    const scores: number[] = [];
    for (const node of mainline) {
      if (node.color !== color) continue;
      if (node.classification === 'book' || node.classification === 'forced') {
        scores.push(100);
        continue;
      }
      const result = classifyMove(game, node.id);
      if (result.classification !== 'none') scores.push(moveAccuracy(result.expectedLoss));
    }
    return scores.length ? Math.round((scores.reduce((s, v) => s + v, 0) / scores.length) * 10) / 10 : 0;
  };
  const criticalCount = mainline.filter((node) => ['mistake', 'miss', 'blunder'].includes(node.classification)).length;
  return { whiteAccuracy: accuracyFor('w'), blackAccuracy: accuracyFor('b'), criticalCount };
}

export function generateGameReport(game: GameRecord): GameReport {
  const originalNodes = game.originalNodeIds.slice(1).map((id) => game.nodes[id]).filter(Boolean);
  const white = calculatePlayerStats(game, originalNodes, 'w');
  const black = calculatePlayerStats(game, originalNodes, 'b');
  const phases: PhaseStats[] = (['opening', 'middlegame', 'endgame'] as const).map((phase) => {
    const phaseNodes = originalNodes.filter((node) => {
      const ply = game.originalNodeIds.indexOf(node.id);
      return phaseFor(node, ply) === phase;
    });
    const phaseWhite = calculatePlayerStats(game, phaseNodes, 'w');
    const phaseBlack = calculatePlayerStats(game, phaseNodes, 'b');
    return {
      phase,
      white: phaseWhite,
      black: phaseBlack,
      summary: phaseSummary(phase, phaseWhite, phaseBlack),
      improvement: phaseImprovement(phaseWhite, phaseBlack),
      tacticalOpportunities: phaseNodes.filter((node) =>
        ['brilliant', 'great', 'miss', 'blunder'].includes(node.classification),
      ).length,
    };
  });

  return {
    white,
    black,
    phases,
    insights: computeGameInsights(game),
    opening: game.meta.opening,
    result: game.meta.result,
    totalMoves: Math.ceil(game.originalPlyCount / 2),
    duration: game.meta.duration,
    methodology:
      'Accuracy is the arithmetic mean of per-move scores, where move score = 100 × exp(−8.5 × expected-score loss). Expected score comes from Stockfish WDL when available, otherwise a documented centipawn logistic approximation. Book and legally forced moves score 100. The Studio performance estimate anchors to available PGN ratings and adjusts for accuracy and result; it is educational, is not an official Chess.com rating, and should not be used as a formal rating claim.',
  };
}

function clamp(value: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, value));
}
