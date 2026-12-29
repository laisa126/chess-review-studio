# Smart Coach: local intelligence + optional AI dialogue

The review coach works in three layers, from always-available to optional:

1. **Engine-grounded explanation (per move)** — Stockfish classification,
   MultiPV alternatives, verified board geometry (forks, pins, skewers,
   hanging pieces, discovered attacks…), opponent threat and the reply.
2. **Position intelligence (`src/chess/insights.ts`)** — material,
   development, castling/pawn shield, center pawns and hanging pieces are
   computed from the board for every reviewed position. From them the coach
   derives an engine-guided **plan**, a short **watch-point checklist**, and
   theme chips. Whole-game, it mines **turning points** (expected-score
   swings ≥ 20 points, with a biggest-swing fallback for short games), the
   last book ply, the decisive moment, the longest hot streak, and recurring
   per-player error patterns (hanging pieces, missed captures/checks,
   overlooked tactics, missed forced mates). These feed the highlights
   story, the full report, and the coach dialogue.
3. **Dialogue (`src/chess/coachChat.ts`)** — the coach panel has a chat:
   ask why a move failed, what the threat was, why not a specific move
   (checked against legal moves and engine lines), what the plan is, who is
   winning, what to practice, or how the whole game went. Answers are built
   only from layers 1–2, so they never invent evaluations. Suggestion chips
   are generated per move.

## Optional AI answers (bring your own key)

Settings → **AI coach (optional)** lets the user enable an OpenAI-compatible
endpoint (OpenAI, OpenRouter, Groq, DeepSeek, local Ollama/LM Studio, …)
with their own API key and model. When enabled, chat questions are sent —
together with a compact factual brief built from layers 1–2 — to that
endpoint, and the reply is shown labelled "AI". Any failure (offline, bad
key, endpoint error) silently falls back to the built-in local coach.

Privacy rules:

- The key is stored only in the browser's local IndexedDB (the same store
  as games/settings) and is sent only to the endpoint the user configured.
- No key is bundled with the app; never paste someone else's key.
- The built-in coach works fully offline with no key at all.

## Android

The Android coach bubble gains the same position-level guidance as a final
board-derived sentence (development lead, king still central, material
conversion) via `CoachText.positionNoteSentence`. The full chat dialogue
and BYOK AI are web/PWA features for now.
