# Materials parity plan

Goal: move Chess Review Studio closer to the Chess.com Game Review materials
and behaviour **without copying Chess.com proprietary code, sounds, artwork,
fonts, coach voices, or unpublished classification formulas**.

## Current state and next safe steps

### Board colours and texture
- Chess.com reference: “Green” theme, light `#EBECD0`, dark `#739552`.
- This app: flat Compose squares using those exact measured colours.
- Next: compare against the reference screenshots; if the flat squares look
  too clean, add a subtle procedural grain generated in-app rather than using
  a copied board texture.

### Pieces
- Chess.com reference: hosted Neo (`ejgfv`) and many other piece collections.
- This app: 12 bundled 150×150 PNGs documented as the ejgfv/Neo-style set via
  a public mirror.
- Next: keep the Android board and figurine SAN on the same PNG set; verify
  dimensions visually on device. Do not claim a redistribution licence for
  Chess.com-owned artwork.

### Sounds
- Chess.com reference: selectable proprietary sound themes with separate
  move/capture/castle/check/promote events.
- This app: CC0 real-piece impacts, layered by event and loudness-matched.
- Next: refine by listening feedback only—shorter/brighter move snap,
  clearer capture double-click, clearer castling two-step, and a more
  distinct check/promote accent—using the CC0 source or other freely licensed
  recordings. Do not bundle Chess.com audio files.

### Typography and brand colours
- Chess.com reference: branded typography and the green/dark design system.
- This app: Android system font with a heavier, tighter type scale; measured
  colour tokens including `#81B64C` and the classification palette.
- Next: improve spacing/weights from screenshot comparisons. Do not bundle
  Chess.com’s proprietary font.

### Coach and classification
- Chess.com reference: proprietary server-side Stockfish analysis, move
  classification, accuracy, coach characters/voices, Advanced Stats, and
  opening/explorer data.
- This app: local native Stockfish `sf_18`, our own classifier thresholds,
  opening book, tactical detectors, and coach text templates.
- Next: continue reference-frame parity for labels/layout and improve coach
  explanations from engine/PV/material facts. Do not copy Chess.com code,
  unpublished formulas, coach scripts, voice audio, or character artwork.

### Account and game data
- Chess.com reference: full Chess.com accounts and cloud game library.
- This app: public Chess.com API by username only (no password), plus a local
  device library capped at 30 reviewed games.
- Next: keep username linking and local persistence; do not add credential
  collection or imply an official Chess.com login/session.

## Boundary

Closer parity means matching colours, layout, labels, timing, event
character, and user-visible behaviour. It does not mean redistributing
Chess.com proprietary assets or presenting this independent app as Chess.com.
