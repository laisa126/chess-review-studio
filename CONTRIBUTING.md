# Contributing

## Ground rules

- Preserve the imported PGN and `originalNodeIds`; experiments must append branches.
- Do not replace Stockfish output with simulated evaluations.
- Do not add Chess.com proprietary code, branding, formulas, or assets.
- Do not claim tactical motifs without deterministic geometry or engine verification.
- Keep the opaque board readable; reserve translucent glass for controls and panels.
- Add tests for chess-model or classification changes.

## Setup

```bash
npm ci
npm run dev
```

Before opening a pull request:

```bash
npm run validate
```

CI performs the production build and artifact verification. Release assets must only come from the release workflow.

## Commit and release style

Use focused commits and semantic version tags (`v1.0.0`). Update `CHANGELOG.md` for user-visible changes. Never commit access tokens, private PGNs, generated release ZIPs, or local IndexedDB data.
