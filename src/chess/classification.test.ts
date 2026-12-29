import { describe, expect, it } from 'vitest';
import type { EngineEval, GameRecord, PositionAnalysis } from '../types';
import { SAMPLE_PGN } from './sampleGames';
import { gameRecordFromPgn } from './gameModel';
import {
  CLASSIFICATION_META,
  classifyGame,
  classifyMove,
  expectedBandLabel,
  expectedScoreWhite,
  moveAccuracy,
  outcomeBand,
} from './classification';

function evaluation(cp: number | null, mate: number | null = null): EngineEval {
  return { cp, mate, depth: 16, nodes: 10_000, pv: [] };
}

function analysis(fen: string, value: EngineEval, pv: string[] = []): PositionAnalysis {
  const line = { multipv: 1, eval: { ...value, pv }, pv };
  return { fen, best: line, lines: [line], evalWhite: { ...value, pv }, depth: 16, nodes: 10_000, terminal: false, terminalKind: null };
}

function preparedGame(ply = 17): { game: GameRecord; nodeId: string; parentId: string } {
  const source = gameRecordFromPgn(SAMPLE_PGN);
  const nodeId = source.originalNodeIds[ply];
  const node = source.nodes[nodeId];
  const parentId = node.parentId!;
  const parent = source.nodes[parentId];
  const equal = evaluation(0);
  const nodes = {
    ...source.nodes,
    [parentId]: { ...parent, analysis: analysis(parent.fen, equal, [node.uci!]) },
    [nodeId]: { ...node, analysis: analysis(node.fen, equal), analysisBefore: analysis(parent.fen, equal, [node.uci!]) },
  };
  return { game: { ...source, nodes }, nodeId, parentId };
}

describe('expected-score model', () => {
  it('is monotonic and bounded', () => {
    expect(expectedScoreWhite(evaluation(-300))).toBeLessThan(expectedScoreWhite(evaluation(0)));
    expect(expectedScoreWhite(evaluation(300))).toBeGreaterThan(expectedScoreWhite(evaluation(0)));
    expect(expectedScoreWhite(evaluation(null, 3))).toBe(1);
    expect(expectedScoreWhite(evaluation(null, -2))).toBe(0);
  });

  it('turns greater expected-score loss into lower accuracy', () => {
    expect(moveAccuracy(0)).toBe(100);
    expect(moveAccuracy(0.05)).toBeGreaterThan(moveAccuracy(0.2));
    expect(moveAccuracy(1)).toBeGreaterThanOrEqual(0);
  });
});

describe('official classification icon set', () => {
  it('uses the published badge colours', () => {
    expect(CLASSIFICATION_META.brilliant.color).toBe('#26c2a3');
    expect(CLASSIFICATION_META.great.color).toBe('#749bbf');
    expect(CLASSIFICATION_META.tricky.color).toBe('#7a66f4');
    expect(CLASSIFICATION_META.best.color).toBe('#81b64c');
    expect(CLASSIFICATION_META.excellent.color).toBe('#81b64c');
    expect(CLASSIFICATION_META.good.color).toBe('#95b776');
    expect(CLASSIFICATION_META.book.color).toBe('#d5a47d');
    expect(CLASSIFICATION_META.forced.color).toBe('#81b64c');
    expect(CLASSIFICATION_META.inaccuracy.color).toBe('#f7c631');
    expect(CLASSIFICATION_META.mistake.color).toBe('#ffa459');
    expect(CLASSIFICATION_META.miss.color).toBe('#ff7769');
    expect(CLASSIFICATION_META.blunder.color).toBe('#fa412d');
  });

  it('uses the official text symbols (thumbs-up Excellent, heavy X Miss)', () => {
    expect(CLASSIFICATION_META.excellent.symbol).toBe('\ud83d\udc4d');
    expect(CLASSIFICATION_META.miss.symbol).toBe('\u2716');
    expect(CLASSIFICATION_META.best.symbol).toBe('\u2605');
    expect(CLASSIFICATION_META.tricky.symbol).toBe('!?');
  });
});

