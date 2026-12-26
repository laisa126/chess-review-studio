# Classification and accuracy methodology

Chess Review Studio uses a transparent independent model. It does not reproduce or claim Chess.com’s proprietary formulas.

## Inputs for one move

For a move from parent node `P` to child node `C`:

- Stockfish analysis of `P` under best play
- MultiPV candidates at `P`
- Stockfish analysis of `C` under the opponent’s best reply
- the played UCI move
- legal-move count at `P`
- expected score before and after
- mate state
- material-offer geometry
- known offline opening prefix
- optional PGN rating of the mover

All scores are normalized to White’s perspective before classification.

## Expected score

Stockfish WDL is preferred:

```text
E_white = P(white win) + 0.5 × P(draw)
```

Fallback for centipawn score `cp`:

```text
E_white = 1 / (1 + 10 ^ (−cp / 400))
```

Mate for White maps to 1; mate for Black maps to 0. The mover’s expected score is `E_white` for White and `1 − E_white` for Black.

```text
loss = max(0, E_before_best − E_after_played)
```

## Baseline bands

| Boundary | Expected-score loss |
|---|---:|
| Best tolerance | 0.006 |
| Excellent | 0.022 |
| Good | 0.055 |
| Inaccuracy | 0.105 |
| Mistake | 0.205 |
| Blunder | greater than 0.205 |

Rating multipliers widen or tighten all boundaries:

| PGN rating | Multiplier |
|---|---:|
| below 900 | 1.22 |
| 900–1299 | 1.12 |
| 1300–1899 or missing | 1.00 |
| 1900–2299 | 0.94 |
| 2300+ | 0.90 |

These bands are educational and configurable in source; they are not official rating rules.

## Special classifications

### Book

The complete SAN prefix must match a line in the bundled common-opening index, be on the imported main line, occur by ply 16, and lose no more than 0.03 expected score. This check runs before Brilliant, so ordinary theory cannot receive a Brilliant label.

### Forced

There must be exactly one legal move.

### Best

The UCI move must equal the first move of MultiPV line 1 and remain inside the small search-stability tolerance.

### Great

The move must be first in MultiPV, occur after the earliest opening plies, remain sound, and exceed the second candidate by at least 0.08 expected score for the mover.

### Brilliant

Every condition is required:

1. first MultiPV move
2. after the opening
3. no meaningful expected-score concession
4. mover retains at least drawing expected score
5. a conservative legal detector verifies that meaningful material is left capturable or an unfavorable material exchange is offered

The detector can inspect whether the engine PV accepts the offer. A top move without a meaningful sacrifice is not Brilliant.

### Miss

A Miss requires either:

- a forced mate for the mover existed before the move and no longer exists after it, or
- a favorable position contained a verified forcing best move (capture, check, mate, or promotion) and the move loses a meaningful expected-score amount.

This prevents quiet inaccuracies from being mislabeled as tactical misses.

## Accuracy

```text
A_move = 100 × exp(−8.5 × loss)
```

Book and forced moves receive 100. Player and phase accuracy are arithmetic means of available move accuracies. Missing engine results are excluded rather than replaced with invented values.

## Performance estimate

The Studio estimate uses an available player/opponent rating as an anchor, adds `(accuracy − 75) × 10`, and applies a small result adjustment. It is clamped to a broad display range. It is not an official performance rating.

## Search stability

Any finite-depth engine result can change at greater depth. The interface always displays actual depth and lets the user choose deeper presets. Cached results are keyed by full FEN and exact engine configuration, preventing a Quick result from masquerading as a Deep result.
