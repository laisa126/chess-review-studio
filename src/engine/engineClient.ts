import type {
  AnalysisProgress,
  EngineConfig,
  EngineEval,
  MultiPVLine,
  PositionAnalysis,
} from '../types';

/** Error thrown when an engine search is deliberately cancelled. */
export class EngineCancelledError extends Error {
  constructor() {
    super('Engine analysis was cancelled.');
    this.name = 'EngineCancelledError';
  }
}

interface ActiveSearch {
  fen: string;
  sideToMove: 'w' | 'b';
  lines: Map<number, MultiPVLine>;
  maxDepth: number;
  nodes: number;
  targetDepth: number;
  targetTimeMs: number;
  settled: boolean;
  resolve: (analysis: PositionAnalysis) => void;
  reject: (error: Error) => void;
  onProgress?: (progress: AnalysisProgress) => void;
  abortCleanup?: () => void;
}

const INIT_TIMEOUT_MS = 30_000;

/**
 * A small UCI client around the real Stockfish.js WASM worker.
 *
 * Stockfish runs entirely off the UI thread. Searches are serialized because
 * one UCI engine can only analyse one position at a time. Call `stop()` before
 * starting a higher-priority search to cancel the current one safely.
 */
export class StockfishClient {
  private worker: Worker | null = null;
  private readyPromise: Promise<void> | null = null;
  private readyResolve: (() => void) | null = null;
  private readyReject: ((error: Error) => void) | null = null;
  private active: ActiveSearch | null = null;
  private commandQueue: string[] = [];
  /** Resolves when a cancelled UCI search emits its mandatory bestmove. */
  private stopDrain: Promise<void> | null = null;
  private stopDrainResolve: (() => void) | null = null;
  private initialized = false;
  private destroyed = false;
  private initTimer: number | null = null;
  private listeners = new Set<(line: string) => void>();

  /** Initialize Stockfish and wait for the UCI ready handshake. */
  initialize(): Promise<void> {
    if (this.destroyed) return Promise.reject(new Error('Engine client was destroyed.'));
    if (this.readyPromise) return this.readyPromise;

    const pending = new Promise<void>((resolve, reject) => {
      this.readyResolve = resolve;
      this.readyReject = reject;

      try {
        // Keep the engine and its matching WASM binary together. document.baseURI
        // makes this work both at / and in a portable release subdirectory.
        const url = new URL('engine/stockfish-18-lite-single.js', document.baseURI);
        this.worker = new Worker(url, { name: 'chess-review-stockfish' });
        this.worker.addEventListener('message', this.handleMessage);
        this.worker.addEventListener('error', this.handleWorkerError);
        this.worker.addEventListener('messageerror', this.handleMessageError);
        this.send('uci');

        this.initTimer = window.setTimeout(() => {
          const error = new Error(
            'Stockfish did not initialize in time. Try again or choose a lighter analysis preset.',
          );
          this.readyReject?.(error);
          this.failActive(error);
          this.resetWorkerForRetry();
        }, INIT_TIMEOUT_MS);
      } catch (error) {
        reject(error instanceof Error ? error : new Error(String(error)));
      }
    });

    this.readyPromise = pending.catch((error) => {
      this.resetWorkerForRetry();
      throw error;
    });
    return this.readyPromise;
  }

  /** Subscribe to raw UCI output (useful for diagnostics). */
  subscribe(listener: (line: string) => void): () => void {
    this.listeners.add(listener);
    return () => this.listeners.delete(listener);
  }

