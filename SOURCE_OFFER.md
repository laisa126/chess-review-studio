# Source availability

Chess Review Studio and its release automation are distributed with complete corresponding application source in the same public GitHub repository and version tag as each compiled release.

The bundled engine assets are from `stockfish@19.0.2`:

- Exact Stockfish.js source tag: https://github.com/nmrugg/stockfish.js/tree/v19.0.2
- Resolved tag commit: `6ab3d63f7fe06d609b113f1caff2eac039542843`
- npm release record: https://www.npmjs.com/package/stockfish/v/19.0.2
- Official Stockfish source: https://github.com/official-stockfish/Stockfish

The native Android APK additionally contains Stockfish `sf_19` compiled in GitHub Actions from the official tag archive:

- Exact native Stockfish source tag: https://github.com/official-stockfish/Stockfish/tree/sf_19
- Build script: `android/scripts/build-stockfish.sh`
- Release asset: `stockfish-sf_19-corresponding-source.tar.gz`

Each GitHub Release includes GitHub’s automatically generated source archives for the tagged application source, the exact `stockfish.js` v19.0.2 corresponding-source archive, the exact native Stockfish `sf_19` corresponding-source archive, a compiled web ZIP, the native Kotlin Android APK, metadata, checksums, GPL text, this notice, and third-party notices. The exact checked-in web engine files are retained under `public/engine/` in the tagged source; the native Android engine binary is built from the archived `sf_19` source by CI and is not committed.

For GPL compliance questions or difficulty obtaining the corresponding source for a distributed version, open a public issue in the project repository and identify the exact release tag and artifact checksum.
