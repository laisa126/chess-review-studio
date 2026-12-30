import { Chess } from 'chess.js';
import type {
  AnalysisProgress,
  EngineConfig,
  EngineEval,
  GameRecord,
  PositionAnalysis,
} from '../types';
import { cacheAnalysis, findReusableAnalysis, getCachedAnalysis, pruneAnalysisCache } from '../storage/database';
import { classifyGame } from '../chess/classification';
import { pathToNode } from '../chess/gameModel';
import { EngineCancelledError, StockfishClient } from './engineClient';

export const ENGINE_PRESETS: Record<EngineConfig['preset'], EngineConfig> = {
  quick: { preset: 'quick', depth: 11, timeMs: 0, multiPv: 2, hashMb: 16, threads: 1 },
  standard: { preset: 'standard', depth: 15, timeMs: 0, multiPv: 3, hashMb: 32, threads: 1 },
  deep: { preset: 'deep', depth: 19, timeMs: 0, multiPv: 3, hashMb: 64, threads: 1 },
  max: { preset: 'max', depth: 22, timeMs: 0, multiPv: 4, hashMb: 128, threads: 1 },
};

export interface ReviewCallbacks {
  onProgress?: (progress: AnalysisProgress & { position: number; total: number }) => void;
  /** Receives immutable partial results after every position. */
  onGameUpdate?: (game: GameRecord) => void;
}

function terminalEvaluation(fen: string): PositionAnalysis | null {
  const chess = new Chess(fen);
  let terminalKind: string | null = null;
  let evaluation: EngineEval | null = null;

  if (chess.isCheckmate()) {
    terminalKind = 'checkmate';
    // The side to move is checkmated.
    const whiteWon = chess.turn() === 'b';
    evaluation = {
      cp: null,
      mate: whiteWon ? 1 : -1,
      wdl: whiteWon ? { win: 1, draw: 0, loss: 0 } : { win: 0, draw: 0, loss: 1 },
      depth: 0,
      nodes: 0,
      pv: [],
    };
  } else if (chess.isStalemate()) {
    terminalKind = 'stalemate';
  } else if (chess.isInsufficientMaterial()) {
    terminalKind = 'insufficient-material';
  } else if (chess.isDrawByFiftyMoves()) {
    terminalKind = 'fifty-move-draw';
  }

  if (!terminalKind) return null;
  if (!evaluation) {
    evaluation = {
      cp: 0,
      mate: null,
      wdl: { win: 0, draw: 1, loss: 0 },
      depth: 0,
      nodes: 0,
      pv: [],
    };
  }
  return {
    fen,
    best: null,
    lines: [],
    evalWhite: evaluation,
    depth: 0,
    nodes: 0,
    terminal: true,
    terminalKind,
  };
}

function repetitionEvaluation(game: GameRecord, nodeId: string): PositionAnalysis | null {
  const path = pathToNode(game, nodeId);
  const current = game.nodes[nodeId];
  if (!current) return null;
  const key = current.fen.split(/\s+/).slice(0, 4).join(' ');
  const occurrences = path.filter(
    (node) => node.fen.split(/\s+/).slice(0, 4).join(' ') === key,
  ).length;
  if (occurrences < 3) return null;
  const evaluation: EngineEval = {
    cp: 0,
    mate: null,
    wdl: { win: 0, draw: 1, loss: 0 },
    depth: 0,
    nodes: 0,
    pv: [],
  };
  return {
    fen: current.fen,
    best: null,
    lines: [],
    evalWhite: evaluation,
    depth: 0,
    nodes: 0,
    terminal: true,
    terminalKind: 'threefold-repetition',
  };
}

function cachedProgress(analysis: PositionAnalysis): AnalysisProgress {
  return {
    status: 'done',
    fraction: 1,
    message: `Loaded cached depth ${analysis.depth}`,
    depth: analysis.depth,
    nodes: analysis.nodes,
    evalText: analysis.evalWhite && analysis.evalWhite.mate !== null
      ? `${analysis.evalWhite.mate > 0 ? '' : '−'}M${Math.abs(analysis.evalWhite.mate)}`
      : `${((analysis.evalWhite?.cp ?? 0) / 100).toFixed(2)}`,
  };
}

