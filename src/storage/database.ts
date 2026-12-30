import { openDB, type DBSchema, type IDBPDatabase } from 'idb';
import type { AppSettings, EngineConfig, GameRecord, PositionAnalysis, QuotaState } from '../types';

interface CachedAnalysis {
  key: string;
  analysis: PositionAnalysis;
  updatedAt: number;
}

interface ChessReviewDB extends DBSchema {
  games: {
    key: string;
    value: GameRecord;
    indexes: { 'by-updated': number; 'by-created': number };
  };
  analyses: {
    key: string;
    value: CachedAnalysis;
    indexes: { 'by-updated': number };
  };
  preferences: {
    key: string;
    value: { key: string; value: unknown };
  };
}

const DB_NAME = 'chess-review-studio';
const DB_VERSION = 1;
let databasePromise: Promise<IDBPDatabase<ChessReviewDB>> | null = null;

function db(): Promise<IDBPDatabase<ChessReviewDB>> {
  if (!databasePromise) {
    databasePromise = openDB<ChessReviewDB>(DB_NAME, DB_VERSION, {
      upgrade(database) {
        const games = database.createObjectStore('games', { keyPath: 'id' });
        games.createIndex('by-updated', 'updatedAt');
        games.createIndex('by-created', 'createdAt');

        const analyses = database.createObjectStore('analyses', { keyPath: 'key' });
        analyses.createIndex('by-updated', 'updatedAt');

        database.createObjectStore('preferences', { keyPath: 'key' });
      },
      blocked() {
        console.warn('Chess Review Studio database upgrade is blocked by another tab.');
      },
      terminated() {
        databasePromise = null;
      },
    });
  }
  return databasePromise;
}

export async function saveGame(game: GameRecord): Promise<void> {
  const database = await db();
  await database.put('games', { ...game, updatedAt: Date.now() });
}

export async function getGame(id: string): Promise<GameRecord | undefined> {
  return (await db()).get('games', id);
}

export async function listGames(): Promise<GameRecord[]> {
  const database = await db();
  const games = await database.getAllFromIndex('games', 'by-updated');
  return games.sort((a, b) => b.updatedAt - a.updatedAt);
}

export async function deleteGame(id: string): Promise<void> {
  await (await db()).delete('games', id);
}

export function analysisCacheKey(fen: string, config: EngineConfig): string {
  // All six FEN fields matter: halfmove/fullmove counters can affect draw rules.
  // Hash size and thread count are deliberately excluded: they change how
  // fast the engine runs, not what a correct analysis of the position is,
  // so tweaking them in Settings must not invalidate every cached result.
  return [
    fen,
    `d${config.depth}`,
    `t${config.timeMs}`,
    `pv${config.multiPv}`,
  ].join('|');
}

export interface AnalysisCacheKeyParts {
  fen: string;
  depth: number;
  timeMs: number;
  multiPv: number;
}

/** Parse a key built by {@link analysisCacheKey}; null for foreign keys. */
export function parseAnalysisCacheKey(key: string): AnalysisCacheKeyParts | null {
  const parts = key.split('|');
  if (parts.length !== 4) return null;
  const [fen, d, t, pv] = parts;
  const dm = /^d(\d+)$/.exec(d);
  const tm = /^t(\d+)$/.exec(t);
  const pm = /^pv(\d+)$/.exec(pv);
  if (!dm || !tm || !pm || !fen) return null;
  return { fen, depth: Number(dm[1]), timeMs: Number(tm[1]), multiPv: Number(pm[1]) };
}

/**
 * Pick the best reusable cached key for a position: same FEN, time budget
 * and MultiPV count, with a search depth at least the requested one.
 * Reusing a deeper past analysis is strictly better than re-searching at a
 * shallower depth, so this avoids redundant scans after preset changes.
 */
export function selectReusableCacheKey(keys: Iterable<string>, fen: string, config: EngineConfig): string | null {
  let best: { key: string; depth: number } | null = null;
  for (const key of keys) {
    const parsed = parseAnalysisCacheKey(key);
    if (!parsed || parsed.fen !== fen || parsed.timeMs !== config.timeMs || parsed.multiPv !== config.multiPv) continue;
    if (parsed.depth < config.depth) continue;
    if (!best || parsed.depth > best.depth) best = { key, depth: parsed.depth };
  }
  return best?.key ?? null;
}

