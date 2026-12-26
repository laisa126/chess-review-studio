# Security policy

## Supported versions

Security fixes are applied to the current major release line.

## Reporting

Do not include credentials, private PGNs, access tokens, or personal data in a public report. Use the repository’s private security-advisory feature when available. Otherwise open a minimal issue requesting a private contact channel without disclosing exploit details.

## Security model

- The application is static and has no account or backend service.
- PGNs and analyses remain in browser IndexedDB.
- Imported strings are rendered through React text nodes, not injected HTML.
- Stockfish runs in a dedicated same-origin worker.
- Production dependencies are audited in CI.
- Releases are built by GitHub Actions from the tagged commit and include checksums.

A future remote analysis provider must be opt-in, authenticate server-side, avoid frontend secrets, validate PGN/FEN input, and document data retention.
