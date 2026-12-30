import { Chess } from 'chess.js';
import type { GameRecord } from '../types';
import { buildCoachExplanation } from './coach';
import { CLASSIFICATION_META, expectedScoreWhite } from './classification';
import { formatEngineEval } from '../engine/engineClient';
import { computeGameInsights } from './insights';

export type CoachChatAction =
  | { type: 'play-uci'; uci: string; label: string }
  | { type: 'goto-node'; nodeId: string; label: string };

export interface CoachChatMessage {
  role: 'user' | 'coach';
  text: string;
  source: 'local' | 'ai';
  action?: CoachChatAction;
}

function sideName(color: 'w' | 'b'): string {
  return color === 'w' ? 'White' : 'Black';
}

function stripCheckSuffix(san: string): string {
  return san.replace(/[+#]+$/, '').replace(/!+$/, '').replace(/\?+$/, '');
}

const CLASSIFICATION_MEANINGS: Record<string, string> = {
  brilliant: 'a sound sacrifice that the engine confirms — you give material but the position wins anyway, and you were not already trivially winning.',
  great: 'the only move that keeps the full advantage; everything else loses a big chunk of the expected score.',
  tricky: 'not the engine\'s first choice, but a move that poses real practical problems — a sacrifice, check or fork the opponent must solve over the board.',
  best: 'Stockfish\'s top choice — the move its main line starts with.',
  excellent: 'essentially as good as best play; at most a whisper of evaluation is given away.',
  good: 'sound and fully playable, though a little of the advantage was handed back.',
  book: 'a move from established opening theory stored in the offline book index.',
  forced: 'the only legal move in the position.',
  inaccuracy: 'a small but measurable slip — the expected score drops by roughly 5–10 points.',
  mistake: 'a substantial worsening — roughly 10–20 points of expected score gone in one move.',
  miss: 'a concrete chance (a forced mate or a winning tactic) was on the table and the played move let it slip.',
  blunder: 'a decisive error — over 20 points of expected score lost, often a free piece or a forced mate allowed.',
};

export function answerCoachQuestion(
  game: GameRecord,
  nodeId: string,
  question: string,
  history: CoachChatMessage[] = [],
): CoachChatMessage {
  const node = game.nodes[nodeId];
  const parent = node?.parentId ? game.nodes[node.parentId] : null;
  const explanation = buildCoachExplanation(game, nodeId);
  const q = question.trim().toLowerCase();
  const answer = (text: string, action?: CoachChatAction): CoachChatMessage => ({
    role: 'coach',
    text,
    source: 'local',
    ...(action ? { action } : {}),
  });

  const bestAlternative = explanation.alternatives[0] ?? null;
  const playedIsBest = Boolean(bestAlternative && node?.uci && bestAlternative.uci === node.uci);
  const bestAction: CoachChatAction | undefined = bestAlternative && node?.uci && !playedIsBest
    ? { type: 'play-uci', uci: bestAlternative.uci, label: `Play ${bestAlternative.san}` }
    : undefined;

  if (/^(hi|hello|hey|good (morning|afternoon|evening))\b/.test(q)) {
    return answer(`Hi! I'm your Studio coach. We're looking at ${explanation.headline} (${explanation.classification}). Ask me why the move worked or didn't, what was threatened, what the plan is — or how the whole game went.`);
  }
  if (/who are you|your name|are you (an? )?ai|chatgpt|llm/.test(q)) {
    return answer('I\'m the built-in Studio coach. I read the Stockfish analysis, verified board patterns (forks, pins, hanging pieces…) and whole-game trends, then explain them in plain words — everything runs locally, with no account and no uploads. If you add your own AI API key in Settings, I can also answer free-form questions using that key.');
  }
  if (/thank/.test(q)) {
    return answer('Anytime. Pick the next critical moment in the score and we\'ll dissect that one too.');
  }

  // "Why not <move>?" — checked against the legal moves and engine lines.
  const whyNot = q.match(/why not\s+([^\s?]+)/);
  if (whyNot && parent && node) {
    let token = whyNot[1].replace(/\?$/, '');
    if (/castle|castles|king.?side/.test(token)) token = 'O-O';
    if (/queen.?side/.test(token)) token = 'O-O-O';
    const cleanToken = stripCheckSuffix(token);
    const chess = new Chess(parent.fen);
    const legal = chess.moves({ verbose: true });
    const match = legal.find((move) => stripCheckSuffix(move.san).toLowerCase() === cleanToken.toLowerCase() || move.san.toLowerCase() === token.toLowerCase());
    if (match && node.uci && `${match.from}${match.to}${match.promotion ?? ''}` === node.uci) {
      return answer(`That is exactly what was played — ${node.san}. ${explanation.whyAlternative}`);
    }
    if (!match) {
      return answer(
        `${token} isn't a legal move in the position before ${node.san}. The concrete demand is ${bestAlternative ? `${bestAlternative.san} (${bestAlternative.evaluation})` : 'unclear until this position is analyzed'}.`,
        bestAction,
      );
    }
    const inLines = explanation.alternatives.find((alt) => stripCheckSuffix(alt.san).toLowerCase() === cleanToken.toLowerCase());
    if (inLines) {
      const isTop = bestAlternative?.uci === inLines.uci;
      return answer(
        isTop
          ? `You're right to ask — ${inLines.san} was the engine's first choice (${inLines.evaluation}). Its line runs ${inLines.line.join(' ')}. The played ${node.san} gave ground because ${explanation.lesson}`
          : `${inLines.san} is a real engine candidate (${inLines.evaluation}). The line runs ${inLines.line.join(' ')}. It wasn't chosen over the played move because the position's sharpest demand was ${bestAlternative?.san} (${bestAlternative?.evaluation}).`,
        { type: 'play-uci', uci: inLines.uci, label: `Play ${inLines.san}` },
      );
    }
    return answer(
      `${match.san} is legal here, but it falls outside Stockfish's top ${Math.max(1, explanation.alternatives.length)} candidates in this position. The move the position demands is ${bestAlternative?.san ?? 'not analyzed yet'}${bestAlternative ? ` (${bestAlternative.evaluation})` : ''}.`,
      bestAction,
    );
  }

  if (/my mistakes|keep doing|weakness|practice|improve|pattern|always do|weak spot/.test(q) && node) {
    const insights = computeGameInsights(game);
    const mine = insights.patterns.filter((pattern) => pattern.color === node.color);
    if (!mine.length) {
      return answer(`I don't see a repeated error theme for ${sideName(node.color)} above the noise — the mistakes look isolated rather than systematic. ${explanation.lesson}`);
    }
    const list = mine.map((pattern) => `${pattern.label} ×${pattern.count}${pattern.exampleSan ? ` (e.g. ${pattern.exampleSan})` : ''}`).join('; ');
    return answer(
      `Looking at ${sideName(node.color)}'s reviewed mistakes, the recurring themes are: ${list}. Awareness is the fix — before each move, run the same scan: checks, captures, threats. ${explanation.tactics[0] ? `On this move, the verified theme was: ${explanation.tactics[0].description}` : ''}`,
      mine[0]?.exampleNodeId ? { type: 'goto-node', nodeId: mine[0].exampleNodeId, label: `See ${mine[0].exampleSan ?? 'the example'}` } : undefined,
    );
  }

  if (/whole game|entire game|how did .*go|how was the game|summar|overall|story of|game story/.test(q)) {
    const insights = computeGameInsights(game);
    const biggest = insights.turningPoints.reduce<typeof insights.turningPoints[number] | null>(
      (max, point) => (!max || Math.abs(point.swing) > Math.abs(max.swing) ? point : max),
      null,
    );
    const extra = biggest ? ` Biggest single swing: ${biggest.description}` : '';
    return answer(
      `${insights.story}${extra}`,
      biggest ? { type: 'goto-node', nodeId: biggest.nodeId, label: `Jump to ${biggest.san}` } : undefined,
    );
  }

  if (/threat|danger|watch out|planning|afraid/.test(q)) {
    const watch = explanation.checklist.length ? ` Watch-points: ${explanation.checklist.join(' ')}` : '';
    return answer(`${explanation.opponentThreat}${watch}`);
  }

  if (/better move|best move|should have played|instead|alternative|what should.*played/.test(q)) {
    if (playedIsBest) {
      return answer(`${node?.san} was already Stockfish's first choice, so there was nothing better to find. ${explanation.whatHappensNext}`);
    }
    if (bestAlternative) {
      return answer(`${bestAlternative.san} was stronger — Stockfish rates it ${bestAlternative.evaluation} and the line runs ${bestAlternative.line.join(' ')}. ${explanation.whyAlternative}`, bestAction);
    }
    return answer('No engine candidates are stored for the position before this move yet. Run the analysis (Analyze button) and I\'ll compare the alternatives move by move.');
  }

  if (/winning|losing|who is (winning|better|ahead)|ahead|behind|mate in/.test(q) && node) {
    const evaluation = node.analysis?.evalWhite ?? null;
    const mate = evaluation?.mate;
    const mover = node.color;
    if (mate !== null && mate !== undefined) {
      const mateSide = mate > 0 ? 'White' : 'Black';
      const moves = Math.ceil(Math.abs(mate) / 2);
      return answer(mateSide === sideName(mover) || (mateSide === 'White' && mover === 'w') || (mateSide === 'Black' && mover === 'b')
        ? `Stockfish verifies a forced mate in ${moves} move${moves === 1 ? '' : 's'} for ${mateSide} from here. ${explanation.whatHappensNext}`
        : `Stockfish sees a forced mate for ${mateSide} (mate in ${moves}). ${explanation.checklist[0] ?? 'Checks, blocks and desperado captures against the mating net matter now.'}`);
    }
    const moverExpected = mover === 'w' ? expectedScoreWhite(evaluation) : 1 - expectedScoreWhite(evaluation);
    const verdict = moverExpected >= 0.85 ? 'clearly winning' : moverExpected >= 0.65 ? 'clearly better' : moverExpected >= 0.55 ? 'slightly better' : moverExpected <= 0.15 ? 'clearly losing' : moverExpected <= 0.35 ? 'clearly worse' : moverExpected < 0.45 ? 'slightly worse' : 'about level';
    return answer(`After ${node.san}, the evaluation is ${formatEngineEval(evaluation)} (${explanation.evaluationBefore} → ${explanation.evaluationAfter}), so ${sideName(mover)} is ${verdict}. ${explanation.plan}`);
  }

  if (/simplif|trade|exchange pieces|endgame/.test(q) && node) {
    const moverExpected = node.color === 'w'
      ? expectedScoreWhite(node.analysis?.evalWhite ?? null)
      : 1 - expectedScoreWhite(node.analysis?.evalWhite ?? null);
    if (moverExpected >= 0.65) {
      return answer('Yes — when you\'re better, exchanging pieces (but not pawns) usually steers into a winning endgame. Trade when it doesn\'t cost you tactics or allow counterplay, and keep the stronger minor piece when you can.');
    }
    if (moverExpected <= 0.35) {
      return answer('Not yet — trading pieces while worse usually just removes your counterplay. Head for complications that give the opponent problems first; simplify only once the position levels out.');
    }
    return answer('In an equal position, trade when it improves your piece activity or removes a weakness — not by habit. Here, activity and king safety matter more than the exchange itself.');
  }

  if (/tactic|combination|show me|find.*(win|goal)|sacrifice/.test(q)) {
    if (explanation.tactics.length) {
      const list = explanation.tactics.slice(0, 3).map((tactic) => `${tactic.title} — ${tactic.description}`).join(' ');
      return answer(`Verified themes on this move: ${list}`, bestAction);
    }
    return answer(
      bestAlternative
        ? `No verified tactic triggers on the played move, but the engine's route is tactical enough: ${bestAlternative.san} (${bestAlternative.evaluation}) — ${bestAlternative.line.join(' ')}.`
        : 'Nothing tactical is verified on this move yet. Analyze the position and I\'ll check for forks, pins, skewers, trapped pieces and mating nets.',
      bestAction,
    );
  }

  if (/what.*meaning|meaning of|what is (a |an )?(brilliant|great|tricky|best|excellent|good|book|forced|inaccuracy|mistake|miss|blunder)\b|what does .* mean/.test(q)) {
    const key = Object.keys(CLASSIFICATION_MEANINGS).find((name) => q.includes(name));
    if (key) {
      return answer(`“${CLASSIFICATION_META[key as keyof typeof CLASSIFICATION_META].label}” is ${CLASSIFICATION_MEANINGS[key]} (Here, ${node?.san ?? 'this move'} was classified ${explanation.classification.toLowerCase()}.)`);
    }
  }

  const isShortFollowUp = q.length <= 32 && history.some((message) => message.role === 'coach');
  if (/what happens next|what next|next move|reply|continuation|what now|plan|should i do/.test(q) || (isShortFollowUp && /\b(then|next)\b/.test(q))) {
    const themes = explanation.themes.length ? ` Position themes: ${explanation.themes.join(' · ')}.` : '';
    return answer(`${explanation.plan} ${explanation.whatHappensNext}${themes}`);
  }

  if (/why|explain|what happened|went wrong|reason|what was/.test(q) || isShortFollowUp) {
    return answer(`${explanation.headline} (${explanation.classification}): ${explanation.summary} ${explanation.whyItMatters} ${explanation.whyAlternative} ${explanation.lesson}`);
  }

  const route = bestAlternative && !playedIsBest
    ? `The engine's route was ${bestAlternative.san} (${bestAlternative.evaluation}) — ${bestAlternative.line.join(' ')}.`
    : explanation.whatHappensNext;
  return answer(
    `Here's the picture at ${explanation.headline}: ${explanation.summary} ${route} ${explanation.plan} Try asking me what the threat was, why a different move wasn't better, or how the whole game went.`,
    bestAction,
  );
}