/** Find a cached analysis at equal-or-deeper depth for this exact config family. */
export async function findReusableAnalysis(
  fen: string,
  config: EngineConfig,
): Promise<{ analysis: PositionAnalysis; depth: number } | undefined> {
  const database = await db();
  const range = IDBKeyRange.bound(`${fen}|`, `${fen}|~`);
  const tx = database.transaction('analyses', 'readonly');
  let cursor = await tx.store.openCursor(range);
  const keys: string[] = [];
  while (cursor) {
    keys.push(String(cursor.key));
    cursor = await cursor.continue();
  }
  const key = selectReusableCacheKey(keys, fen, config);
  if (!key) return undefined;
  const entry = await database.get('analyses', key);
  return entry ? { analysis: entry.analysis, depth: entry.analysis.depth } : undefined;
}

export async function getCachedAnalysis(
  fen: string,
  config: EngineConfig,
): Promise<PositionAnalysis | undefined> {
  const key = analysisCacheKey(fen, config);
  return (await db()).get('analyses', key).then((entry) => entry?.analysis);
}

export async function cacheAnalysis(
  fen: string,
  config: EngineConfig,
  analysis: PositionAnalysis,
): Promise<void> {
  const database = await db();
  const key = analysisCacheKey(fen, config);
  await database.put('analyses', { key, analysis, updatedAt: Date.now() });
}

/** Keep analysis storage bounded on long-running mobile installations. */
export async function pruneAnalysisCache(maxEntries = 3_000): Promise<void> {
  const database = await db();
  const count = await database.count('analyses');
  if (count <= maxEntries) return;

  const tx = database.transaction('analyses', 'readwrite');
  let cursor = await tx.store.index('by-updated').openCursor();
  let remaining = count - maxEntries;
  while (cursor && remaining > 0) {
    await cursor.delete();
    cursor = await cursor.continue();
    remaining -= 1;
  }
  await tx.done;
}

export async function clearAnalysisCache(): Promise<void> {
  await (await db()).clear('analyses');
}

export interface LibraryExport {
  app: 'chess-review-studio';
  version: 1;
  exportedAt: string;
  games: GameRecord[];
}

/** Parse a library backup file, keeping only records with the fields the library needs. */
export function parseLibraryExport(text: string): GameRecord[] {
  const parsed: unknown = JSON.parse(text);
  if (!parsed || typeof parsed !== 'object') {
    throw new Error('Library backup is not an object.');
  }
  const games = (parsed as { games?: unknown }).games;
  if (!Array.isArray(games)) {
    throw new Error('Library backup has no games array.');
  }
  return games.filter((game): game is GameRecord => {
    if (!game || typeof game !== 'object') return false;
    const record = game as Record<string, unknown>;
    return (
      typeof record.id === 'string' &&
      typeof record.updatedAt === 'number' &&
      typeof record.nodes === 'object' && record.nodes !== null &&
      typeof record.meta === 'object' && record.meta !== null
    );
  });
}

/**
 * Merge backup games into the library. A game is only replaced when the
 * backup copy is strictly newer than the stored one, so importing an old
 * backup never clobbers fresher local progress.
 */
export async function importLibraryGames(games: GameRecord[]): Promise<number> {
  const database = await db();
  let imported = 0;
  for (const game of games) {
    const existing = await database.get('games', game.id);
    if (!existing || game.updatedAt > existing.updatedAt) {
      await database.put('games', game);
      imported += 1;
    }
  }
  return imported;
}

export async function saveSettings(settings: AppSettings): Promise<void> {
  await (await db()).put('preferences', { key: 'settings', value: settings });
}

export async function loadSettings(): Promise<AppSettings | undefined> {
  const entry = await (await db()).get('preferences', 'settings');
  return entry?.value as AppSettings | undefined;
}

export async function loadQuota(dailyLimit: number): Promise<QuotaState> {
  const today = localDateKey();
  const entry = await (await db()).get('preferences', 'quota');
  const saved = entry?.value as QuotaState | undefined;
  if (!saved || saved.date !== today) {
    return { date: today, reviewsUsed: 0, dailyLimit };
  }
  return { ...saved, dailyLimit };
}

export async function consumeReviewQuota(dailyLimit: number): Promise<QuotaState> {
  const current = await loadQuota(dailyLimit);
  if (current.dailyLimit >= 0 && current.reviewsUsed >= current.dailyLimit) return current;
  const next = { ...current, reviewsUsed: current.reviewsUsed + 1, dailyLimit };
  await (await db()).put('preferences', { key: 'quota', value: next });
  return next;
}

export async function saveQuota(quota: QuotaState): Promise<void> {
  await (await db()).put('preferences', { key: 'quota', value: quota });
}

function localDateKey(date = new Date()): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}
