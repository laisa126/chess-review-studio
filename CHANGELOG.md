# Changelog

All notable changes follow Semantic Versioning.

## [Unreleased]

### Added

- Native Kotlin/Jetpack Compose Android app replacing the Capacitor/WebView shell.
- Native Stockfish `sf_19` (arm64) compiled from pinned source in GitHub Actions and launched as a UCI child process for responsive on-device scanning.
- Dedicated Android GitHub Actions workflow that builds Stockfish, runs Kotlin tests, assembles the debug APK, and verifies the engine binary is packaged.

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
