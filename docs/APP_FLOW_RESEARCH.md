# App flow audit & review-screen research

Date: 2026-12-26. Scope: the Android (Kotlin/Compose) app flow and the
review screen — what works, what was missing/broken, what was fixed in
the accompanying tranche, and the remaining backlog measured against
Chess.com Game Review, the Lichess analysis board, and comparable
open-source review apps.

External sources consulted (public docs/code only; no proprietary
assets, code or formulas were copied):

- Chess.com Help — “How do I use Game Review on the app?”
  https://support.chess.com/en/articles/10328363-how-do-i-use-game-review-on-the-app
- Chess.com Help — “How does Game Review work?”
  https://support.chess.com/en/articles/8584089-how-does-game-review-work
- Lichess analysis board architecture (lila `AnalyseCtrl`, game tree,
  variations, first/last/exit-variation navigation, keyboard map)
  https://deepwiki.com/lichess-org/lila/10.1-analysis-board-ui
- ritstar/chess-game-review (open-source browser review with
  non-destructive explore, back-to-game, undo, keyboard nav, copy PGN)
  https://github.com/ritstar/chess-game-review
- verbalchess “Review Games” PR (centred move list, issue jumping,
  explore-by-playing-moves with engine lines)
  https://github.com/verbalchess/verbalchess.github.io/pull/175

## App flow (as shipped)

1. **Landing** — import cards (Chess.com / Paste PGN / Open file /
   Sample), sample-game card, review-option presets + board toggles,
   linked-account card, recent stored games, import menu. Every card
   and toggle is wired; the bottom CTA opens the file picker.
2. **Import** — Paste PGN (validates non-blank), link Chess.com by
   username (public games list, unlink, auto-load on open), OpenDocument
   file, bundled Opera Game sample. Games persist to internal storage
   (`ReviewedGamesStore`, cap 30) and the last session (game + ply +
   cached analysis) restores without a re-scan after process death.
3. **Scan** — loading a game scans once (preset depth), the board shows
   the pinned status strip + progress panel, navigation cancels the
   scan, and finishing auto-opens the summary.
4. **Summary** — coach sentence, tappable eval graph, players/accuracy,
   Skills row, classification counts (row tap jumps to the first move
   of that class), expandable avg-cp-loss, Game Rating, Advanced Stats
   (per-row expand + View All), Share/New Game menu, key moments
   (tap jumps to the ply), Start Review.
5. **Review screen** — caption slot, single coach bubble (headline
   badge + eval pill), player strips (colour disc/avatar, flip button
   on the bottom strip), full-width board (last-move highlight,
   classification badge, best/hint/threat arrows, tap-select with
   legal targets, sounds/animation), clocks when the PGN carries
   times, move strip, Next, contextual tabs
   (Options/Moves/Explain/Best/Skills, or Show/Best/Retry on bad
   moves), Settings sheet, Moves sheet (auto-scrolls to current ply).

## Verified working in code (no defects found)

- No empty/stub click handlers anywhere in `ChessReviewApp.kt`.
- Settings: preset, auto-analyze, sounds, arrows, animation are all
  persisted (`board_settings`) and honoured by the board; Analyze /
  This position / Stop are correctly enabled-gated; POV flip is
  reachable from the player strip, the Settings sheet and the Summary
  header, and manual flips persist as the remembered preference.
- Back behaviour: from review with a finished scan → Summary; without
  → landing (game kept in storage). Summary back returns to review.
- Moves sheet taps jump and close; it auto-scrolls to the current ply
  (also follows the scan preview while scanning).
- Summary graph, classification rows, key moments, expanders and
  View-All-Stats all navigate/toggle as labelled.
- Board taps are correctly routed: quiz modes capture taps; normal
  taps select only side-to-move pieces and show legal targets;
  sounds/animation are disabled while scanning or in quizzes;
  rotation is display-only and never touches PGN/analysis.

## Gaps found and fixed in this tranche

1. **No first/last move jump.** The move strip had only ‹ ›.
   Lichess exposes first/last/exit-variation as first-class actions.
   → Added « (first) and » (last) buttons flanking ‹ ›, with
   TalkBack descriptions on all four strip buttons.
