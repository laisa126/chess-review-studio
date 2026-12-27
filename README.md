# Chess Review Studio

A local-first chess game review and interactive analysis application built with React, TypeScript, chess.js, IndexedDB, and **real Stockfish 18 WASM**.

Chess Review Studio provides a familiar green-and-cream analysis board, move-by-move engine review, MultiPV alternatives, Retry training, evaluation graphs, transparent accuracy reporting, and an immutable “what if?” variation tree. All core chess and engine work runs in the browser. No Chess.com account or analysis server is required.

> **Independent project:** This software is inspired by modern chess-analysis workflows but is not affiliated with, endorsed by, or built from Chess.com proprietary code, branding, formulas, or assets.

## Product highlights

- **PGN import:** file upload, paste editor, standard Chess.com exports, comments, headers, custom FEN starts, and multiple games per file.
- **Legal reconstruction:** chess.js validates SAN, FEN, castling, en passant, promotions, checkmate, stalemate, fifty-move state, and legal moves.
- **Real local engine:** Stockfish.js 19 lite and its matching WASM binary run in a dedicated Web Worker through UCI.
- **Full-game review:** every original position is analyzed, cached, synchronized, and classified from actual before/after engine results.
- **MultiPV candidates:** up to five engine candidates with evaluation and playable principal variations.
- **Immutable variation tree:** play either side from any position; the imported PGN and original node sequence are never overwritten.
- **Retry training:** progressive position-derived hints, engine-checked attempts, best-move reveal, and continuation reveal.
- **Verified coach:** explanations use the move, position, engine scores, material, legal geometry, principal variation, and conservative tactical detection.
- **Interactive evaluation graph:** real per-ply values, classification markers, click-to-navigate, and separate branch paths.
- **Game report:** per-side accuracy, classification counts, phase summaries, key moments, and clearly labeled Studio performance estimates.
- **Private game library:** IndexedDB storage, search, filters, deletion, original PGN export, and annotated variation export.
- **Configurable engine:** Quick, Standard, Deep, and Max presets; depth, MultiPV, and hash controls.
- **Configurable local quota:** daily full-review allowance, with no charge for reopening completed reviews or manual exploration.
- **Responsive Liquid Glass UI:** desktop analysis workspace, tablet layout, mobile bottom tabs, touch board, swipe navigation, and keyboard controls.
- **Offline-ready PWA:** same-origin engine assets and a service worker cache the application after the first production load.

## App previews

