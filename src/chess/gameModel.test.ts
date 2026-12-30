import { describe, expect, it } from 'vitest';
import {
  addVariationMove,
  deleteBranch,
  exportAnnotatedPgn,
  gameRecordFromPgn,
  parsePgnCollection,
  pathToNode,
  splitPgnGames,
} from './gameModel';
import { SAMPLE_MULTI_PGN, SAMPLE_PGN } from './sampleGames';

const SHORT_PGN = `[Event "Branch test"]
[White "Alpha"]
[Black "Beta"]
[Result "*"]

1. e4 e5 2. Nf3 Nc6 *`;

describe('PGN import', () => {
  it('reconstructs every Opera Game move and preserves the source', () => {
    const game = gameRecordFromPgn(SAMPLE_PGN);
    expect(game.meta.white).toBe('Paul Morphy');
    expect(game.meta.black).toContain('Duke Karl');
    expect(game.meta.result).toBe('1-0');
    expect(game.originalPlyCount).toBe(33);
    expect(game.originalNodeIds).toHaveLength(34);
    expect(game.nodes[game.originalNodeIds[game.originalNodeIds.length - 1]].san).toBe('Rd8#');
    expect(game.pgn).toBe(SAMPLE_PGN);
  });

  it('splits and reports every game in a multi-game PGN', () => {
    expect(splitPgnGames(SAMPLE_MULTI_PGN)).toHaveLength(2);
    const parsed = parsePgnCollection(SAMPLE_MULTI_PGN);
    expect(parsed.errors).toHaveLength(0);
    expect(parsed.games).toHaveLength(2);
    expect(parsed.games.map((choice) => choice.meta.white)).toEqual(['Paul Morphy', 'Adolf Anderssen']);
  });

  it('reports malformed games instead of silently discarding them', () => {
    const parsed = parsePgnCollection('[Event "Broken"]\n\n1. e4 e5 2. Nf3 Qz9');
    expect(parsed.games).toHaveLength(0);
    expect(parsed.errors).toHaveLength(1);
    expect(parsed.errors[0].message).toMatch(/Invalid PGN/i);
  });

  it('handles castling, en passant and promotion through chess.js reconstruction', () => {
    const castling = gameRecordFromPgn('[Result "*"]\n\n1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O *');
    expect(castling.nodes[castling.originalNodeIds[castling.originalNodeIds.length - 1]].san).toBe('O-O');

    const enPassant = gameRecordFromPgn('[Result "*"]\n\n1. e4 a6 2. e5 d5 3. exd6 *');
    expect(enPassant.nodes[enPassant.originalNodeIds[enPassant.originalNodeIds.length - 1]].uci).toBe('e5d6');

    const promotion = gameRecordFromPgn('[SetUp "1"]\n[FEN "7k/P7/8/8/8/8/8/7K w - - 0 1"]\n[Result "*"]\n\n1. a8=Q+ *');
    expect(promotion.nodes[promotion.originalNodeIds[promotion.originalNodeIds.length - 1]].uci).toBe('a7a8q');
  });
});

describe('immutable variation tree', () => {
  it('creates nested legal branches without changing the imported line', () => {
    const game = gameRecordFromPgn(SHORT_PGN);
    const originalSnapshot = game.originalNodeIds.map((id) => ({ ...game.nodes[id] }));
    const afterE5 = game.originalNodeIds[2];

    const branch = addVariationMove(game, afterE5, 'd2', 'd4');
    expect(branch.existed).toBe(false);
    expect(branch.node.isMainLine).toBe(false);
    expect(branch.node.branchName).toBe('Alternative 1');
    expect(game.nodes[afterE5].children).toHaveLength(1);
    expect(branch.game.nodes[afterE5].children).toHaveLength(2);
    expect(game.originalNodeIds.map((id) => game.nodes[id])).toEqual(originalSnapshot);

    const nested = addVariationMove(branch.game, branch.node.id, 'd7', 'd5');
    expect(pathToNode(nested.game, nested.node.id).map((node) => node.san)).toEqual([null, 'e4', 'e5', 'd4', 'd5']);
    expect(nested.game.pgn).toBe(SHORT_PGN);

    const exported = exportAnnotatedPgn(nested.game);
    expect(exported).toContain('d4');
    expect(exported).toContain('Nf3');

    const removed = deleteBranch(nested.game, branch.node.id);
    expect(removed.nodes[branch.node.id]).toBeUndefined();
    expect(removed.originalNodeIds.every((id) => removed.nodes[id])).toBe(true);
  });

  it('reuses an existing child instead of duplicating the same move', () => {
    const game = gameRecordFromPgn(SHORT_PGN);
    const afterE5 = game.originalNodeIds[2];
    const existingNf3 = game.originalNodeIds[3];
    const result = addVariationMove(game, afterE5, 'g1', 'f3');
    expect(result.existed).toBe(true);
    expect(result.node.id).toBe(existingNf3);
    expect(result.game).toBe(game);
  });
});

describe('annotated PGN export', () => {
  it('adds classification labels, NAGs, eval tags and best-move hints', () => {
    const game = gameRecordFromPgn(SHORT_PGN);
    const nf3Id = game.originalNodeIds[3];
    const nf3 = game.nodes[nf3Id];
    const parentId = nf3.parentId!;
    const parent = game.nodes[parentId];
    const nodes = {
      ...game.nodes,
      [parentId]: {
        ...parent,
        analysis: {
          fen: parent.fen,
          best: { multipv: 1, eval: { cp: 30, mate: null, depth: 15, nodes: 900, pv: ['g1h3'] }, pv: ['g1h3'] },
          lines: [],
          evalWhite: { cp: 30, mate: null, depth: 15, nodes: 900, pv: ['g1h3'] },
          depth: 15, nodes: 900, terminal: false, terminalKind: null,
        },
      },
      [nf3Id]: {
        ...nf3,
        classification: 'mistake' as const,
        analysis: {
          fen: nf3.fen, best: null, lines: [],
          evalWhite: { cp: -120, mate: null, depth: 15, nodes: 1000, pv: [] },
          depth: 15, nodes: 1000, terminal: false, terminalKind: null,
        },
      },
    };
    const exported = exportAnnotatedPgn({ ...game, nodes });
    expect(exported).toContain('Nf3 $2');
    expect(exported).toContain('{Mistake · [%eval -1.20] · best: Nh3}');
  });
});
