# Architecture

## Design goals

1. Keep all core chess and analysis functionality local.
2. Keep Stockfish off the UI thread.
3. Preserve imported games independently from experiments.
4. Make every engine-derived value traceable to actual UCI output.
5. Permit a future server engine without rewriting product screens.
6. Degrade safely on low-memory and private-browser environments.

## Layers

### React product layer

`App.tsx` coordinates screen state, the selected tree node, active navigation line, engine cancellation, settings, quota state, persistence, exports, and keyboard navigation. Screens receive typed game data and callbacks; they do not issue raw UCI commands.

The board is a custom accessible grid. Legal targets come from a fresh `Chess` instance for the displayed FEN. Click, drag, promotion selection, arrow overlays, check highlighting, coordinate orientation, and touch swipe are contained in `ChessBoard.tsx`.

### Rules and game model

`chess/gameModel.ts` is the authoritative PGN and tree boundary.

- `parsePgnCollection` splits standard multi-game files and returns both valid records and explicit errors.
- `gameRecordFromPgn` asks chess.js to reconstruct every move and records post-move FEN, SAN, and UCI.
- `originalNodeIds` is never regenerated from branch children.
- `addVariationMove` validates a move against the parent FEN and appends or reuses a child.
- delete/reset operations refuse to modify main-line roots.
- annotated export recursively emits saved variations.

A node’s FEN represents the position **after** its move. The root contains the initial position and a null move.

### Engine boundary

`engine/engineClient.ts` owns one classic Web Worker containing Stockfish.js 19 lite. It performs the UCI handshake, configures Hash/Threads/MultiPV/WDL, parses `info` lines, converts side-to-move scores to a single White perspective, and resolves only after `bestmove`.

Searches are serialized. Cancellation sends `stop` and drains the old search’s mandatory `bestmove` before a new `go`, preventing a stale result from completing the wrong request.

`engine/analysisService.ts` adds:

- terminal-state handling
- path-based repetition detection
- IndexedDB cache lookup/write
- sequential full-review orchestration
- partial immutable game updates
- variation-node analysis
- abort propagation

`StockfishClient` can be replaced by a provider that returns `PositionAnalysis`; UI and classification modules do not depend on raw worker messages.

### Interpretation layer

- `classification.ts`: expected-score model, rating-aware thresholds, strict Brilliant/Great/Miss logic.
- `tactics.ts`: conservative geometry and engine-backed motif detection.
- `coach.ts`: position-specific prose assembled from verified move facts, evaluation change, candidates, material, tactics, and response PV.
- `retry.ts`: progressive hints and expected-score acceptance.
- `report.ts`: accuracy, moments, phase grouping, counts, and educational performance estimate.
- `openings.ts`: compact offline common-opening prefix index.

### Persistence

IndexedDB database `chess-review-studio` has stores for:

- `games`: full records keyed by game id, indexed by timestamps
- `analyses`: position results keyed by full FEN plus engine configuration
- `preferences`: settings and daily quota state

Games and original PGN text live in the same atomic record but in separate immutable fields. Cache failures are non-fatal; analysis continues without persistence.

## Position synchronization

The selected node id is the single synchronization key. Board FEN, move-list highlight, coach, evaluation bar, graph cursor, tactical arrows, and candidate lines all derive from that node or its parent. An active branch tip preserves navigation context when stepping backward along a branch.

## Evaluation orientation

UCI reports scores relative to the side to move. The client converts every centipawn, mate, and WDL result to White’s perspective at parse time. Consumers therefore never guess score orientation.

## Terminal state

Checkmate, stalemate, insufficient material, and fifty-move state are checked before invoking Stockfish. Threefold repetition is counted along the active tree path using the first four FEN fields. Agreement draws are metadata results, not fabricated terminal board states.

## Offline strategy

Vite uses a relative base. Production service-worker installation pre-caches the app shell, icon, manifest, engine worker, and WASM. Runtime static assets are cached after successful same-origin requests. The development server does not install the service worker.

## Security and privacy

- No dynamic HTML injection is used.
- Imported PGN metadata is rendered by React as text.
- No remote API, font, image, analytics, or CDN is required.
- No credential input exists in the browser application.
- Release credentials are GitHub’s ephemeral workflow token only.
- Engine and dependency integrity are checked in CI.

## Extension points

A future server engine should implement the typed analysis contract, include explicit user consent, preserve White score orientation, return real depth/nodes/PV, and use authenticated server-side quota enforcement. A complete ECO database can replace `openings.ts` without affecting game reconstruction.
