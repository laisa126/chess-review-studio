import { Chess, DEFAULT_POSITION, type Move, type PieceSymbol, type Square } from 'chess.js';
import type { GameMeta, GameNode, GameRecord, PositionAnalysis } from '../types';
import { identifyOpening } from './openings';

export interface ParsedGameChoice {
  source: string;
  meta: GameMeta;
  plyCount: number;
  record: GameRecord;
}

export interface PgnParseResult {
  games: ParsedGameChoice[];
  errors: { index: number; message: string; excerpt: string }[];
}

export function createId(prefix = 'node'): string {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
    return `${prefix}-${crypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

/** Split a standard multi-game PGN without altering any game text. */
export function splitPgnGames(input: string): string[] {
  const clean = input.replace(/^\uFEFF/, '').trim();
  if (!clean) return [];

  const starts: number[] = [];
  const eventPattern = /^\s*\[Event\s+"/gm;
  let match: RegExpExecArray | null;
  while ((match = eventPattern.exec(clean)) !== null) starts.push(match.index);

  if (starts.length <= 1) return [clean];
  const chunks: string[] = [];
  for (let i = 0; i < starts.length; i += 1) {
    const chunk = clean.slice(starts[i], starts[i + 1] ?? clean.length).trim();
    if (chunk) chunks.push(chunk);
  }
  return chunks;
}

/** Parse one or many PGNs. Invalid games are reported, never silently dropped. */
export function parsePgnCollection(input: string): PgnParseResult {
  const chunks = splitPgnGames(input);
  const games: ParsedGameChoice[] = [];
  const errors: PgnParseResult['errors'] = [];

  chunks.forEach((source, index) => {
    try {
      const record = gameRecordFromPgn(source);
      games.push({
        source,
        meta: record.meta,
        plyCount: record.originalPlyCount,
        record,
      });
    } catch (error) {
      errors.push({
        index,
        message: error instanceof Error ? error.message : String(error),
        excerpt: source.slice(0, 180),
      });
    }
  });

  if (chunks.length === 0) {
    errors.push({ index: 0, message: 'No PGN content was found.', excerpt: '' });
  }
  return { games, errors };
}

export function gameRecordFromPgn(pgn: string): GameRecord {
  const chess = new Chess();
  try {
    chess.loadPgn(pgn, { strict: false });
  } catch (error) {
    throw new Error(`Invalid PGN: ${error instanceof Error ? error.message : String(error)}`);
  }

  const history = chess.history({ verbose: true });
  const headers = chess.getHeaders();
  if (history.length === 0 && /(?:^|\s)(?:[KQRBN]?[a-h]?[1-8]?x?[a-h][1-8]|O-O)(?:[+#])?/m.test(stripPgnMetadata(pgn))) {
    throw new Error('The PGN contains move text, but no legal moves could be reconstructed.');
  }

  const sans = history.map((move) => move.san);
  const identified = identifyOpening(sans);
  const rootFen = history[0]?.before ?? headers.FEN ?? DEFAULT_POSITION;
  // Validate custom start positions explicitly.
  try {
    new Chess(rootFen);
  } catch (error) {
    throw new Error(`Invalid starting position: ${error instanceof Error ? error.message : String(error)}`);
  }

  const now = Date.now();
  const gameId = createId('game');
  const rootId = createId('root');
  const rootTurn = rootFen.split(/\s+/)[1] === 'b' ? 'b' : 'w';
  const nodes: Record<string, GameNode> = {
    [rootId]: {
      id: rootId,
      parentId: null,
      fen: rootFen,
      san: null,
      uci: null,
      moveNumber: Number(rootFen.split(/\s+/)[5] ?? 1),
      color: rootTurn === 'w' ? 'b' : 'w',
      analysis: null,
      analysisBefore: null,
      classification: 'none',
      evalLoss: 0,
      isMainLine: true,
      children: [],
      userPlayed: false,
      branchName: null,
      createdAt: now,
    },
  };
  const originalNodeIds = [rootId];
  let parentId = rootId;

  history.forEach((move) => {
    const nodeId = createId('move');
    const node: GameNode = {
      id: nodeId,
      parentId,
      fen: move.after,
      san: move.san,
      uci: moveToUci(move),
      moveNumber: Number(move.before.split(/\s+/)[5] ?? 1),
      color: move.color,
      analysis: null,
      analysisBefore: null,
      classification: 'none',
      evalLoss: 0,
      isMainLine: true,
      children: [],
      userPlayed: false,
      branchName: null,
      createdAt: now,
    };
    nodes[nodeId] = node;
    nodes[parentId] = { ...nodes[parentId], children: [...nodes[parentId].children, nodeId] };
    originalNodeIds.push(nodeId);
    parentId = nodeId;
  });

  const openingName = headers.Opening || headers.Variation || identified.name;
  const meta: GameMeta = {
    white: headers.White || 'White',
    black: headers.Black || 'Black',
    whiteRating: parseRating(headers.WhiteElo),
    blackRating: parseRating(headers.BlackElo),
    result: headers.Result || '*',
    date: headers.Date || '',
    timeControl: headers.TimeControl || '',
    duration: calculatePgnDuration(headers),
    opening: openingName,
    event: headers.Event || 'Imported game',
    site: headers.Site || '',
    eco: headers.ECO || identified.eco,
  };

  return {
    id: gameId,
    meta,
    rootId,
    nodes,
    originalNodeIds,
    pgn,
    originalPlyCount: history.length,
    createdAt: now,
    updatedAt: now,
    reviewed: false,
    reviewConfig: null,
  };
}

function stripPgnMetadata(pgn: string): string {
  return pgn
    .replace(/^\s*\[[^\]]*\]\s*$/gm, '')
    .replace(/\{[^}]*\}/g, '')
    .replace(/;[^\n]*/g, '')
    .replace(/\([^)]*\)/g, '')
    .replace(/\d+\.(?:\.\.)?/g, '')
    .replace(/1-0|0-1|1\/2-1\/2|\*/g, '');
}

function parseRating(value: string | undefined): number | null {
  if (!value) return null;
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) ? parsed : null;
}

function calculatePgnDuration(headers: Record<string, string>): string {
  const startDate = headers.UTCDate || headers.Date;
  const startTime = headers.UTCTime || headers.StartTime;
  const endDate = headers.EndDate || startDate;
  const endTime = headers.EndTime;
  if (!startDate || !startTime || !endDate || !endTime) return '';
  const normalizeDate = (value: string) => value.replace(/\?/g, '0').replace(/\./g, '-');
  const start = Date.parse(`${normalizeDate(startDate)}T${startTime.replace(/\?/g, '0')}Z`);
  const end = Date.parse(`${normalizeDate(endDate)}T${endTime.replace(/\?/g, '0')}Z`);
  if (!Number.isFinite(start) || !Number.isFinite(end) || end < start) return '';
  const seconds = Math.round((end - start) / 1000);
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);
  const remaining = seconds % 60;
  return hours > 0
    ? `${hours}h ${minutes}m ${remaining}s`
    : `${minutes}m ${remaining}s`;
}

export function moveToUci(move: Pick<Move, 'from' | 'to' | 'promotion'>): string {
  return `${move.from}${move.to}${move.promotion ?? ''}`;
}

export function mainLineNodes(game: GameRecord): GameNode[] {
  return game.originalNodeIds.map((id) => game.nodes[id]).filter(Boolean);
}

export function pathToNode(game: GameRecord, nodeId: string): GameNode[] {
  const path: GameNode[] = [];
  const seen = new Set<string>();
  let current: GameNode | undefined = game.nodes[nodeId];
  while (current && !seen.has(current.id)) {
    seen.add(current.id);
    path.push(current);
    current = current.parentId ? game.nodes[current.parentId] : undefined;
  }
  return path.reverse();
}

export function getBranchRoot(game: GameRecord, nodeId: string): GameNode | null {
  const path = pathToNode(game, nodeId);
  return path.find((node) => node.branchName !== null) ?? null;
}

export interface AddMoveResult {
  game: GameRecord;
  node: GameNode;
  existed: boolean;
}

/**
 * Add a legal move as a child. The imported line and its node objects are never
 * overwritten; choosing a different move creates an explicit branch.
 */
export function addVariationMove(
  game: GameRecord,
  parentId: string,
  from: string,
  to: string,
  promotion: PieceSymbol = 'q',
  branchName?: string,
): AddMoveResult {
  const parent = game.nodes[parentId];
  if (!parent) throw new Error('The selected variation position no longer exists.');

  const chess = new Chess(parent.fen);
  let move: Move;
  try {
    move = chess.move({ from: from as Square, to: to as Square, promotion });
  } catch {
    throw new Error(`Illegal move ${from}–${to} in this position.`);
  }
  if (!move) throw new Error(`Illegal move ${from}–${to} in this position.`);
  const uci = moveToUci(move);

  const existing = parent.children
    .map((id) => game.nodes[id])
    .find((child) => child?.uci === uci);
  if (existing) return { game, node: existing, existed: true };

  const id = createId('variation');
  const startsBranch = parent.children.length > 0;
  const siblingBranches = parent.children.filter((childId) => !game.nodes[childId]?.isMainLine).length;
  const node: GameNode = {
    id,
    parentId,
    fen: move.after,
    san: move.san,
    uci,
    moveNumber: Number(move.before.split(/\s+/)[5] ?? 1),
    color: move.color,
    analysis: null,
    analysisBefore: parent.analysis,
    classification: 'none',
    evalLoss: 0,
    isMainLine: false,
    children: [],
    userPlayed: true,
    branchName: startsBranch ? branchName || `Alternative ${siblingBranches + 1}` : null,
    createdAt: Date.now(),
  };

  const nodes = {
    ...game.nodes,
    [parentId]: { ...parent, children: [...parent.children, id] },
    [id]: node,
  };
  return {
    game: { ...game, nodes, updatedAt: Date.now() },
    node,
    existed: false,
  };
}

export function renameBranch(game: GameRecord, branchRootId: string, name: string): GameRecord {
  const node = game.nodes[branchRootId];
  if (!node || node.isMainLine) return game;
  const clean = name.trim().slice(0, 60) || 'Untitled variation';
  return {
    ...game,
    updatedAt: Date.now(),
    nodes: { ...game.nodes, [branchRootId]: { ...node, branchName: clean } },
  };
}

export function deleteBranch(game: GameRecord, branchRootId: string): GameRecord {
  const root = game.nodes[branchRootId];
  if (!root || root.isMainLine || !root.parentId) return game;
  const toDelete = new Set<string>();
  const visit = (id: string) => {
    if (toDelete.has(id)) return;
    toDelete.add(id);
    game.nodes[id]?.children.forEach(visit);
  };
  visit(branchRootId);

  const nodes = { ...game.nodes };
  toDelete.forEach((id) => delete nodes[id]);
  const parent = nodes[root.parentId];
  if (parent) nodes[root.parentId] = { ...parent, children: parent.children.filter((id) => id !== branchRootId) };
  return { ...game, nodes, updatedAt: Date.now() };
}

export function resetBranch(game: GameRecord, branchRootId: string): GameRecord {
  const root = game.nodes[branchRootId];
  if (!root || root.isMainLine) return game;
  const toDelete = new Set<string>();
  const visit = (id: string) => {
    game.nodes[id]?.children.forEach((childId) => {
      toDelete.add(childId);
      visit(childId);
    });
  };
  visit(branchRootId);
  const nodes = { ...game.nodes };
  toDelete.forEach((id) => delete nodes[id]);
  nodes[branchRootId] = { ...root, children: [] };
  return { ...game, nodes, updatedAt: Date.now() };
}

export function attachNodeAnalysis(
  game: GameRecord,
  nodeId: string,
  analysis: PositionAnalysis,
): GameRecord {
  const node = game.nodes[nodeId];
  if (!node) return game;
  return {
    ...game,
    updatedAt: Date.now(),
    nodes: { ...game.nodes, [nodeId]: { ...node, analysis } },
  };
}

export function uciToSan(fen: string, uci: string): string | null {
  if (!/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(uci)) return null;
  try {
    const chess = new Chess(fen);
    const move = chess.move({
      from: uci.slice(0, 2) as Square,
      to: uci.slice(2, 4) as Square,
      promotion: (uci[4] as PieceSymbol | undefined) ?? 'q',
    });
    return move?.san ?? null;
  } catch {
    return null;
  }
}

export function pvToSan(fen: string, pv: string[], maxPlies = 8): string[] {
  const chess = new Chess(fen);
  const sans: string[] = [];
  for (const uci of pv.slice(0, maxPlies)) {
    if (!/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(uci)) break;
    try {
      const move = chess.move({
        from: uci.slice(0, 2) as Square,
        to: uci.slice(2, 4) as Square,
        promotion: (uci[4] as PieceSymbol | undefined) ?? 'q',
      });
      if (!move) break;
      sans.push(move.san);
    } catch {
      break;
    }
  }
  return sans;
}

/** Export the immutable original PGN. */
export function exportOriginalPgn(game: GameRecord): string {
  return game.pgn;
}

function stripCheckSuffix(san: string): string {
  return san.replace(/[+#]+$/, '');
}

/** Export a readable PGN containing engine annotations and saved branches. */
export function exportAnnotatedPgn(game: GameRecord): string {
  const tags: Record<string, string> = {
    Event: game.meta.event || 'Chess Review Studio analysis',
    Site: game.meta.site || 'Local',
    Date: game.meta.date || '????.??.??',
    Round: '?',
    White: game.meta.white,
    Black: game.meta.black,
    Result: game.meta.result,
    ...(game.meta.whiteRating ? { WhiteElo: String(game.meta.whiteRating) } : {}),
    ...(game.meta.blackRating ? { BlackElo: String(game.meta.blackRating) } : {}),
    ...(game.meta.eco ? { ECO: game.meta.eco } : {}),
    ...(game.meta.opening ? { Opening: game.meta.opening } : {}),
    Annotator: 'Chess Review Studio · Stockfish 18',
  };
  const root = game.nodes[game.rootId];
  if (root.fen !== DEFAULT_POSITION) {
    tags.SetUp = '1';
    tags.FEN = root.fen;
  }
  const header = Object.entries(tags)
    .map(([key, value]) => `[${key} "${value.replace(/"/g, "'")}"]`)
    .join('\n');

  const CLASS_LABELS: Record<string, string> = {
    brilliant: 'Brilliant', great: 'Great', tricky: 'Tricky', best: 'Best',
    excellent: 'Excellent', good: 'Good', book: 'Book', forced: 'Forced',
    inaccuracy: 'Inaccuracy', mistake: 'Mistake', miss: 'Miss', blunder: 'Blunder',
  };
  const CLASS_NAGS: Record<string, string> = {
    brilliant: '$3', great: '$1', tricky: '$5', best: '$1',
    inaccuracy: '$6', mistake: '$2', miss: '$2', blunder: '$4',
  };
  const ERROR_CLASSIFICATIONS = new Set(['inaccuracy', 'mistake', 'miss', 'blunder']);

  const renderMove = (node: GameNode): string => {
    const prefix = node.color === 'w' ? `${node.moveNumber}. ` : `${node.moveNumber}... `;
    const evaluation = node.analysis?.evalWhite;
    const evalTag = evaluation
      ? evaluation.mate !== null
        ? `#${evaluation.mate}`
        : (evaluation.cp ?? 0) > 0
          ? `+${((evaluation.cp ?? 0) / 100).toFixed(2)}`
          : ((evaluation.cp ?? 0) / 100).toFixed(2)
      : null;
    const parent = node.parentId ? game.nodes[node.parentId] : null;
    const bestUci = parent?.analysis?.best?.pv[0];
    const bestSan = bestUci && node.san && uciToSan(parent!.fen, bestUci) !== stripCheckSuffix(node.san)
      ? uciToSan(parent!.fen, bestUci)
      : null;
    const label = node.classification !== 'none' ? CLASS_LABELS[node.classification] ?? null : null;
    const annotation = [
      label,
      evalTag !== null ? `[%eval ${evalTag}]` : null,
      bestSan && ERROR_CLASSIFICATIONS.has(node.classification) ? `best: ${bestSan}` : null,
    ].filter(Boolean).join(' · ');
    const nag = CLASS_NAGS[node.classification];
    return `${prefix}${node.san ?? ''}${nag ? ` ${nag}` : ''}${annotation ? ` {${annotation}}` : ''}`;
  };

  const renderLine = (
    firstId: string,
    seen = new Set<string>(),
    suppressFirstSiblings = false,
  ): string => {
    const parts: string[] = [];
    let currentId: string | undefined = firstId;
    let first = true;
    while (currentId && !seen.has(currentId)) {
      const node: GameNode | undefined = game.nodes[currentId];
      if (!node) break;
      seen.add(currentId);
      let text = renderMove(node);
      if (!first && node.color === 'b') text = text.replace(/^\d+\.\.\.\s*/, '');
      parts.push(text);

      // PGN variations are alternatives to the move just printed. Suppress
      // sibling expansion only at the first node of a recursively rendered
      // branch, otherwise that branch would immediately re-embed the main line.
      if (!(first && suppressFirstSiblings)) {
        const alternatives = node.parentId
          ? game.nodes[node.parentId]?.children.filter((id) => id !== node.id) ?? []
          : [];
        alternatives.forEach((altId) => {
          const alt = game.nodes[altId];
          if (alt && !seen.has(altId)) {
            parts.push(`(${renderLine(altId, new Set(seen), true)})`);
          }
        });
      }

      currentId = node.children[0];
      first = false;
    }
    return parts.join(' ');
  };

  const firstMain = root.children[0];
  const movetext = firstMain ? renderLine(firstMain) : '';
  return `${header}\n\n${movetext}${movetext ? ' ' : ''}${game.meta.result}`;
}