  /** Analyse one FEN with MultiPV and return the real engine result. */
  async analyzePosition(
    fen: string,
    config: EngineConfig,
    onProgress?: (progress: AnalysisProgress) => void,
    signal?: AbortSignal,
  ): Promise<PositionAnalysis> {
    await this.initialize();
    if (!this.worker || !this.initialized) throw new Error('Stockfish is not ready.');
    if (signal?.aborted) throw new EngineCancelledError();

    // A UCI worker has one search slot. A cancelled search must emit bestmove
    // before another `go`; otherwise that stale bestmove could finish the new
    // request. Drain it explicitly instead of relying on an arbitrary delay.
    if (this.active) await this.stop();
    if (this.stopDrain) await this.stopDrain;

    return new Promise<PositionAnalysis>((resolve, reject) => {
      const side = fen.split(/\s+/)[1] === 'b' ? 'b' : 'w';
      const search: ActiveSearch = {
        fen,
        sideToMove: side,
        lines: new Map(),
        maxDepth: 0,
        nodes: 0,
        targetDepth: config.depth,
        targetTimeMs: config.timeMs,
        settled: false,
        resolve,
        reject,
        onProgress,
      };
      this.active = search;

      if (signal) {
        const abort = () => {
          if (this.active === search && !search.settled) {
            search.settled = true;
            search.reject(new EngineCancelledError());
            this.active = null;
            this.commandQueue = [];
            this.beginStopDrain();
          }
        };
        signal.addEventListener('abort', abort, { once: true });
        search.abortCleanup = () => signal.removeEventListener('abort', abort);
      }

      try {
        this.send(`setoption name Hash value ${Math.max(1, Math.min(512, config.hashMb))}`);
        this.send(`setoption name Threads value ${Math.max(1, config.threads)}`);
        this.send(`setoption name MultiPV value ${Math.max(1, Math.min(5, config.multiPv))}`);
        this.send('setoption name UCI_ShowWDL value true');
        this.send('isready');
        // Commands sent after isready are ordered by UCI, but we intentionally
        // queue the actual search until the next readyok in handleMessage.
        const goParts = ['go'];
        if (config.depth > 0) goParts.push(`depth ${config.depth}`);
        if (config.timeMs > 0) goParts.push(`movetime ${Math.max(50, config.timeMs)}`);
        if (goParts.length === 1) goParts.push('depth 15');
        this.commandQueue = [
          `position fen ${fen}`,
          goParts.join(' '),
        ];
        onProgress?.({
          status: 'analyzing',
          fraction: 0,
          message: 'Stockfish is preparing the position…',
          depth: 0,
          nodes: 0,
          evalText: '—',
        });
      } catch (error) {
        this.failActive(error instanceof Error ? error : new Error(String(error)));
      }
    });
  }

  /** Stop the active search and wait for Stockfish's UCI bestmove acknowledgement. */
  async stop(): Promise<void> {
    const current = this.active;
    if (!current) {
      if (this.stopDrain) await this.stopDrain;
      return;
    }
    if (!current.settled) {
      current.settled = true;
      current.abortCleanup?.();
      current.reject(new EngineCancelledError());
      this.active = null;
    }
    this.commandQueue = [];
    this.beginStopDrain();
    if (this.stopDrain) await this.stopDrain;
  }

  private beginStopDrain(): void {
    if (this.stopDrain) return;
    this.stopDrain = new Promise<void>((resolve) => {
      let completed = false;
      const finish = () => {
        if (completed) return;
        completed = true;
        this.stopDrain = null;
        this.stopDrainResolve = null;
        resolve();
      };
      this.stopDrainResolve = finish;
      // A hard timeout recovers from a worker that crashed between go and stop.
      window.setTimeout(finish, 1_500);
      this.send('stop');
    });
  }

  /** Reset the engine's transposition state before a new full game. */
  newGame(): void {
    this.send('ucinewgame');
    this.send('isready');
  }

  /** A single client wraps exactly one worker. */
  workerCount(): number {
    return 1;
  }

  /** Terminate the worker and release its WASM memory. */
  destroy(): void {
    this.destroyed = true;
    this.failActive(new EngineCancelledError());
    this.resetWorkerForRetry();
  }

  /** Clear a failed/crashed worker while allowing initialize() to retry. */
  private resetWorkerForRetry(): void {
    if (this.initTimer !== null) window.clearTimeout(this.initTimer);
    this.initTimer = null;
    this.stopDrainResolve?.();
    this.stopDrain = null;
    this.stopDrainResolve = null;
    this.commandQueue = [];
    this.worker?.terminate();
    this.worker = null;
    this.initialized = false;
    this.readyPromise = null;
    this.readyResolve = null;
    this.readyReject = null;
  }

  private send(command: string): void {
    this.worker?.postMessage(command);
  }

  private handleMessage = (event: MessageEvent): void => {
    if (typeof event.data !== 'string') {
      if (event.data?.type === 'engine-error') {
        const error = new Error(event.data.error || 'Stockfish failed to load.');
        this.readyReject?.(error);
        this.failActive(error);
        this.resetWorkerForRetry();
      }
      return;
    }

    const line = event.data.trim();
    this.listeners.forEach((listener) => listener(line));

    if (line === 'uciok') {
      this.send('setoption name CanOutputEngineDownloadProgress');
      this.send('isready');
      return;
    }

    if (line === 'readyok') {
      if (!this.initialized) {
        this.initialized = true;
        if (this.initTimer !== null) window.clearTimeout(this.initTimer);
        this.readyResolve?.();
      }
      if (this.active && this.commandQueue.length) {
        const queued = this.commandQueue.splice(0);
        queued.forEach((command) => this.send(command));
      }
      return;
    }

    if (line.startsWith('info ')) {
      this.parseInfo(line);
      return;
    }

    if (line.startsWith('bestmove ')) {
      if (this.stopDrainResolve) this.stopDrainResolve();
      else this.finishSearch();
    }
  };

