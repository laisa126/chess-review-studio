import type { AiCoachSettings, GameRecord } from '../types';
import { buildCoachExplanation } from './coach';
import { computeGameInsights } from './insights';
import type { CoachChatMessage } from './coachChat';

export function isAiConfigured(settings: AiCoachSettings | null | undefined): boolean {
  if (!settings?.enabled || !settings.model.trim() || !settings.baseUrl.trim()) return false;
  // Pollinations' legacy endpoint is keyless (anonymous tier); own-key
  // endpoints obviously need the user's key.
  return settings.provider === 'pollinations' || Boolean(settings.apiKey.trim());
}

/**
 * Build a compact, factual brief from the local analysis for the AI coach.
 * The language model only ever sees facts the app itself computed
 * (Stockfish lines, verified tactics, game patterns) — which keeps its
 * answers grounded instead of invented.
 */
export function buildAiContext(game: GameRecord, nodeId: string): string {
  const node = game.nodes[nodeId];
  const parent = node?.parentId ? game.nodes[node.parentId] : null;
  const explanation = buildCoachExplanation(game, nodeId);
  const insights = computeGameInsights(game);
  const lines: string[] = [
    `Game: ${game.meta.white} vs ${game.meta.black}, ${game.meta.opening}, result ${game.meta.result}.`,
    `Move examined: ${explanation.headline} — classified "${explanation.classification}".`,
  ];
  if (parent) lines.push(`Position before the move (FEN): ${parent.fen}`);
  if (node) lines.push(`Position after the move (FEN): ${node.fen}`);
  lines.push(`Evaluation before: ${explanation.evaluationBefore} -> after: ${explanation.evaluationAfter} (White's perspective).`);
  lines.push(`Coach summary: ${explanation.summary}`);
  lines.push(`Why it matters: ${explanation.whyItMatters}`);
  lines.push(`Opponent's threat: ${explanation.opponentThreat}`);
  if (explanation.alternatives.length) {
    lines.push('Engine alternatives for the position before the move:');
    for (const alternative of explanation.alternatives.slice(0, 3)) {
      lines.push(`- ${alternative.rank}. ${alternative.san} (${alternative.evaluation}): ${alternative.line.join(' ')}`);
    }
  }
  if (explanation.tactics.length) {
    lines.push(`Verified tactics: ${explanation.tactics.map((tactic) => `${tactic.title} — ${tactic.description}`).join(' ')}`);
  }
  if (explanation.themes.length) lines.push(`Position themes: ${explanation.themes.join('; ')}.`);
  if (explanation.checklist.length) lines.push(`Watch-points: ${explanation.checklist.join(' ')}`);
  lines.push(`Plan: ${explanation.plan}`);
  lines.push(`What happens next: ${explanation.whatHappensNext}`);
  lines.push(`Whole-game story: ${insights.story}`);
  if (insights.patterns.length) {
    lines.push(`Recurring error patterns: ${insights.patterns.map((pattern) => `${pattern.color === 'w' ? 'White' : 'Black'} ${pattern.label} ×${pattern.count}`).join('; ')}.`);
  }
  return lines.join('\n');
}

const SYSTEM_PROMPT = [
  'You are the Studio Coach inside a local chess-review app.',
  'Answer the user\'s question using ONLY the facts in the provided analysis context.',
  'Never invent engine evaluations, move lists, or tactics that are not in the context.',
  'If the context does not contain the answer, say so honestly and name the analysis that would be needed.',
  'Be concise (at most ~120 words), warm and concrete. Talk about chess in plain language with SAN move names.',
  'The game context follows.',
].join(' ');

/**
 * Ask a bring-your-own-key, OpenAI-compatible model (OpenAI, OpenRouter,
 * Groq, DeepSeek, a local LM Studio/Ollama server, …) a free-form question.
 * The key comes from the user's own Settings; it is sent only to the
 * endpoint the user configured. Throws on any failure so the caller can
 * fall back to the built-in local coach.
 */
export async function askAiCoach(
  settings: AiCoachSettings,
  game: GameRecord,
  nodeId: string,
  question: string,
  history: CoachChatMessage[] = [],
): Promise<string> {
  if (!isAiConfigured(settings)) {
    throw new Error('AI coach is not configured. Add your API key in Settings.');
  }
  const baseUrl = settings.baseUrl.trim().replace(/\/+$/, '');
  const messages: Array<{ role: string; content: string }> = [
    { role: 'system', content: `${SYSTEM_PROMPT}\n\n${buildAiContext(game, nodeId)}` },
  ];
  for (const message of history.slice(-8)) {
    messages.push({ role: message.role === 'coach' ? 'assistant' : 'user', content: message.text });
  }
  messages.push({ role: 'user', content: question });

  // The free Pollinations lane can be slow to wake; give it longer.
  const timeoutMs = settings.provider === 'pollinations' ? 45_000 : 25_000;
  const signal = typeof AbortSignal !== 'undefined' && typeof AbortSignal.timeout === 'function'
    ? AbortSignal.timeout(timeoutMs)
    : undefined;
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  const apiKey = settings.apiKey.trim();
  if (apiKey) headers.Authorization = `Bearer ${apiKey}`;
  const response = await fetch(`${baseUrl}/chat/completions`, {
    method: 'POST',
    headers,
    body: JSON.stringify({ model: settings.model.trim(), messages, temperature: 0.4, max_tokens: 450 }),
    ...(signal ? { signal } : {}),
  });
  if (!response.ok) {
    throw new Error(`AI endpoint returned ${response.status}.`);
  }
  const payload = (await response.json()) as { choices?: Array<{ message?: { content?: unknown } }> };
  const content = payload.choices?.[0]?.message?.content;
  if (typeof content !== 'string' || !content.trim()) {
    throw new Error('AI endpoint returned no answer.');
  }
  return content.trim();
}