async function resolveAnalysis(
  engine: StockfishClient,
  game: GameRecord,
  nodeId: string,
  config: EngineConfig,
  onProgress?: (progress: AnalysisProgress) => void,
  signal?: AbortSignal,
): Promise<PositionAnalysis> {
  const node = game.nodes[nodeId];
  if (!node) throw new Error('Cannot analyse a missing game node.');

  const terminal = terminalEvaluation(node.fen) ?? repetitionEvaluation(game, nodeId);
  if (terminal) return terminal;

  try {
    const cached = await getCachedAnalysis(node.fen, config);
    if (cached) {
      onProgress?.(cachedProgress(cached));
      return cached;
    }
    // Exact-config miss: a deeper analysis cached earlier (e.g. from the
    // Deep preset) fully satisfies a shallower request — reuse it instead
    // of searching again.
    const reusable = await findReusableAnalysis(node.fen, config);
    if (reusable) {
      onProgress?.(cachedProgress(reusable.analysis));
      return reusable.analysis;
    }
  } catch (error) {
    // IndexedDB can be unavailable in strict private-browser modes. Analysis
    // remains functional; only caching is skipped.
    console.warn('Analysis cache read failed:', error);
  }

  const analysis = await engine.analyzePosition(node.fen, config, onProgress, signal);
  try {
    await cacheAnalysis(node.fen, config, analysis);
  } catch (error) {
    console.warn('Analysis cache write failed:', error);
  }
  return analysis;
}

/** Analyse every original position sequentially with the real WASM engine. */
export async function reviewGame(
  engine: StockfishClient,
  sourceGame: GameRecord,
  config: EngineConfig,
  callbacks: ReviewCallbacks = {},
  signal?: AbortSignal,
): Promise<GameRecord> {
  const ids = sourceGame.originalNodeIds;
  let game: GameRecord = {
    ...sourceGame,
    nodes: { ...sourceGame.nodes },
    reviewed: false,
    reviewConfig: config,
  };

  // Keep the whole review scan under a minute however long the game is:
  // split a 48s budget across all positions (never above the preset's own
  // per-position cap when one is configured). The board stays where the
  // user left it throughout; only progress updates flow back.
  const perPositionMs = Math.max(
    60,
    Math.min(
      config.timeMs > 0 ? config.timeMs : 2_000,
      Math.floor(48_000 / Math.max(1, ids.length)),
    ),
  );
  const effectiveConfig: EngineConfig = { ...config, timeMs: perPositionMs };

  engine.newGame();
  for (let index = 0; index < ids.length; index += 1) {
    if (signal?.aborted) throw new EngineCancelledError();
    const nodeId = ids[index];
    const progressBase = index / ids.length;
    const analysis = await resolveAnalysis(
      engine,
      game,
      nodeId,
      effectiveConfig,
      (positionProgress) => {
        callbacks.onProgress?.({
          ...positionProgress,
          position: index + 1,
          total: ids.length,
          fraction: progressBase + positionProgress.fraction / ids.length,
          message: `Position ${index + 1}/${ids.length} · ${positionProgress.message}`,
        });
      },
      signal,
    );

    const node = game.nodes[nodeId];
    game = {
      ...game,
      updatedAt: Date.now(),
      nodes: {
        ...game.nodes,
        [nodeId]: { ...node, analysis },
      },
    };
    if (index > 0) game = classifyGame(game, [nodeId]);
    callbacks.onGameUpdate?.(game);
  }

  game = { ...game, reviewed: true, reviewConfig: config, updatedAt: Date.now() };
  callbacks.onGameUpdate?.(game);
  callbacks.onProgress?.({
    status: 'done',
    fraction: 1,
    message: 'Game review complete',
    depth: 0,
    nodes: 0,
    evalText: 'Done',
    position: ids.length,
    total: ids.length,
  });
  void pruneAnalysisCache();
  return game;
}

/** Analyse a newly created branch node and, when necessary, its parent. */
export async function analyzeVariationNode(
  engine: StockfishClient,
  sourceGame: GameRecord,
  nodeId: string,
  config: EngineConfig,
  onProgress?: (progress: AnalysisProgress) => void,
  signal?: AbortSignal,
): Promise<GameRecord> {
  let game = sourceGame;
  const node = game.nodes[nodeId];
  if (!node) throw new Error('Variation node not found.');

  if (node.parentId) {
    const parent = game.nodes[node.parentId];
    if (parent && !parent.analysis) {
      const parentAnalysis = await resolveAnalysis(engine, game, parent.id, config, onProgress, signal);
      game = {
        ...game,
        nodes: { ...game.nodes, [parent.id]: { ...parent, analysis: parentAnalysis } },
      };
    }
  }

  const current = game.nodes[nodeId];
  const analysis = current.analysis ?? await resolveAnalysis(engine, game, nodeId, config, onProgress, signal);
  game = {
    ...game,
    updatedAt: Date.now(),
    nodes: { ...game.nodes, [nodeId]: { ...current, analysis } },
  };
  return classifyGame(game, [nodeId]);
}
