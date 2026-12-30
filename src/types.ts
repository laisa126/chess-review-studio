// ─────────────────────────────────────────────────────────────────────────────
// Chess Review Studio — core type definitions
// ─────────────────────────────────────────────────────────────────────────────

/** A chess square, e.g. "e4". */
export type Square = string;

/** Engine evaluation from White's perspective. */
export interface EngineEval {
  /** Centipawns from White's perspective. Null when mate. */
  cp: number | null;
  /** Mate in N moves from White's perspective (positive = White mates). Null when not mate. */
  mate: number | null;
  /** Win/draw/loss probabilities (0..1) from White's perspective. */
  wdl?: { win: number; draw: number; loss: number };
  /** Search depth reached. */
  depth: number;
  /** Nodes searched. */
  nodes: number;
  /** Principal variation in UCI. */
  pv: string[];
}

/** One MultiPV candidate line from the engine. */
export interface MultiPVLine {
  multipv: number;
  eval: EngineEval;
  /** Principal variation in UCI. */
  pv: string[];
}

/** Result of analysing a single position. */
export interface PositionAnalysis {
  fen: string;
  /** Best line (MultiPV=1). */
  best: MultiPVLine | null;
  /** All candidate lines (up to MultiPV count). */
  lines: MultiPVLine[];
  /** Engine evaluation of the position, from White's perspective. */
  evalWhite: EngineEval | null;
  depth: number;
  nodes: number;
  /** Whether the position is terminal (mate / stalemate / draw). */
  terminal: boolean;
  /** "checkmate" | "stalemate" | "draw" | null */
  terminalKind: string | null;
}

/** Move classifications, ordered from best to worst. */
export type Classification =
  | 'brilliant'
  | 'great'
  | 'tricky'
  | 'best'
  | 'excellent'
  | 'good'
  | 'book'
  | 'inaccuracy'
  | 'mistake'
  | 'miss'
  | 'blunder'
  | 'forced'
  | 'none';

/** A node in the variation tree. The original game is the main line. */
export interface GameNode {
  id: string;
  parentId: string | null;
  /** FEN of the position AFTER this move (root = start position). */
  fen: string;
  /** SAN of the move that led here (null for root). */
  san: string | null;
  /** UCI of the move that led here (null for root). */
  uci: string | null;
  /** Move number (1-based). */
  moveNumber: number;
  /** 'w' | 'b' — side that made this move. */
  color: 'w' | 'b';
  /** Engine analysis of the position after this move. */
  analysis: PositionAnalysis | null;
  /** Analysis of the position BEFORE this move (for classification). */
  analysisBefore: PositionAnalysis | null;
  /** Classification of this move. */
  classification: Classification;
  /** Eval loss in centipawns (from the mover's perspective, >= 0). */
  evalLoss: number;
  /** Is this node on the original game line? */
  isMainLine: boolean;
  /** Child node ids. First child = main continuation. */
  children: string[];
  /** Whether this node was played by the user in a variation. */
  userPlayed: boolean;
  /** User-facing label when this node starts a variation branch. */
  branchName: string | null;
  /** Timestamp. */
  createdAt: number;
}

/** Game metadata extracted from PGN headers. */
export interface GameMeta {
  white: string;
  black: string;
  whiteRating: number | null;
  blackRating: number | null;
  result: string; // "1-0" | "0-1" | "1/2-1/2" | "*"
  date: string;
  timeControl: string;
  /** Elapsed game time when start/end timestamps exist in the PGN. */
  duration: string;
  opening: string;
  event: string;
  site: string;
  eco: string;
}

/** A complete imported game with its variation tree. */
export interface GameRecord {
  id: string;
  meta: GameMeta;
  /** Root node id (start position). */
  rootId: string;
  /** All nodes keyed by id. */
  nodes: Record<string, GameNode>;
  /** Immutable ordered ids for the imported game's original line. */
  originalNodeIds: string[];
  /** Original PGN text (never mutated). */
  pgn: string;
  /** Number of plies in the original game. */
  originalPlyCount: number;
  createdAt: number;
  updatedAt: number;
  /** Whether a full review has been completed. */
  reviewed: boolean;
  /** Engine config used for the review. */
  reviewConfig: EngineConfig | null;
}

/** Engine / analysis configuration. */
export interface EngineConfig {
  /** Preset name. */
  preset: 'quick' | 'standard' | 'deep' | 'max';
  /** Search depth (0 = use time). */
  depth: number;
  /** Search time in ms (0 = use depth). */
  timeMs: number;
  /** MultiPV count. */
  multiPv: number;
  /** Hash size in MB. */
  hashMb: number;
  /** Threads (where supported). */
  threads: number;
}

