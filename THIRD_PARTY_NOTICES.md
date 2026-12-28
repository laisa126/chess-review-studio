# Third-party notices

Chess Review Studio does not include Chess.com proprietary application code, brand artwork, board textures, or chess-piece assets.

## Stockfish.js / Stockfish

- Component: Stockfish.js 18 lite-single worker and matching WebAssembly binary
- Package: `stockfish@18.0.8`
- Files: `public/engine/stockfish-18-lite-single.js`, `public/engine/stockfish-18-lite-single.wasm`
- Copyright notice: Stockfish.js © 2026 Chess.com, LLC; based on Stockfish by T. Romstad, M. Costalba, J. Kiiski, G. Linscott, and contributors; network attribution appears in the worker header.
- License: GNU General Public License version 3
- Exact upstream tag: https://github.com/nmrugg/stockfish.js/tree/v18.0.8
- Package version: https://www.npmjs.com/package/stockfish/v/18.0.8
- Stockfish source: https://github.com/official-stockfish/Stockfish

The JavaScript file retains its upstream copyright and GPL header. The distribution includes the GPL text and source-location notice beside the engine.

## Native Android Stockfish

- Component: Stockfish `sf_18` compiled from source in GitHub Actions for Android `arm64-v8a`
- Packaging: `lib/arm64-v8a/libstockfish.so` (a PIE executable launched by the Kotlin app over UCI)
- Build: `android/scripts/build-stockfish.sh` downloads the official `sf_18` tag archive, builds with Android NDK `28.2.13676358` (`ARCH=armv8 COMP=ndk`, 16 KB max-page-size alignment), strips the binary, and verifies it by SHA-256 in CI
- License: GNU General Public License version 3
- Source: https://github.com/official-stockfish/Stockfish/tree/sf_18
- Release asset: `stockfish-sf_18-corresponding-source.tar.gz` (exact tarball used for the build, listed in `SHA256SUMS.txt`)

## chess.js

- Component: `chess.js@1.4.0`
- Copyright: Jeff Hlywa and contributors
- License: BSD-2-Clause
- Source: https://github.com/jhlywa/chess.js

Used for legal move generation, PGN parsing, SAN, FEN, game state, and attack queries.

## React and React DOM

- Component: React / React DOM
- License: MIT
- Source: https://github.com/facebook/react

## idb

- Component: idb
- License: ISC
- Source: https://github.com/jakearchibald/idb

## Chess-piece display

The board uses standard Unicode chess symbols (U+265A through U+265F), rendered and styled by the application with installed system fonts. No third-party chess-piece image set is bundled.

## Board sounds

- Component: Move / capture / castle excerpts trimmed and levelled from a user-supplied recording of the board sounds (`Screen_Recording_20261228_144957`), plus PyChess check / promote / illegal recordings (`check1`, `success`, `invalid`; converted to mono, trimmed, gated and levelled for this app)
- Files: `android/app/src/main/res/raw/board_move.wav`, `board_capture.wav`, `board_castle.wav`, `board_check.wav`, `board_promote.wav`, `board_illegal.wav`
- Source: user-supplied recording held by the project owner; https://github.com/pychess/pychess/tree/master/sounds
- License: PyChess recordings are GPL-3.0 (full text in `LICENSE`). Select replays the move clip quieter with slight pitch variation. No Lichess audio is bundled; the clips are mapped to the usual move / capture / castle / check / promote board-sound events.

Dependencies used only for development and CI retain their respective upstream licenses in the npm package metadata and lockfile.