describe('expected-points bands', () => {
  it('uses the published V2 cutoffs at factor 1', () => {
    expect(expectedBandLabel(0)).toBe('best');
    expect(expectedBandLabel(0.02)).toBe('excellent');
    expect(expectedBandLabel(0.0201)).toBe('good');
    expect(expectedBandLabel(0.05)).toBe('good');
    expect(expectedBandLabel(0.0501)).toBe('inaccuracy');
    expect(expectedBandLabel(0.1)).toBe('inaccuracy');
    expect(expectedBandLabel(0.1001)).toBe('mistake');
    expect(expectedBandLabel(0.2)).toBe('mistake');
    expect(expectedBandLabel(0.2001)).toBe('blunder');
  });

  it('widens bands for lower-rated players via the factor', () => {
    expect(expectedBandLabel(0.024, 1.22)).toBe('excellent');
    expect(expectedBandLabel(0.0245, 1.22)).toBe('good');
  });

  it('splits outcome bands around equality', () => {
    expect(outcomeBand(0.39)).toBe(0);
    expect(outcomeBand(0.4)).toBe(1);
    expect(outcomeBand(0.6)).toBe(1);
    expect(outcomeBand(0.61)).toBe(2);
  });
});

describe('move classification', () => {
  it('marks a top non-book move as Best', () => {
    const { game, nodeId } = preparedGame();
    const result = classifyMove(game, nodeId);
    expect(result.isTopEngineMove).toBe(true);
    expect(result.classification).toBe('best');
    expect(result.expectedLoss).toBe(0);
  });

  it('uses expected outcome change to mark a genuine blunder', () => {
    const { game, nodeId, parentId } = preparedGame();
    const node = game.nodes[nodeId];
    const parent = game.nodes[parentId];
    const nodes = {
      ...game.nodes,
      [parentId]: { ...parent, analysis: analysis(parent.fen, evaluation(350), ['a2a3']) },
      [nodeId]: { ...node, analysis: analysis(node.fen, evaluation(-350)) },
    };
    const result = classifyMove({ ...game, nodes }, nodeId);
    expect(result.classification).toBe('blunder');
    expect(result.expectedLoss).toBeGreaterThan(0.5);
  });

  it('uses Miss only when a forced mate was actually available', () => {
    const { game, nodeId, parentId } = preparedGame();
    const node = game.nodes[nodeId];
    const parent = game.nodes[parentId];
    const nodes = {
      ...game.nodes,
      [parentId]: { ...parent, analysis: analysis(parent.fen, evaluation(null, 3), ['a2a3']) },
      [nodeId]: { ...node, analysis: analysis(node.fen, evaluation(0)) },
    };
    expect(classifyMove({ ...game, nodes }, nodeId).classification).toBe('miss');
  });

  it('marks a checking move in the Good/Inaccuracy band as Tricky', () => {
    // Ply 31 of the sample game is Qb4+ (a checking move). Give White a
    // quiet engine best move and a small expected-points loss so the
    // played move lands in the Inaccuracy band with a threat.
    const { game, nodeId, parentId } = preparedGame(31);
    const node = game.nodes[nodeId];
    const parent = game.nodes[parentId];
    const nodes = {
      ...game.nodes,
      [parentId]: { ...parent, analysis: analysis(parent.fen, evaluation(60), ['a2a3']) },
      [nodeId]: { ...node, analysis: analysis(node.fen, evaluation(10)) },
    };
    expect(classifyMove({ ...game, nodes }, nodeId).classification).toBe('tricky');
  });

  it('recognizes known opening prefixes as Book, never Brilliant', () => {
    const source = gameRecordFromPgn('[Result "*"]\n\n1. e4 *');
    const root = source.nodes[source.rootId];
    const nodeId = source.originalNodeIds[1];
    const node = source.nodes[nodeId];
    const nodes = {
      ...source.nodes,
      [root.id]: { ...root, analysis: analysis(root.fen, evaluation(20), [node.uci!]) },
      [nodeId]: { ...node, analysis: analysis(node.fen, evaluation(18)) },
    };
    expect(classifyMove({ ...source, nodes }, nodeId).classification).toBe('book');
  });

  it('applies results immutably', () => {
    const { game, nodeId } = preparedGame();
    const originalNode = game.nodes[nodeId];
    const classified = classifyGame(game, [nodeId]);
    expect(classified).not.toBe(game);
    expect(game.nodes[nodeId]).toBe(originalNode);
    expect(classified.nodes[nodeId].classification).toBe('best');
  });
});
