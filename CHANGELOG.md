# Changelog

All notable changes follow Semantic Versioning.

## [Unreleased]

### Added

- App screenshot previews in `docs/previews/` (summary, move-by-move review at the last book move, and scrolled summary details) cloned from the reference Game Review screens — flipped board with outlined pieces, coach bubble, book badges, Brilliant/Great/Book/Mistake/Miss/Blunder counts, Game Rating and Advanced Stats — embedded in the README; regenerable with `python3 docs/previews/generate_previews.py`.
- Android app UI cloned to the same reference design: flipped full-width Green board (#EBECD0/#739552) with outlined vector pieces, coach avatar bubble, Explain/Best/Skills + Next bar, Brilliant/Great/Book/Mistake/Miss/Blunder taxonomy with a built-in opening book, and the warm dark theme.
- Screenshot previews restored to the design measured from the reference Game Review screens (warm dark theme, white coach bubble, circular classification badges in chess.com token colours, green Start Review/Next); board and piece rendering unchanged.
- Android app UI wired to the reference Game Review screens with measured values (warm dark theme, white coach bubble, circular badges in chess.com token colours #26C2A3/#749BBF/#D5A47D/#FFA459/#FF7769/#FA412D, white/dark accuracy and Game Rating boxes, Advanced Stats, Share/New Game, green gradient Next/Start Review), keeping the Green board with ejgfv piece PNGs from GiorgioMegrelli/chess.com-boards-and-pieces wired dynamically into the live board.
- Premium UI polish pass (same measured Chess.com palette and layout; board and pieces untouched): subtle vertical-gradient screen background around the measured base colour; header back/flip/engine buttons are now soft circular surface chips; the bottom Explain/Best/Skills/Next bar is a floating rounded dock with a border, animated selected-tab colour (muted grey to accent green), spring icon pop for the active tab, and press-scale feedback; move-list cells and move-strip chips animate background/text colour and pop-scale when selected; coach bubbles (review and summary) gained soft shadows, borders and badge shadows; the summary eval card, classification badges, accuracy boxes and key-moment cards gained elevation, borders and clipped ripples; all cards (status, scan strip, engine panel, game tab, key moments) unified to 16dp corners with 1dp borders and gentle elevation; avg-cp-loss and Advanced Stats details now expand/collapse with animated height/fade and rotating chevrons; dialogs use the themed surface container with 20dp corners; section labels gained letter tracking; the empty state was rebuilt as a premium onboarding panel (knight medallion, title, subtitle, full-width 52dp buttons) with a fade/slide entrance; green CTAs have a deeper soft shadow.
- Screen-by-screen audit: every screen and control in the code is now present in the app and wired to real logic. Removed dead code that existed only in source (the unused EvalBar and NavigationControls composables and the unused goBack/goToEnd ViewModel functions). Gave the previously decorative summary elements working logic: tapping a classification row (Brilliant/Great/Book/Mistake/Miss/Blunder) jumps to the first move with that label; the Advanced Stats rows (Opening/Tactics/Strategy) expand to show real computed stats (book-move counts and last book move, worst mistake/blunder moment, average centipawn loss per player); "View All Stats" toggles all three stat details. All other screens/controls (header back/flip/engine, board tap-to-move with legal-move highlights, move strip and move list navigation, Next/Best/tabs, scan presets and auto-analyze, Stop, copy/share PGN, file/paste/sample/Chess.com import, game chips, eval graph scrubbing, key-moment cards, chevron avg-cp-loss) were verified against the ViewModel and already execute real logic.
- Import games from Chess.com by username: fetches the player's latest monthly archive from the Chess.com public API, lists the games (players, ratings, result, time class) and loads the chosen PGN into the review board. Available from the import menu, the Game tab, the summary New Game menu and the empty state; includes the INTERNET permission and friendly errors for unknown users, rate limits and offline failures.
- App animations and screen transitions: summary/review AnimatedContent transitions, animated tab content and coach-bubble text changes, expanding/collapsing scan status strip, sliding piece entry and spring badge pop on the board, animated current-move chip in the move strip, and press-scale feedback on the green Next/Start Review buttons.
- Native Kotlin/Jetpack Compose Android app replacing the Capacitor/WebView shell.
- Native Stockfish `sf_19` (arm64) compiled from pinned source in GitHub Actions and launched as a UCI child process for responsive on-device scanning.
- Dedicated Android GitHub Actions workflow that builds Stockfish, runs Kotlin tests, assembles the debug APK, and verifies the engine binary is packaged.
- Sticky analysis layout: on Android the board, eval/best-move strip, scan progress with Stop, and navigation stay pinned while only the active tab (Moves/Engine/Game) scrolls; the move list is now a paired vertical list that auto-scrolls and follows scans. On web the review topbar stays sticky on tablet/mobile and the board sticks on larger screens. See `docs/ANALYSIS_UI_PLAN.md`.
- Clone-style Game Review screens on Android (own icons/copy, inspired by a popular chess app's review flow): summary screen with coach bubble, tappable eval graph, player accuracy and classification-count table, plus a review screen with coach bubble, destination-square classification badge, horizontal move strip, and Moves/Explain/Best/Skills + Next bottom bar. A finished scan now opens the summary automatically.

## [1.0.0] - 2026-12-26

### Added

- Local PGN file/paste/sample import with multi-game selection and explicit parse errors.
- Immutable original-game and nested variation-tree model.
- Real Stockfish.js 19 lite WASM analysis in a Web Worker with UCI cancellation safety.
- Full-game analysis, MultiPV candidates, progress, position cache, and terminal-state handling.
- Expected-score-based move classification with strict Book, Great, Brilliant, Forced, and Miss rules.
- Position-backed coach explanations and conservative tactical geometry detection.
- Interactive green-and-cream chessboard with click, drag, promotion, arrows, highlights, coordinates, flip, touch, and keyboard controls.
- Retry training with progressive hints and engine-verified attempts.
- Evaluation graph, report, phase accuracy, classification statistics, and educational performance estimates.
- IndexedDB game library, search/filter, original PGN export, and annotated variation export.
- Configurable local quota, engine presets, board themes, dark/light themes, and cache controls.
- Responsive Liquid Glass navigation and controls for desktop, tablet, and mobile.
- Offline PWA assets and same-origin engine caching.
- GitHub Actions CI and versioned production release workflows with ZIP, metadata, and SHA-256 checksums.
- Unit coverage for PGN reconstruction, special moves, variation immutability, classification, tactics, and reports.
