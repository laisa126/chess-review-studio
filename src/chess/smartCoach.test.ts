import { afterEach, describe, expect, it, vi } from 'vitest';
import type { AiCoachSettings, EngineEval, GameNode, GameRecord, MultiPVLine, PositionAnalysis } from '../types';
import { analyzePositionThemes, computeGameInsights } from './insights';
import { answerCoachQuestion } from './coachChat';
import { askAiCoach, buildAiContext, isAiConfigured } from './aiCoach';

function evaluation(cp: number | null, mate: number | null = null): EngineEval {
  return { cp, mate, depth: 16, nodes: 10_000, pv: [] };
}

function line(multipv: number, cp: number, pv: string[]): MultiPVLine {
  return { multipv, eval: evaluation(cp), pv };
}

function analysis(fen: string, cp: number, lines: MultiPVLine[] = []): PositionAnalysis {
  const best = lines[0] ?? null;
  return {
    fen,
    best,
    lines,
    evalWhite: best ? { ...best.eval, pv: best.pv } : evaluation(cp),
    depth: 16,
    nodes: 10_000,
    terminal: false,
    terminalKind: null,
  };
}

// White queen leaves d1 for a4 and stops defending the f3 knight, which the
// black rook on f8 attacks down the open f-file: a classic "hanging piece".
const PARENT_FEN = '5r1k/8/8/8/8/5N2/8/3QK3 w - - 0 1';
const NODE_FEN = '5r1k/8/8/8/Q7/5N2/8/4K3 b - - 1 1';

function craftedGame(): { game: GameRecord; nodeId: string } {
  const root: GameNode = {
    id: 'root', parentId: null, fen: PARENT_FEN, san: null, uci: null,
    moveNumber: 0, color: 'b', analysis: null, analysisBefore: null,
    classification: 'none', evalLoss: 0, isMainLine: true, children: ['n1'],
    userPlayed: false, branchName: null, createdAt: 1,
  };
  const parentLines = [line(1, 120, ['d1d8', 'f8d8']), line(2, -400, ['d1a4']), line(3, 40, ['d1d4'])];
  const parentAnalysis = analysis(PARENT_FEN, 0, parentLines);
  root.analysis = parentAnalysis;

  const node: GameNode = {
    id: 'n1', parentId: 'root', fen: NODE_FEN, san: 'Qa4', uci: 'd1a4',
    moveNumber: 1, color: 'w',
    analysis: analysis(NODE_FEN, -400),
    analysisBefore: parentAnalysis,
    classification: 'mistake', evalLoss: 370,
    isMainLine: true, children: [], userPlayed: false, branchName: null, createdAt: 2,
  };

  const game: GameRecord = {
    id: 'crafted', rootId: 'root',
    meta: {
      white: 'White', black: 'Black', whiteRating: null, blackRating: null,
      result: '*', date: '', timeControl: '', duration: '', opening: 'Test', event: '', site: '', eco: '',
    },
    nodes: { root, n1: node },
    originalNodeIds: ['root', 'n1'],
    pgn: '1. Qa4',
    originalPlyCount: 1,
    createdAt: 1, updatedAt: 2, reviewed: true, reviewConfig: null,
  };
  return { game, nodeId: 'n1' };
}

describe('analyzePositionThemes', () => {
  it('sees the start position as level and undeveloped', () => {
    const themes = analyzePositionThemes('rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1');
    expect(themes.materialBalance).toBe(0);
    expect(themes.developed).toEqual({ w: 0, b: 0 });
    expect(themes.castled).toEqual({ w: false, b: false });
    expect(themes.hanging.w).toEqual([]);
  });

  it('detects development after 1.e4 e5 2.Nf3 Nc6', () => {
    const themes = analyzePositionThemes('r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3');
    expect(themes.developed.w).toBe(1);
    expect(themes.developed.b).toBe(1);
    expect(themes.centerPawns).toEqual({ w: 1, b: 1 });
  });

  it('flags attacked, undefended pieces as hanging', () => {
    const themes = analyzePositionThemes(NODE_FEN);
    expect(themes.hanging.w).toContain('f3');
    const defended = analyzePositionThemes(PARENT_FEN);
    expect(defended.hanging.w).not.toContain('f3');
    expect(defended.developed.w).toBe(1);
  });

  it('recognises a castled king', () => {
    const themes = analyzePositionThemes('7k/8/8/8/8/8/8/6KR w - - 0 1');
    expect(themes.castled.w).toBe(true);
  });
});

describe('computeGameInsights', () => {
  it('finds the turning point and the hanging-piece pattern', () => {
    const { game } = craftedGame();
    const insights = computeGameInsights(game);
    expect(insights.turningPoints).toHaveLength(1);
    expect(insights.turningPoints[0].san).toBe('Qa4');
    expect(insights.turningPoints[0].swing).toBeLessThan(-0.28);
    expect(insights.patterns[0]).toMatchObject({ color: 'w', key: 'hanging', count: 1 });
    expect(insights.story).toContain('swung the expected score');
  });

  it('stays graceful before any analysis exists', () => {
    const { game } = craftedGame();
    const stripped: GameRecord = {
      ...game,
      nodes: { root: { ...game.nodes.root, analysis: null }, n1: { ...game.nodes.n1, analysis: null, analysisBefore: null } },
    };
    const insights = computeGameInsights(stripped);
    expect(insights.turningPoints).toEqual([]);
    expect(insights.story).toContain('Run a full engine review');
  });
});

