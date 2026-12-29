import { describe, expect, it } from 'vitest';
import { analysisCacheKey, parseLibraryExport } from './database';
import type { EngineConfig } from '../types';

const base: EngineConfig = { preset: 'standard', depth: 15, timeMs: 0, multiPv: 3, hashMb: 32, threads: 1 };
const fen = 'rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1';

describe('analysisCacheKey', () => {
  it('ignores hash size and thread count so settings tweaks keep the cache', () => {
    expect(analysisCacheKey(fen, { ...base, hashMb: 128, threads: 4 })).toBe(analysisCacheKey(fen, base));
    expect(analysisCacheKey(fen, { ...base, hashMb: 16, threads: 1 })).toBe(analysisCacheKey(fen, base));
  });

  it('varies with depth, time budget and MultiPV', () => {
    expect(analysisCacheKey(fen, { ...base, depth: 19 })).not.toBe(analysisCacheKey(fen, base));
    expect(analysisCacheKey(fen, { ...base, timeMs: 1000 })).not.toBe(analysisCacheKey(fen, base));
    expect(analysisCacheKey(fen, { ...base, multiPv: 4 })).not.toBe(analysisCacheKey(fen, base));
  });

  it('varies with the position itself', () => {
    const other = 'rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2';
    expect(analysisCacheKey(other, base)).not.toBe(analysisCacheKey(fen, base));
  });
});

describe('parseLibraryExport', () => {
  const game = { id: 'g1', updatedAt: 1, nodes: {}, meta: {} };

  it('accepts a valid backup payload', () => {
    const parsed = parseLibraryExport(JSON.stringify({ app: 'chess-review-studio', version: 1, games: [game] }));
    expect(parsed).toHaveLength(1);
    expect(parsed[0].id).toBe('g1');
  });

  it('rejects garbage input', () => {
    expect(() => parseLibraryExport('not json')).toThrow();
    expect(() => parseLibraryExport('{"games":42}')).toThrow();
    expect(() => parseLibraryExport('[1,2,3]')).toThrow();
  });

  it('drops records missing the fields the library needs', () => {
    const parsed = parseLibraryExport(
      JSON.stringify({ games: [{ id: 7 }, null, { id: 'ok', updatedAt: 2, nodes: {}, meta: {} }] }),
    );
    expect(parsed.map((g) => g.id)).toEqual(['ok']);
  });
});