Renders of **every screen in the Android (Kotlin/Compose) app**, matching the current UI exactly — the empty start screen and import menu, the Paste PGN and Chess.com import dialogs, the review board mid-game on the flipped board (6...♞Nf6 with Great badge and best-move arrow), the scanning state with game chips, the Engine and Game bottom tabs, and the complete Game Review summary (eval graph, player accuracy, classification counts, Game Rating, expanded Advanced Stats and key moments). They are generated from the app's own colour tokens, piece PNGs and formulas (sample game: Morphy's Opera Game, Paris 1858). Sources and generator live in [`docs/previews/`](docs/previews/generate_previews.py); run `python3 docs/previews/generate_previews.py` (Playwright/Chromium) to regenerate them after UI changes. Panel colours and the classification badge palette are measured from the reference screenshots and follow the public chess.com.design design language, matching the chess.com tokens documented in [ALL-CHESS](https://github.com/rogeralukka/ALL-CHESS)'s `docs/CHESSCOM_REFERENCE.md` (`#81B64C` green, `#26C2A3` Brilliant, `#749BBF` Great, `#D5A47D` Book, `#FFA459` Mistake, `#FF7769` Miss, `#FA412D` Blunder). The review board is rendered with the Green board and ejgfv pieces from [GiorgioMegrelli/chess.com-boards-and-pieces](https://github.com/GiorgioMegrelli/chess.com-boards-and-pieces) — board and piece images composited by FEN from Black's perspective, with last-move highlight and coordinates. Coach and player avatar illustrations are original drawings made for this project.

<p align="center"><b>Start and import</b></p>

<p align="center">
  <img src="docs/previews/android-empty.png" width="250" alt="Empty start screen (first thing on open, no board): Chess Review Studio title with Import button, green knight medallion, Import a game to start reviewing heading, Import from Chess.com, Load sample game, Paste PGN and Open file buttons, and a Review options card with Quick/Balanced/Deep preset chips plus Auto-analyze on import, Move sounds, Best-move arrow and Piece animation toggles">
  <img src="docs/previews/android-import-menu.png" width="250" alt="Import dropdown menu on the empty start screen: Paste PGN, Import from Chess.com, Open file, Load sample game">
</p>

<p align="center"><b>Import dialogs</b></p>

<p align="center">
  <img src="docs/previews/android-paste-dialog.png" width="250" alt="Paste PGN dialog over the review screen: PGN text field with the Opera Game moves, Cancel and Load game buttons">
  <img src="docs/previews/android-chesscom-dialog.png" width="250" alt="Import from Chess.com dialog: username field with magnuscarlsen entered, Cancel and Fetch games buttons">
  <img src="docs/previews/android-chesscom-games.png" width="250" alt="Games by magnuscarlsen dialog listing recent games with ratings, results, time class and rated/casual, plus a Close button">
</p>

<p align="center"><b>Reviewing a game</b></p>

<p align="center">
  <img src="docs/previews/android-review.png" width="250" alt="Move-by-move review on the flipped board after 6...Nf6: coach bubble Nf6 is the best move (+0.31) with Stockfish line, Great badge on f6, best-move arrow, move strip, paired move list, Best move and Next buttons, and the Moves/Engine/Game bottom tabs">
  <img src="docs/previews/android-review-scanning.png" width="250" alt="Review while the whole game is being scanned: Scanning game progress strip (12/34 positions), multi-game chips, board and move list with the green Next button">
</p>

<p align="center"><b>Bottom tabs</b></p>

<p align="center">
  <img src="docs/previews/android-engine.png" width="250" alt="Engine tab showing the analysis panel: Analyze game, This position and Stop buttons, Stockfish +0.31 card, Best move and Next above the bottom tabs">
  <img src="docs/previews/android-engine-setup.png" width="250" alt="Engine tab top view: Stockfish sf_18 ready status card (34/34 positions scanned, Balanced), Quick/Balanced/Deep scan preset buttons, Auto-analyze position toggle and Board options (Move sounds, Best-move arrow, Piece animation)">
  <img src="docs/previews/android-game.png" width="250" alt="Game tab: Review summary primary button and Import dropdown, Import game from Chess.com button, and the PGN title card (Paul Morphy vs Duke Karl / Count Isouard, Paris 1858, 1-0)">
</p>

<p align="center"><b>Game Review summary</b></p>

<p align="center">
  <img src="docs/previews/android-summary.png" width="250" alt="Game Review summary: coach bubble about tough moments, evaluation graph card, Players Paul Morphy (P) and Duke Karl / Count Isouard (D), Accuracy 66.6 / 9.6, Brilliant/Great/Book/Mistake/Miss/Blunder counts, Game Rating 1433 / 1062 and the green Start Review button">
  <img src="docs/previews/android-summary-details.png" width="250" alt="Scrolled summary with the average centipawn loss row expanded (White 9 cp, Black 48 cp), Game Rating boxes and the collapsed Advanced Stats rows (Opening, Tactics, Strategy)">
  <img src="docs/previews/android-summary-stats.png" width="250" alt="Summary with Advanced Stats expanded (Opening, Tactics and Strategy details with lock icons), View All Stats toggle, Share and New Game buttons, and the Key moments list (15... Nxd7 Blunder, 9... b5 Miss, 13... Rxd7 Miss)">
</p>


## Screens and workflows

The application includes:

1. Home / dashboard
2. File and sample import
3. PGN paste editor
4. Full review loading and progress
5. Review highlights
6. Move-by-move review
7. Interactive analysis
8. Variation explorer and branch management
9. Retry training
10. Evaluation graph
11. Game report
12. Saved-game library
13. Engine, board, theme, storage, and quota settings

## Architecture

```text
React interface
  ├─ custom interactive board (click, drag, promotion, arrows, touch)
  ├─ review / coach / report / retry / library screens
  └─ immutable application state
          │
          ├─ chess.js rules + PGN/FEN/SAN reconstruction
          ├─ variation-tree model (original ids kept separately)
          ├─ classification, tactics, coach, and report modules
          ├─ IndexedDB game + position-analysis cache
          └─ UCI engine client
                 │
                 └─ classic Web Worker
                       └─ Stockfish.js 19 lite → Stockfish WASM
```

The engine boundary accepts and returns typed position-analysis objects. A server-side provider can later implement the same boundary without changing the board or report model. See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Engine integrity

The checked-in matching engine pair is:

- `public/engine/stockfish-18-lite-single.js`
- `public/engine/stockfish-18-lite-single.wasm`

Both come from the `stockfish` npm package version `19.0.2`. The JavaScript worker resolves the WASM file beside itself. The production verification script checks that both assets exist, checks the WASM magic bytes and minimum size, and confirms the Stockfish.js identity/license header.

The lite engine is single-threaded, so it works without cross-origin isolation and is suitable for static hosting. The UI remains responsive because searches never execute on the main thread. Search depth and node values shown in the UI come from UCI `info` output; the application does not fabricate depth.

## Classification methodology

Classifications are based on **expected-score loss**, not a random centipawn lookup. The model uses Stockfish WDL when present. If WDL is unavailable, White expected score is approximated by:

```text
E_white = 1 / (1 + 10 ^ (−centipawns / 400))
```

A mover’s loss is the difference between the expected result under Stockfish’s best play before the move and the expected result after the played move. Baseline boundaries are:

| Maximum expected-score loss | Baseline label |
|---:|---|
| 0.006 | Best / Excellent |
| 0.022 | Excellent |
| 0.055 | Good |
| 0.105 | Inaccuracy |
| 0.205 | Mistake |
| above 0.205 | Blunder |

PGN ratings adjust those boundaries modestly and transparently: lower-rated players receive slightly wider pedagogical bands; advanced players receive slightly tighter bands. Missing ratings use the neutral factor.

Additional strict rules:

- **Book** requires an exact prefix in the bundled offline opening index, a small expected-score loss, and an early original-game ply.
- **Forced** requires exactly one legal move.
- **Best** requires the played UCI move to match MultiPV line 1 (within a small search-stability tolerance).
- **Great** requires the first choice to be uniquely important compared with MultiPV line 2.
- **Brilliant** requires a top engine move, a meaningful legally capturable material offer, a sound expected result, and a non-opening position. A normal top move is never automatically Brilliant.
- **Miss** requires a verified missed forced mate or a concrete forcing engine opportunity from a materially favorable expected result.

Full details are in [`docs/CLASSIFICATION.md`](docs/CLASSIFICATION.md).

## Accuracy and performance estimates

Per-move accuracy is:

```text
move accuracy = 100 × exp(−8.5 × expected-score loss)
```

Player accuracy is the arithmetic mean of analyzed move scores. Book and legally forced moves score 100. The Studio performance estimate anchors to available PGN ratings and adjusts for accuracy and result. It is explicitly educational and **is not an official Chess.com, FIDE, USCF, or federation rating**.

## Tactical verification

The built-in detector reports only patterns it can support with legal geometry or engine data. It verifies direct checks, double/discovered checks, forks, slider pins/skewers, directly hanging targets, promotion threats, candidate sacrifices, and forced engine mates. Arrows are generated from the squares used by that verification.

It intentionally does not claim perfect coverage of every deflection, decoy, overload, zwischenzug, trapped piece, or long combination. Stockfish principal variations remain the objective source of tactical correctness.

## Variation safety

Every node stores an id, parent id, post-move FEN, SAN, UCI, mover, engine result, classification, best lines, analysis status, child ids, branch metadata, and provenance. `originalNodeIds` is an independent immutable sequence. Adding an alternative appends a child; it cannot replace an imported node.

Supported branch actions:

- create and nest variations
- play both sides
- resume from any branch position
- rename, reset, and delete a branch
- compare branch and original evaluations
- save in IndexedDB
- export annotated PGN with recursive variations

## Keyboard and touch controls

| Input | Action |
|---|---|
| Left Arrow | Previous position |
| Right Arrow | Next position |
| Home | Starting position |
| End | End of active line |
| Space | Autoplay / pause |
| Tap/click source then target | Play a legal move |
| Drag and drop | Play a legal move |
| Horizontal board swipe | Previous / next position |

Promotion opens a piece chooser. Mobile layouts keep the evaluation bar and move controls beside or immediately below the board.

## Local development

Requirements: Node.js 20.19 or newer and npm.

```bash
npm ci
npm run dev
```

Source validation:

```bash
npm run validate
```

Individual checks:

```bash
npm run typecheck
npm run lint
npm run test
```

The official production build and versioned ZIP are produced by GitHub Actions. A local build remains available for contributors:

```bash
npm run build
npm run verify:build
```

The Android app is a separate native **Kotlin/Jetpack Compose** project under `android/`. GitHub Actions builds it entirely in CI: the workflow installs the Android SDK/NDK, compiles Stockfish `sf_18` from the pinned official source tarball (`android/scripts/build-stockfish.sh`), packages the arm64 engine as `lib/arm64-v8a/libstockfish.so`, runs the Kotlin unit tests, and assembles the R8-minified release APK signed with the debug key (`chess-review-studio-<tag>-android-release.apk`). The Kotlin app launches that native binary as a UCI child process — no WebView and no WASM worker — so position/game scanning is serialized, cancellable, and restartable like a desktop engine. Because the APK uses a debug signature, treat it as an evaluation/sideload build rather than a store-ready signed release.

## GitHub Actions

### Continuous Integration

`.github/workflows/ci.yml` runs on main pushes, pull requests, and manual dispatch. It:

1. installs from `package-lock.json`
2. verifies the npm cache and audits dependencies
3. runs TypeScript checks
4. lints source
5. runs automated tests
6. builds with Vite
7. verifies all production and engine artifacts
8. uploads the static web build

### Android Kotlin CI

`.github/workflows/android.yml` runs on `main` pushes and pull requests that touch `android/**` (and on manual dispatch). It installs JDK 17, Android SDK platform 35/build-tools, and NDK `28.2.13676358`; builds Stockfish `sf_18` from source for `arm64-v8a` with 16 KB page-size alignment; runs `./gradlew testDebugUnitTest assembleDebug`; verifies `lib/arm64-v8a/libstockfish.so` and `classes.dex` are packaged; and uploads the debug APK as a workflow artifact.

The Android review flow follows a Game Review pattern: a summary screen (coach bubble, tappable evaluation graph, per-player accuracy and classification counts, key moments, Start Review) opens automatically when a scan finishes, and the review screen pins the coach bubble (classification badge, headline, eval chip, explanation), the board with a destination-square classification badge, a horizontal move strip, and a Moves/Explain/Best/Skills + Next bottom bar, while presets/engine detail and the auto-scrolling paired move list live in the tabs below. The web review keeps its topbar — and, on larger screens, the board — sticky while the coach and move panels scroll. See `docs/ANALYSIS_UI_PLAN.md` for the sticky-vs-scrollable rationale.

### Production Release

`.github/workflows/release.yml` runs for `v*.*.*` tags, published releases, and manual dispatch. It repeats the web validation/build steps, packages a portable ZIP, builds the native Stockfish binary and Kotlin debug APK in GitHub Actions, includes the corresponding Stockfish source archives, generates release metadata and SHA-256 checksums, and uploads compiled assets to the corresponding GitHub Release.

GitHub Actions—not the development workspace—is the release build authority.

## Static deployment

Vite emits relative asset URLs, so the release ZIP can be hosted at a domain root or subdirectory. Serve the extracted files over HTTPS with the Stockfish JS and WASM files in `engine/`. No backend or special cross-origin headers are required for the included single-threaded engine.

## Privacy and storage

- No game or position is sent to a remote analysis service.
- IndexedDB stores games, original PGNs, variation trees, preferences, quota state, and cached analysis.
- The cache key includes the full FEN and engine configuration.
- Cache pruning keeps long-running installations bounded.
- Clearing the analysis cache does not delete games.
- A stronger future server engine should be opt-in and documented before sending positions.

## Honest limitations

- Full deep review can be slow on low-memory phones; Quick mode is recommended there.
- The included web WASM engine uses one thread. Threads greater than one require a different cross-origin-isolated build.
- The native Android APK targets arm64 devices running Android 10/API 29 or newer and is debug-signed. Advanced web-only surfaces (nested variation tree editing, Retry training, and the IndexedDB library) remain in the web app; the Kotlin app focuses on import, board review, playback, and fast native Stockfish scanning/classification.
- The offline opening index covers common families, not every ECO line.
- Pattern detection is conservative and deliberately incomplete.
- Threefold repetition is detected from the active variation path; a FEN alone cannot encode repetition history.
- Browser storage can be cleared by the user or operating system, so important annotated PGNs should be exported.

## Project structure

```text
src/
  chess/       PGN/model, openings, classification, tactics, coach, Retry, report
  components/  board, graph, move list, coach, variation tree, glass navigation
  engine/      UCI worker client and full/position analysis services
  screens/     home/import, review, Retry, report, library, settings
  storage/     IndexedDB database and cache
public/
  engine/      Stockfish.js/WASM plus license and source notices
  icons/       original app icon
android/       native Kotlin/Jetpack Compose app (Stockfish UCI process, chess/PGN core)
  scripts/     build-stockfish.sh — compiles Stockfish sf_18 with the NDK in CI
.github/
  workflows/   web CI, Android Kotlin CI, and production release automation
scripts/       production artifact verification
```

## Licensing

Chess Review Studio source is licensed under **GPL-3.0-or-later**. The bundled Stockfish.js/Stockfish engine is GPLv3 software. chess.js is BSD-2-Clause. See [`LICENSE`](LICENSE), [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md), and [`SOURCE_OFFER.md`](SOURCE_OFFER.md).

Chess-piece rendering uses standard Unicode chess symbols styled by the application; no Chess.com piece art or board assets are included.