/** Analysis progress info. */
export interface AnalysisProgress {
  status: 'idle' | 'loading-engine' | 'analyzing' | 'done' | 'error';
  /** 0..1 fraction of positions analysed. */
  fraction: number;
  /** Human-readable message. */
  message: string;
  /** Current depth reported by Stockfish. */
  depth: number;
  /** Current node count reported by Stockfish. */
  nodes: number;
  /** Current eval string. */
  evalText: string;
}

/** Per-player accuracy / statistics. */
export interface PlayerStats {
  accuracy: number; // 0..100
  /** Estimated performance (NOT an official rating). */
  performanceEstimate: number;
  counts: Record<Classification, number>;
  /** Best move (ply index + SAN). */
  bestMoment: { ply: number; san: string; classification: Classification } | null;
  /** Worst move. */
  worstMoment: { ply: number; san: string; classification: Classification } | null;
}

/** Phase breakdown. */
export interface PhaseStats {
  phase: 'opening' | 'middlegame' | 'endgame';
  white: PlayerStats;
  black: PlayerStats;
  summary: string;
  improvement: string;
  tacticalOpportunities: number;
}

/** Full game report. */
export interface TurningPoint {
  /** Ply index in the main line (0 = starting position). */
  ply: number;
  nodeId: string;
  san: string;
  color: 'w' | 'b';
  /** Expected-score swing for the mover, in [-1, 1]. Negative = chances lost. */
  swing: number;
  description: string;
}

/** A recurring error theme for one side, mined from classified mistakes. */
export interface PlayerPattern {
  color: 'w' | 'b';
  key: string;
  label: string;
  count: number;
  exampleNodeId: string | null;
  exampleSan: string | null;
}

/** Whole-game narrative insights computed from the reviewed main line. */
export interface GameInsights {
  turningPoints: TurningPoint[];
  /** Last ply still classified as book; null when no book moves were found. */
  openingExitPly: number | null;
  /** First ply where the expected score decisively favoured one side. */
  decisivePly: number | null;
  patterns: PlayerPattern[];
  bestStreak: { color: 'w' | 'b' | null; length: number; endPly: number | null };
  /** Short human-readable story of the game. */
  story: string;
}

/** Optional AI coach: free keyless Pollinations endpoint, or bring-your-own-key OpenAI-compatible endpoint. */
export interface AiCoachSettings {
  /** 'pollinations' needs no API key; 'openai-compatible' (or absent, for older saves) uses the user's own key. */
  provider?: 'pollinations' | 'openai-compatible';
  enabled: boolean;
  /** e.g. https://api.openai.com/v1, https://openrouter.ai/api/v1, http://localhost:11434/v1 */
  baseUrl: string;
  /** Stored only in this browser's local database; sent only to baseUrl. */
  apiKey: string;
  model: string;
}

export interface GameReport {
  white: PlayerStats;
  black: PlayerStats;
  phases: PhaseStats[];
  /** Narrative insights (turning points, patterns, story). Optional for older saved reports. */
  insights?: GameInsights;
  opening: string;
  result: string;
  totalMoves: number;
  duration: string;
  /** Methodology notes. */
  methodology: string;
}

/** Usage quota state (local). */
export interface QuotaState {
  date: string; // YYYY-MM-DD
  reviewsUsed: number;
  /** Configurable daily allowance. */
  dailyLimit: number;
}

/** Board display settings. */
export interface BoardSettings {
  orientation: 'w' | 'b';
  showCoordinates: boolean;
  showArrows: boolean;
  showEvalBar: boolean;
  showLegalMoves: boolean;
  showLastMove: boolean;
  theme: 'green' | 'brown' | 'blue' | 'dark';
  pieceSet: 'staunton' | 'modern';
  animationMs: number;
}

/** A verified tactical or positional feature displayed by the coach. */
export interface TacticalInsight {
  id: string;
  type:
    | 'fork'
    | 'pin'
    | 'skewer'
    | 'discovered-attack'
    | 'discovered-check'
    | 'double-check'
    | 'deflection'
    | 'decoy'
    | 'removing-defender'
    | 'overload'
    | 'hanging-piece'
    | 'trapped-piece'
    | 'zwischenzug'
    | 'back-rank'
    | 'sacrifice'
    | 'forced-mate'
    | 'promotion-threat'
    | 'check'
    | 'capture';
  title: string;
  description: string;
  /** Board arrows backed by the detected geometry. */
  arrows: Array<{ from: string; to: string; color: 'green' | 'red' | 'gold' | 'blue' }>;
  confidence: 'verified' | 'engine-backed';
}

/** App settings. */
export interface AppSettings {
  engine: EngineConfig;
  board: BoardSettings;
  theme: 'dark' | 'light';
  dailyReviewLimit: number;
  /** Optional AI coach; absent in settings saved before this feature existed. */
  aiCoach?: AiCoachSettings;
}
