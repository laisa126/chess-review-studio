import { describe, expect, it } from 'vitest';
import type { EngineEval, PositionAnalysis } from '../types';
import { classifyGame } from './classification';
import { gameRecordFromPgn } from './gameModel';
import { generateGameReport } from './report';
import { detectTactics } from './tactics';

function neutral(fen: string, pv: string[] = []): PositionAnalysis {
  const value: EngineEval = { cp: 0, mate: null, wdl: { win: 0.2, draw: 0.6, loss: 0.2 }, depth: 14, nodes: 5000, pv };
  const line = { multipv: 1, eval: value, pv };
  return { fen, best: line, lines: [line], evalWhite: value, depth: 14, nodes: 5000, terminal: false, terminalKind: null };
}

describe('verified tactical detector', () => {
  it('finds a knight fork from legal attack geometry', () => {
    const game = gameRecordFromPgn('[SetUp "1"]\n[FEN "r2qk3/pp6/8/1N6/8/8/8/4K3 w q - 0 1"]\n[Result "*"]\n\n1. Nc7+ *');
    const node = game.nodes[game.originalNodeIds[1]];
    const parent = game.nodes[game.rootId];
    const insights = detectTactics(node, parent);
    expect(insights.some((insight) => insight.type === 'fork')).toBe(true);
    const fork = insights.find((insight) => insight.type === 'fork')!;
    expect(fork.confidence).toBe('verified');
    expect(fork.arrows.length).toBeGreaterThanOrEqual(2);
  });

  it('does not invent tactics for a quiet first move', () => {
    const game = gameRecordFromPgn('[Result "*"]\n\n1. Nf3 *');
    const node = game.nodes[game.originalNodeIds[1]];
    const insights = detectTactics(node, game.nodes[game.rootId]);
    expect(insights.some((insight) => ['fork', 'pin', 'skewer', 'forced-mate'].includes(insight.type))).toBe(false);
  });
});

describe('game report', () => {
  it('calculates transparent accuracy from analyzed moves', () => {
    let game = gameRecordFromPgn('[White "A"]\n[Black "B"]\n[WhiteElo "1500"]\n[BlackElo "1510"]\n[Result "1/2-1/2"]\n\n1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 *');
    const nodes = { ...game.nodes };
    game.originalNodeIds.forEach((id, index) => {
      const node = nodes[id];
      const next = game.originalNodeIds[index + 1] ? nodes[game.originalNodeIds[index + 1]] : null;
      nodes[id] = { ...node, analysis: neutral(node.fen, next?.uci ? [next.uci] : []) };
    });
    game = classifyGame({ ...game, nodes });
    const report = generateGameReport(game);
    expect(report.white.accuracy).toBe(100);
    expect(report.black.accuracy).toBe(100);
    expect(report.totalMoves).toBe(3);
    expect(report.methodology).toContain('not an official Chess.com rating');
    expect(report.phases.map((phase) => phase.phase)).toEqual(['opening', 'middlegame', 'endgame']);
  });
});
