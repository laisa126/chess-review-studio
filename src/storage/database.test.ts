import { describe, expect, it } from 'vitest';
import { analysisCacheKey, parseAnalysisCacheKey, parseLibraryExport, selectReusableCacheKey } from './database';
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

describe('cross-depth cache reuse', () => {
  const fen = 'rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1';
  const keyFor = (depth: number, timeMs = 0, multiPv = 3) =>
    analysisCacheKey(fen, { ...base, depth, timeMs, multiPv });
  const keys = [keyFor(11), keyFor(15), keyFor(19), keyFor(22), keyFor(0, 5000, 3)];

  it('parses cache keys and rejects foreign strings', () => {
    expect(parseAnalysisCacheKey(keyFor(19))).toEqual({ fen, depth: 19, timeMs: 0, multiPv: 3 });
    expect(parseAnalysisCacheKey('not-a-key')).toBeNull();
    expect(parseAnalysisCacheKey(`${fen}|d15`)).toBeNull();
  });

  it('prefers the deepest cached analysis at or above the requested depth', () => {
    expect(selectReusableCacheKey(keys, fen, { ...base, depth: 15 })).toBe(keyFor(22));
    expect(selectReusableCacheKey(keys, fen, { ...base, depth: 11 })).toBe(keyFor(22));
  });

  it('never reuses shallower, different-budget, or different-position entries', () => {
    expect(selectReusableCacheKey(keys, fen, { ...base, depth: 23 })).toBeNull();
    expect(selectReusableCacheKey(keys, fen, { ...base, depth: 15, timeMs: 1000 })).toBeNull();
    expect(selectReusableCacheKey(keys, fen, { ...base, depth: 15, multiPv: 4 })).toBeNull();
    expect(selectReusableCacheKey(keys, `${fen} `, { ...base, depth: 15 })).toBeNull();
  });

  it('reuses time-budget analyses for time-budget requests', () => {
    expect(selectReusableCacheKey(keys, fen, { ...base, depth: 0, timeMs: 5000 })).toBe(keyFor(0, 5000, 3));
  });
});
