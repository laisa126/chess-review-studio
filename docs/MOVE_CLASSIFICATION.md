# Move classification model

How this app labels moves (Brilliant … Blunder), modelled on the
definitions Chess.com publishes for **Classification V2** in its Help
Center article “How are moves classified?”
(https://support.chess.com/en/articles/8572705-how-are-moves-classified-what-is-a-blunder-or-brilliant-etc)
and the accuracy article
(https://support.chess.com/en/articles/8708970-how-is-accuracy-in-analysis-determined).

This is an independent implementation of those *published* definitions.
Chess.com’s exact expected-points formula is proprietary and is **not**
copied: our expected-score curve is our own logistic approximation
`1 / (1 + 10^(−cp/400))` (clamped at ±1800 cp, mates map to 0/1), and
all special-move rules below are our heuristics. The same model runs
on Android (`ChessViewModel.computeMoveLabels`) and web
(`src/chess/classification.ts`) so both surfaces agree.

## Base bands (expected-points loss)

Loss = mover’s expected points before the move − after it (from the
engine searches of both positions), in [0, 1]. Cutoffs are Chess.com’s
published V2 limits, widened by a rating factor (×1.22 under 900,
×1.12 under 1300, ×1.0 under 1900, ×0.94 under 2300, ×0.9 above) so
lower-rated players get the generosity Chess.com describes:

| Label | EP loss |
| --- | --- |
| Best | 0 (identical expected score) — and always the engine’s top move |
| Excellent | ≤ 0.02 |
| Good | ≤ 0.05 |
| Inaccuracy | ≤ 0.10 |
| Mistake | ≤ 0.20 |
| Blunder | > 0.20 |

Two structural overrides sit in front of the bands: a known book move
with tiny loss is **Book**, and a position’s only legal move is
**Best** (web: `forced`). The engine’s own top move is never labelled
below Best — the after-position is a separate search, and search-depth
disagreement must not brand the best move an inaccuracy.

## Special labels (precedence order)

1. **Brilliant** — published definition: best/near-best move that is a
   *good piece sacrifice*, not leaving a bad position, and not in an
   already completely winning position. Ours: engine top move, loss
   ≤ Excellent band, verified sacrifice (opponent can capture it
   unfavourably — on Android via `isSacrificeMove`, mirrored on web),
   expected points after ≥ 0.45 and before ≤ 0.90. A plain mating
   move is Best/Great, not Brilliant, unless it also sacrifices.
   Lower-rated players may get a slightly more generous sacrifice
   reading through the widened bands.
2. **Great** — published: critical move that changed the outcome
   (losing→equal, equal→winning) or the only good move. Ours (needs
   MultiPV runner-up from the same search): top move, loss ≤
   Excellent, and either the runner-up loses ≥ 0.08 expected points
   (only-good-move proof) or the runner-up drops an outcome band
   (losing <0.40 / equal 0.40–0.60 / winning >0.60, our symmetric
   thresholds) with a gap ≥ 0.05.
3. **Miss** — published: failing to capitalise on the opponent’s
   mistake and gain a winning position instead ends equal or worse.
   Ours, any of: a forced mate for the mover was available and is gone
   (but if the move instead allows mate *for the opponent* it is a
   Blunder, not a Miss); a tactical best move was available from a
   ≥0.62 position and the loss is ≥ Good band; or a winning position
   (≥0.65 expected) was let slip back to equality (0.40–0.60) — a
   collapse into losing stays Blunder by the bands.
4. **Tricky** — published: a Good move or Inaccuracy that puts the
   opponent in a hard spot via a sacrifice or tactical threat (fork,
   mate threat) that most players at that rating would not play, where
   the engine’s best move is *not* the same kind of threat; retreats
   and simple recaptures don’t count. Ours: loss in the Good/Inaccuracy
   bands, played move is threatening (sound sacrifice, check, or fork
   by the moved piece) and the best move is not, excluding recaptures
   on the opponent’s just-played capture square and non-capture
   retreats. Symbol `!?`, purple — between Great and Best everywhere
   (board badge, coach bubble, move list, summary counts).
5. Otherwise the base band above applies.

## Coach copy

Each label has dedicated coach text (`CoachText.kt` Android,
`src/chess/coach.ts` web): Tricky explains the fork/offered-piece
problem it creates and names the engine’s preferred alternative;
Great cites the runner-up gap; Brilliant describes the sacrifice the
opponent may accept; Best stays silent where the move kind (equal
trade, recapture, check escape, fork) explains itself.

## Tests

- Android: `ClassificationBandsTest` (band boundaries × rating factor,
  outcome bands) and `ClassificationIconsTest` (glyph set + badge
  colours).
- Web: `src/chess/classification.test.ts` (same bands, plus an
  integration case: a checking move in the Inaccuracy band whose best
  alternative is quiet classifies Tricky; top move → Best; large
  expected loss → Blunder; missed mate → Miss; book prefix → Book).

## Classification icons

Every label has a badge matching Chess.com's published classification
icon set (its brand-resources page lists Brilliant, Great, Best,
Excellent, Good, Book, Forced, Inaccuracy, Mistake, Blunder, Miss and
Tricky icons). The glyphs and colours are:

| Label | Glyph | Colour |
| --- | --- | --- |
| Brilliant | `!!` | `#26C2A3` |
| Great | `!` | `#749BBF` |
| Tricky | `!?` | `#7A66F4` |
| Best | star | `#81B64C` |
| Excellent | thumbs-up | `#81B64C` |
| Good | check | `#95B776` |
| Book | open book | `#D5A47D` |
| Forced | right arrow | `#81B64C` |
| Inaccuracy | `?!` | `#F7C631` |
| Mistake | `?` | `#FFA459` |
| Miss | X | `#FF7769` |
| Blunder | `??` | `#FA412D` |

The badges are glossy discs (top-left crescent, diagonal sheen, shaded
bottom rim) with a white glyph and soft drop shadow, drawn natively in
both apps — Compose Canvas paths/text on Android
(`ClassificationIcon` in `ChessReviewApp.kt`) and inline SVG on web
(`src/components/ClassificationIcon.tsx`) — so they stay sharp at every
size (board badge, coach headline, summary rows, key-moment chips,
move strip). They are our own vector drawings of this published
glyph/colour set, not copied image files. The same badge appears in
every surface that shows a classification.

> Note: Android labels a forced-only-move position "Best" (it is not
> counted separately), while web keeps the `forced` classification;
> both render the arrow badge for it.

## Known limits

- Labels depend on the depth/preset searched (Quick/Balanced/Deep);
  a different preset can legitimately change a label, as on Chess.com.
- “Only good move” proof needs the MultiPV runner-up; searches without
  it fall back to Best for top moves.
- Tricky’s fork test is one-ply by the moved piece; deeper tactical
  problems read as Good/Inaccuracy.