2. **Exploring a move silently destroyed the recorded game.** Tapping
   a piece and a target square mid-game called `makeMove`, truncating
   every later move and overwriting the stored game — even when the
   played move was the recorded one. Lichess instead creates a
   variation in its game tree; comparable web reviewers offer
   explore + “back to game”/undo. → Interim guard (full variations
   are backlog P1): replaying the recorded move just advances;
   a different mid-game move now asks “Replace the rest of this
   game?” with the SAN and the number of moves at stake, and only an
   explicit confirm replaces. End-of-game exploration still just
   plays. The decision is a pure, unit-tested function
   (`exploreMoveAction` + `ExploreGuardTest`).
3. **Retry/Skills failed silently when unavailable.** Retry needs a
   stored best move for the position before the move; Skills needs
   built drills. Tapping did nothing. → Both tabs now render dimmed
   and disabled until their precondition exists.
4. **Copy/Share PGN unreachable from the review screen.** The lambdas
   existed but were only exposed via the Summary’s Share (after a
   successful scan). → Settings sheet gains Copy PGN / Share PGN
   buttons whenever a game is loaded (copy feedback shows in the
   sheet’s status card).
5. **No keyboard navigation.** → ←/→ step, Home/End jump to
   start/end on the review screen (physical/BT keyboards, tablets),
   reusing the same navigation path as the move strip (manual jumps
   exit trainer modes).
6. **Screenshot drift** in the Settings sheet render (stale “Flip”
   row, shortened tip) — generator updated; all previews regenerated
   per the standing rule.

## Backlog (prioritised, from research)

- **P1 — True variations.** Replace the linear move list with a game
  tree (Lichess model): explored moves become variations, “back to
  game/mainline” returns untouched, undo steps back. This retires the
  replace-confirmation dialog. Needs a tree data model + tree-aware
  move list; largest single item.
- **P1 — “Show” playback.** Chess.com’s Show plays the engine’s
  predicted sequence on the board step-by-step (with Hide to return);
  ours shows one hint arrow. Needs a PV playback state machine over
  `PositionAnalysis.pv` with prev/next through the line.
- **P1 — Decide what “Next” means.** Chess.com mobile’s Next jumps to
  the next *key* move; ours steps one ply (with the strip for
  scrubbing). Either keep ply-stepping (simpler, predictable with the
  strip) or add a “next key moment” affordance alongside. Product
  decision, not yet taken.
- **P2 — Drag-and-drop pieces.** Tap-tap works (and suits quizzes);
  drag is the desktop/tablet expectation. Pointer-drag with drop
  highlighting on the existing board is self-contained.
- **P2 — Tappable engine lines.** The Analysis panel shows best/PV as
  text; tapping a line to preview/play it (as in lichess/ritstar) is
  missing.
- **P2 — “Reviewing as” filter.** Chess.com highlights/classifies
  with a myself/both scope; ours always covers both players.
- **P2 — Coach options.** Voice (TTS) on/off, hide coach avatar,
  hide Skills — parity items from Chess.com’s mobile gear menu; the
  avatar is currently always drawn.
- **P3 — Small navigation aids.** Jump-to-ply input, ±10 jumps,
  autoplay through the review, captured-material row, opening name
  in the coach bubble (Chess.com web shows it, tappable).
- **P3 — Dead code.** `GameTabContent` and `AnalysisTab`/`selectedTab`
  are remnants of the pre-coach-play tab system and are never called;
  remove in a cleanup pass (Copy PGN was rescued from the same area
  in this tranche).

## This tranche’s changes

- `ChessViewModel.kt` — `exploreMoveAction` guard (+enum), pending
  replacement state, `confirmPendingReplace`/`cancelPendingReplace`,
  pending cleared on navigation and on game change.
- `ChessReviewApp.kt` — first/last strip buttons with semantics
  descriptions; disabled Retry/Skills tab states; Settings Copy/Share
  PGN; replace-confirmation dialog; keyboard navigation
  (←/→/Home/End) via a shared `navTo`.
- `ExploreGuardTest.kt` — unit tests for the explore decision.
- `docs/previews/generate_previews.py` + regenerated PNGs — strip
  arrows, Settings POV/copy-share rows, full tip text.
- `README.md` — screenshot alt text updated for the new strip/rows.