describe('coach dialogue', () => {
  const { game, nodeId } = craftedGame();
  const ask = (question: string) => answerCoachQuestion(game, nodeId, question, []);

  it('explains why the move was a mistake', () => {
    const reply = ask('Why was this a mistake?');
    expect(reply.source).toBe('local');
    expect(reply.text).toContain('Qa4');
    expect(reply.text.length).toBeGreaterThan(80);
  });

  it('names the threat and the hanging knight', () => {
    const reply = ask('What was the threat?');
    expect(reply.text.toLowerCase()).toContain('undefended');
    expect(reply.text).toContain('f3');
  });

  it('handles "why not Qd8?" with a playable-action answer', () => {
    const reply = ask('Why not Qd8?');
    expect(reply.text).toContain('Qd8');
    expect(reply.text.toLowerCase()).toContain('first choice');
    expect(reply.action).toMatchObject({ type: 'play-uci', label: 'Play Qd8' });
  });

  it('rejects illegal "why not" suggestions honestly', () => {
    const reply = ask('Why not Nf3?');
    expect(reply.text.toLowerCase()).toContain("isn't a legal move");
  });

  it('gives a plan on request', () => {
    const reply = ask('What is the plan here?');
    expect(reply.text.toLowerCase()).toContain('needs care');
  });

  it('reports who is winning from the evaluation', () => {
    const reply = ask('Who is winning?');
    expect(reply.text.toLowerCase()).toMatch(/worse|losing/);
  });

  it('summarises recurring weaknesses', () => {
    const reply = ask('What do I keep doing wrong?');
    expect(reply.text).toContain('Leaves pieces hanging');
    expect(reply.action).toMatchObject({ type: 'goto-node', label: 'See Qa4' });
  });

  it('recounts the game story', () => {
    const reply = ask('How did the whole game go?');
    expect(reply.text).toContain('swung the expected score');
    expect(reply.action).toMatchObject({ type: 'goto-node', label: 'Jump to Qa4' });
  });

  it('defines classification labels', () => {
    const reply = ask('What is a blunder?');
    expect(reply.text.toLowerCase()).toContain('decisive error');
  });

  it('never dead-ends on an odd question', () => {
    const reply = ask('asdfgh kaleidoscope');
    expect(reply.text).toContain('Qa4');
    expect(reply.action?.label).toBe('Play Qd8');
  });

  it('greets and introduces itself', () => {
    expect(ask('Hello!').text).toContain('Studio coach');
    expect(ask('Who are you?').text).toContain('built-in Studio coach');
  });
});

describe('AI coach (bring-your-own-key)', () => {
  const { game, nodeId } = craftedGame();
  const config: AiCoachSettings = {
    enabled: true,
    baseUrl: 'https://api.openai.com/v1',
    apiKey: 'test-key',
    model: 'gpt-4o-mini',
  };

  afterEach(() => vi.unstubAllGlobals());

  it('builds a factual context brief', () => {
    const context = buildAiContext(game, nodeId);
    expect(context).toContain('Qa4');
    expect(context).toContain('Mistake');
    expect(context).toContain(PARENT_FEN);
    expect(context).toContain('Qd8');
  });

  it('asks an OpenAI-compatible endpoint and returns its answer', async () => {
    const fetchMock = vi.fn(async () => ({
      ok: true,
      json: async () => ({ choices: [{ message: { content: '  Because the knight hangs.  ' } }] }),
    }));
    vi.stubGlobal('fetch', fetchMock);
    const reply = await askAiCoach(config, game, nodeId, 'Why?', []);
    expect(reply).toBe('Because the knight hangs.');
    const [url, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe('https://api.openai.com/v1/chat/completions');
    expect((init.headers as Record<string, string>).Authorization).toBe('Bearer test-key');
  });

  it('throws on HTTP errors so the caller can fall back locally', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 401, json: async () => ({}) })));
    await expect(askAiCoach(config, game, nodeId, 'Why?', [])).rejects.toThrow('401');
  });

  it('refuses to call without configuration', async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    await expect(askAiCoach({ ...config, enabled: false }, game, nodeId, 'Why?', [])).rejects.toThrow('not configured');
    expect(fetchMock).not.toHaveBeenCalled();
    expect(isAiConfigured(null)).toBe(false);
    expect(isAiConfigured({ ...config, apiKey: '   ' })).toBe(false);
  });

  it('uses Pollinations keylessly when selected', async () => {
    const polli: AiCoachSettings = {
      provider: 'pollinations', enabled: true,
      baseUrl: 'https://text.pollinations.ai/openai', apiKey: '', model: 'openai-fast',
    };
    expect(isAiConfigured(polli)).toBe(true);
    expect(isAiConfigured({ ...polli, provider: 'openai-compatible' })).toBe(false);
    const fetchMock = vi.fn(async () => ({
      ok: true,
      json: async () => ({ choices: [{ message: { content: 'free answer' } }] }),
    }));
    vi.stubGlobal('fetch', fetchMock);
    await expect(askAiCoach(polli, game, nodeId, 'Why?', [])).resolves.toBe('free answer');
    const [url, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe('https://text.pollinations.ai/openai/chat/completions');
    expect((init.headers as Record<string, string>).Authorization).toBeUndefined();
  });
});
