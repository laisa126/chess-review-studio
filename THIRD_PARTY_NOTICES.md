# Third-party notices

Chess Review Studio is an independent project. It does not include Chess.com application code, account services, coach artwork/voices, board textures, sounds, or classification/coach systems. (The classification
badges are original vector drawings of Chess.com's publicly
published glyph/colour set for its move classifications, drawn
natively in Compose/SVG; no Chess.com icon image files are included.) The Android app bundles 12 PNG chess-piece images documented below; no licence to redistribute Chess.com-owned artwork is claimed by this notice.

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

- Android: the board and figurine SAN use 12 bundled 150×150 PNGs in `android/app/src/main/res/drawable-nodpi/piece_*.png`. Repository documentation identifies them as the ejgfv/Neo-style piece set sourced via the public `GiorgioMegrelli/chess.com-boards-and-pieces` mirror. Any Chess.com-owned artwork remains the property of Chess.com.
- Web: the web board uses standard Unicode chess symbols (U+265A through U+265F), rendered with installed system fonts.

## Board sounds

- Component: Real chess-piece impacts cut, filtered, levelled and lightly layered into move / capture / castle / check / promote / select / illegal cues. The generation script is `android/scripts/generate-board-sounds.py`.
- Files: `android/app/src/main/res/raw/board_*.wav`
- Source: “chess pieces.wav” by simone_ds, Freesound sound 366065, https://freesound.org/people/simone_ds/sounds/366065/
- License: Creative Commons CC0 1.0 (public-domain dedication). No attribution is required. The bundled sounds are short excerpts and mixes of that recording; the previous user-supplied and PyChess sound clips are no longer bundled.

Dependencies used only for development and CI retain their respective upstream licenses in the npm package metadata and lockfile.