  private parseInfo(line: string): void {
    const search = this.active;
    if (!search || search.settled || !line.includes(' score ')) return;

    const depth = Number(line.match(/\bdepth (\d+)/)?.[1] ?? 0);
    const nodes = Number(line.match(/\bnodes (\d+)/)?.[1] ?? 0);
    const elapsedMs = Number(line.match(/\btime (\d+)/)?.[1] ?? 0);
    const multipv = Number(line.match(/\bmultipv (\d+)/)?.[1] ?? 1);
    const cpMatch = line.match(/\bscore cp (-?\d+)/);
    const mateMatch = line.match(/\bscore mate (-?\d+)/);
    const wdlMatch = line.match(/\bwdl (\d+) (\d+) (\d+)/);
    const pvRaw = line.match(/\bpv (.+)$/)?.[1] ?? '';
    const pv = pvRaw ? pvRaw.trim().split(/\s+/) : [];
    if (!cpMatch && !mateMatch) return;

    // UCI scores are relative to the side to move. Store every score from
    // White's perspective so graphing and classification stay unambiguous.
    const sign = search.sideToMove === 'w' ? 1 : -1;
    const rawCp = cpMatch ? Number(cpMatch[1]) : null;
    const rawMate = mateMatch ? Number(mateMatch[1]) : null;
    const engineEval: EngineEval = {
      cp: rawCp === null ? null : rawCp * sign,
      mate: rawMate === null ? null : rawMate * sign,
      depth,
      nodes,
      pv,
    };

    if (wdlMatch) {
      const raw = {
        win: Number(wdlMatch[1]) / 1000,
        draw: Number(wdlMatch[2]) / 1000,
        loss: Number(wdlMatch[3]) / 1000,
      };
      engineEval.wdl = search.sideToMove === 'w'
        ? raw
        : { win: raw.loss, draw: raw.draw, loss: raw.win };
    }

    search.lines.set(multipv, { multipv, eval: engineEval, pv });
    search.maxDepth = Math.max(search.maxDepth, depth);
    search.nodes = Math.max(search.nodes, nodes);

    const fraction = search.targetDepth > 0
      ? Math.min(0.98, depth / search.targetDepth)
      : search.targetTimeMs > 0
        ? Math.min(0.98, elapsedMs / search.targetTimeMs)
        : 0;
    search.onProgress?.({
      status: 'analyzing',
      fraction,
      message: `Searching at depth ${depth.toString()}…`,
      depth,
      nodes,
      evalText: formatEngineEval(engineEval),
    });
  }

  private finishSearch(): void {
    const search = this.active;
    if (!search || search.settled) return;
    search.settled = true;
    search.abortCleanup?.();

    const lines = [...search.lines.values()].sort((a, b) => a.multipv - b.multipv);
    const best = lines[0] ?? null;
    const result: PositionAnalysis = {
      fen: search.fen,
      best,
      lines,
      evalWhite: best?.eval ?? null,
      depth: search.maxDepth,
      nodes: search.nodes,
      terminal: false,
      terminalKind: null,
    };
    search.onProgress?.({
      status: 'done',
      fraction: 1,
      message: `Depth ${search.maxDepth.toString()} complete`,
      depth: search.maxDepth,
      nodes: search.nodes,
      evalText: best ? formatEngineEval(best.eval) : '—',
    });
    this.active = null;
    search.resolve(result);
  }

  private failActive(error: Error): void {
    const search = this.active;
    if (!search || search.settled) return;
    search.settled = true;
    search.abortCleanup?.();
    this.active = null;
    search.reject(error);
  }

  private handleWorkerError = (event: ErrorEvent): void => {
    const error = new Error(event.message || 'Stockfish worker crashed.');
    this.readyReject?.(error);
    this.failActive(error);
    this.resetWorkerForRetry();
  };

  private handleMessageError = (): void => {
    const error = new Error('Could not read a message from the Stockfish worker.');
    this.readyReject?.(error);
    this.failActive(error);
    this.resetWorkerForRetry();
  };
}

