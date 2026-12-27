# Analysis UI plan — what sticks, what moves

Goal: while Stockfish is analysing/scanning, the things you watch every
second must never scroll away, and everything you only visit occasionally
must move out of the way into tabs/panels.

## Rule of thumb

- **Sticky (pinned, always visible during analysis):** board, eval bar +
  numeric eval, best move, move counter/turn, live engine meta
  (depth/nodes/nps), scan progress + **Stop**, prev/next/flip navigation,
  and the tab switcher itself.
- **Movable (scrolls or lives in a tab):** presets, auto-analyze toggle,
  analysis detail (PV), engine status text, move list, review summary,
  game info, copy/exports, import actions.

## Android (native Kotlin/Compose) — implemented

The review screen is no longer one long `verticalScroll` column. Only the
active tab's content scrolls.

| Zone | Contents | Behaviour |
|---|---|---|
| Header (pinned) | App title + **Import ▾** menu (Paste PGN / Open file / Load sample) | Import used to take a full-height button row above the board; now one compact menu. Multi-game chips stay pinned under it when a PGN contains several games. |
| Status strip (pinned) | Game title, eval, `Best …`, `Move x/y`, turn/status or live depth•nodes•nps, **Stop** while busy, determinate scan progress bar (or indeterminate while searching a single position) | All glanceable scan state in one strip directly above the board. |
| Board (pinned) | Eval bar stretched to exactly the board height (was a fixed 320dp that mismatched smaller screens) | Board size is width-driven in portrait and capped at 52% of screen height so short landscape screens keep the pinned chrome on-screen. |
| Navigation (pinned) | \|< < > >\| Flip directly under the board | Thumb-reachable while following a scan. |
| Tabs (pinned) | **Moves · Engine · Game** | One tap away; Engine tab shows `●` while scanning. Starting a scan auto-switches to Moves. |
| Moves tab (scrolls) | Vertical paired move list (move number, White cell, Black cell), classification colour dot + short label per move | Replaces the horizontal chip strip (hard to scan, never auto-centred on the current ply). Auto-scrolls to the current ply, and follows the scan preview ply-by-ply during a full-game scan; manual scrolling is not fought (`isScrollInProgress` guard). |
| Engine tab (scrolls) | Engine status/message card, preset selector (Quick/Balanced/Deep), auto-analyze switch, Analyze game / This position / Stop, detailed Stockfish panel (eval, best, PV, meta) | Everything needed to *start* analysis, nothing needed to *watch* it. |
| Game tab (scrolls) | Review summary (or hint), game info, Copy PGN | Post-scan results live here instead of pushing the board down. |

Structured scan progress: `ChessUiState.scanCurrent/scanTotal` track the
0-based scan position so the strip can render a real progress fraction
instead of parsing the progress text.

## Web — implemented

- **Desktop (≥981px):** board column is `position: sticky` under the
  sticky topbar; the coach/insight column already scrolls internally.
- **Tablet (761–980px, single column):** topbar is sticky again (it used
  to become `relative` and scroll away), the workspace becomes a flex
  column (a grid item's sticky range is confined to its grid area, a flex
  item's is the whole container), and the board column sticks under the
  topbar with an opaque background while coach/move panels scroll beneath
  it. Board width is capped at `56vh` so the sticky block leaves a usable
  scroll viewport.
- **Phone (≤760px):** the full board + player strips + toolbar is too
  tall to pin without crushing the scroll area, so instead the **topbar
  (game, Review/Analysis/Variations tabs, Stop/Review game) stays sticky**
  and the existing sticky **move controls** stay pinned above the bottom
  nav. The board scrolls with the page.
- **Short landscape phones:** sticky board disabled (viewport too short);
  two-column layout with internally scrolling insight panel is kept.

## Clone-style Game Review screens (Android) — screenshot reference pass

Layout inspired by a popular chess app's Game Review flow, reimplemented
with our own icons, glyphs and copy (no copied artwork/assets):

- **Summary screen** (auto-opens when a scan finishes; also via header
  back arrow or Skills → Review summary): coach bubble with a
  data-generated sentence, tappable evaluation graph (tap a ply to jump
  to it), Players row (names from PGN White/Black headers, initial
  avatars — white player gets the light box, black the dark box),
  per-player Accuracy (Lichess-style cp-loss formula), classification
  counts table (Great/Excellent/Good/Inaccuracy/Mistake/Blunder with
  colour badge + per-colour counts, expandable chevron revealing average
  cp loss), tappable Key moments (worst 3 moves by cp loss), Copy PGN +
  Import row, and a pinned full-width **Start Review** button.
  Deliberately omitted: fabricated stats (game rating, opening/tactics/
  strategy grades, premium locks) — only real computed values are shown.
- **Review screen**: header (back-to-summary, centred title, flip,
  settings→Engine), coach bubble above the board (classification badge,
  headline like "c4 is a mistake", eval chip, explanation with best-move
  hint), slim move-counter/progress strip, board with a classification
  badge on the destination square, a reference-style horizontal move
  strip with inline classification symbols, and a pinned bottom bar
  (Moves / Explain / Best / Skills + big Next). Best runs/refreshes the
  current-position analysis; Explain opens the Engine tab.

## Deliberately not done yet (backlog)

- Android: captured-material/player strips above/below the board; tap a
  PV move to play it; compact-board toggle for very small heights;
  opening-book detection for a real Book count (currently only moves the
  engine labels are counted).
- Web phone: experiment with a shrunk sticky board (dropping player
  strips + board toolbar while stuck) once the tablet pattern is proven
  on real devices.
- Both: remember last-used tab/pane per game.