export function formatEngineEval(evaluation: EngineEval | null): string {
  if (!evaluation) return '—';
  if (evaluation.mate !== null) return evaluation.mate > 0 ? `M${evaluation.mate}` : `−M${Math.abs(evaluation.mate)}`;
  const pawns = (evaluation.cp ?? 0) / 100;
  if (Math.abs(pawns) < 0.005) return '0.00';
  return `${pawns > 0 ? '+' : '−'}${Math.abs(pawns).toFixed(2)}`;
}


/** Structural engine interface used by the analysis service (single client or pool). */
export interface EngineLike {
  analyzePosition(
    fen: string,
    config: EngineConfig,
    onProgress?: (progress: AnalysisProgress) => void,
    signal?: AbortSignal,
  ): Promise<PositionAnalysis>;
  newGame(): void;
  stop(): Promise<void>;
  workerCount(): number;
}

/**
 * How many parallel engine workers to run for a scan. An explicit choice
 * (1..6) is honoured; 0 means Auto — up to 6 workers on desktop-class
 * machines, 2 on coarse-pointer (touch) devices, never more than the
 * reported core count.
 */
export function planWorkerCount(configured: number, hardwareConcurrency: number, coarsePointer: boolean): number {
  if (configured > 0) return Math.max(1, Math.min(6, Math.floor(configured)));
  const cores = Math.max(1, hardwareConcurrency || 2);
  return coarsePointer ? Math.min(2, cores) : Math.min(6, cores);
}

/**
 * A small pool of Stockfish workers that analyses positions concurrently.
 * Tasks acquire an idle client (creating one up to the pool size) or wait
 * FIFO for the next release, so a whole-game scan submitted in order still
 * runs in game order while using every core.
 */
export class StockfishPool implements EngineLike {
  private clients: StockfishClient[] = [];
  private idle: StockfishClient[] = [];
  private retired = new Set<StockfishClient>();
  private waiters: Array<(client: StockfishClient) => void> = [];
  private size: number;

  constructor(private readonly factory: () => StockfishClient, size = 1) {
    this.size = Math.max(1, Math.floor(size) || 1);
  }

  workerCount(): number {
    return this.size;
  }

  setSize(nextSize: number): void {
    this.size = Math.max(1, Math.floor(nextSize) || 1);
    let excess = this.clients.length - this.size;
    while (excess > 0 && this.idle.length > 0) {
      const client = this.idle.pop()!;
      this.clients = this.clients.filter((candidate) => candidate !== client);
      client.destroy();
      excess -= 1;
    }
    for (const client of this.clients) {
      if (excess <= 0) break;
      if (!this.idle.includes(client) && !this.retired.has(client)) {
        this.retired.add(client);
        excess -= 1;
      }
    }
    this.pumpWaiters();
  }

  private pumpWaiters(): void {
    while (this.waiters.length > 0) {
      const idle = this.idle.pop();
      if (idle) {
        this.waiters.shift()!(idle);
        continue;
      }
      if (this.clients.length < this.size) {
        const client = this.factory();
        this.clients.push(client);
        this.waiters.shift()!(client);
        continue;
      }
      break;
    }
  }

  private acquire(): Promise<StockfishClient> {
    const idle = this.idle.pop();
    if (idle) return Promise.resolve(idle);
    if (this.clients.length < this.size) {
      const client = this.factory();
      this.clients.push(client);
      return Promise.resolve(client);
    }
    return new Promise((resolve) => this.waiters.push(resolve));
  }

  private release(client: StockfishClient): void {
    if (this.retired.has(client)) {
      this.retired.delete(client);
      this.clients = this.clients.filter((candidate) => candidate !== client);
      client.destroy();
      this.pumpWaiters();
      return;
    }
    const waiter = this.waiters.shift();
    if (waiter) {
      waiter(client);
      return;
    }
    this.idle.push(client);
  }

  async analyzePosition(
    fen: string,
    config: EngineConfig,
    onProgress?: (progress: AnalysisProgress) => void,
    signal?: AbortSignal,
  ): Promise<PositionAnalysis> {
    const client = await this.acquire();
    try {
      return await client.analyzePosition(fen, config, onProgress, signal);
    } finally {
      this.release(client);
    }
  }

  newGame(): void {
    for (const client of this.clients) client.newGame();
  }

  async stop(): Promise<void> {
    await Promise.all(this.clients.map((client) => client.stop()));
  }

  destroy(): void {
    for (const client of this.clients) client.destroy();
    this.clients = [];
    this.idle = [];
    this.retired.clear();
    this.waiters = [];
  }
}
