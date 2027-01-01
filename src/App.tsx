import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { PieceSymbol } from 'chess.js';
import type {
  AnalysisProgress,
  AppSettings,
  BoardSettings,
  GameNode,
  GameRecord,
  QuotaState,
} from './types';
import { DEFAULT_AI_COACH, DEFAULT_SETTINGS } from './config';
import {
  addVariationMove,
  deleteBranch,
  exportAnnotatedPgn,
  exportOriginalPgn,
  pathToNode,
  renameBranch,
  resetBranch,
} from './chess/gameModel';
import { detectTactics } from './chess/tactics';
import { generateGameReport } from './chess/report';
import { SAMPLE_PGN } from './chess/sampleGames';
import { gameRecordFromPgn } from './chess/gameModel';
import { analyzeVariationNode, reviewGame } from './engine/analysisService';
import { EngineCancelledError, StockfishClient, StockfishPool, planWorkerCount } from './engine/engineClient';
import {
  clearAnalysisCache,
  consumeReviewQuota,
  deleteGame,
  importLibraryGames,
  listGames,
  loadQuota,
  parseLibraryExport,
  loadSettings,
  saveGame,
  saveQuota,
  saveSettings,
} from './storage/database';
import { AppNavigation, type AppTab } from './components/Navigation';
import type { BoardArrow } from './components/ChessBoard';
import { HomeScreen, ImportScreen } from './screens/HomeImport';
import { LibraryScreen, ReportScreen, SettingsScreen } from './screens/LibrarySettingsReport';
import {
  ReviewHighlights,
  ReviewLoadingScreen,
  ReviewWorkspace,
  type ReviewPane,
} from './screens/ReviewScreen';
import { RetryScreen } from './screens/RetryScreen';
import { Icon } from './components/Icon';

const IDLE_PROGRESS: AnalysisProgress = {
  status: 'idle', fraction: 0, message: 'Engine idle', depth: 0, nodes: 0, evalText: '—',
};

type Screen = 'home' | 'import' | 'review' | 'loading' | 'highlights' | 'retry' | 'report' | 'games' | 'settings';

function mergeAnalyzedGame(current: GameRecord, analyzed: GameRecord): GameRecord {
  if (current.id !== analyzed.id) return current;
  const nodes = { ...current.nodes };
  Object.values(analyzed.nodes).forEach((incoming) => {
    const existing = nodes[incoming.id];
    if (!existing) return;
    nodes[incoming.id] = {
      ...existing,
      analysis: incoming.analysis ?? existing.analysis,
      analysisBefore: incoming.analysisBefore ?? existing.analysisBefore,
      classification: incoming.classification !== 'none' ? incoming.classification : existing.classification,
      evalLoss: incoming.analysis ? incoming.evalLoss : existing.evalLoss,
    };
  });
  return {
    ...current,
    nodes,
    reviewed: current.reviewed || analyzed.reviewed,
    reviewConfig: analyzed.reviewConfig ?? current.reviewConfig,
    updatedAt: Date.now(),
  };
}

function branchLine(game: GameRecord, selectedId: string, activeTipId: string | null): GameNode[] {
  if (activeTipId && game.nodes[activeTipId]) {
    const activePath = pathToNode(game, activeTipId);
    if (activePath.some((node) => node.id === selectedId)) return activePath;
  }
  const selected = game.nodes[selectedId];
  if (!selected || selected.isMainLine) return game.originalNodeIds.map((id) => game.nodes[id]).filter(Boolean);
  const path = pathToNode(game, selectedId);
  const seen = new Set(path.map((node) => node.id));
  let current = selected;
  while (current.children.length) {
    const next = current.children.map((id) => game.nodes[id]).find((node) => node && !seen.has(node.id));
    if (!next) break;
    path.push(next);
    seen.add(next.id);
    current = next;
  }
  return path;
}

function safeFileName(game: GameRecord, suffix = ''): string {
  const base = `${game.meta.white}-vs-${game.meta.black}${suffix}`
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '')
    .slice(0, 80);
  return `${base || 'chess-game'}.pgn`;
}

function downloadText(content: string, fileName: string): void {
  const blob = new Blob([content], { type: 'application/x-chess-pgn;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = fileName;
  anchor.click();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export default function App() {
  const [screen, setScreen] = useState<Screen>('home');
  const [pane, setPane] = useState<ReviewPane>('coach');
  const [settings, setSettings] = useState<AppSettings>(DEFAULT_SETTINGS);
  const [quota, setQuota] = useState<QuotaState>({ date: '', reviewsUsed: 0, dailyLimit: DEFAULT_SETTINGS.dailyReviewLimit });
  const [games, setGames] = useState<GameRecord[]>([]);
  const [currentGame, setCurrentGame] = useState<GameRecord | null>(null);
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(null);
  const [activeTipId, setActiveTipId] = useState<string | null>(null);
  const [progress, setProgress] = useState<AnalysisProgress & { position?: number; total?: number }>(IDLE_PROGRESS);
  const [arrows, setArrows] = useState<BoardArrow[]>([]);
  const [playing, setPlaying] = useState(false);
  const [retryTargetId, setRetryTargetId] = useState<string | null>(null);
  const [retryAttemptId, setRetryAttemptId] = useState<string | null>(null);
  const [toast, setToast] = useState<{ message: string; kind: 'info' | 'error' | 'success' } | null>(null);
  const [quotaBlocked, setQuotaBlocked] = useState(false);
  const [hydrated, setHydrated] = useState(false);
  const enginePoolRef = useRef<StockfishPool | null>(null);
  const abortRef = useRef<AbortController | null>(null);
  const saveTimer = useRef<number | null>(null);

  const engine = useCallback(() => {
    if (!enginePoolRef.current) enginePoolRef.current = new StockfishPool(() => new StockfishClient(), 1);
    return enginePoolRef.current;
  }, []);

  // Keep the worker pool sized to the Settings choice (threads: 0 = Auto).
  useEffect(() => {
    const coarse = window.matchMedia?.('(pointer: coarse)').matches ?? false;
    engine().setSize(planWorkerCount(
      settings.engine.threads,
      navigator.hardwareConcurrency || 2,
      coarse,
    ));
  }, [engine, settings.engine.threads]);

  useEffect(() => {
    let alive = true;
    void Promise.all([loadSettings(), listGames()])
      .then(async ([savedSettings, savedGames]) => {
        if (!alive) return;
        const nextSettings = savedSettings ? { ...DEFAULT_SETTINGS, ...savedSettings, board: { ...DEFAULT_SETTINGS.board, ...savedSettings.board }, engine: { ...DEFAULT_SETTINGS.engine, ...savedSettings.engine }, aiCoach: { ...DEFAULT_AI_COACH, ...(savedSettings.aiCoach ?? {}) } } : DEFAULT_SETTINGS;
        setSettings(nextSettings);
        setGames(savedGames);
        setQuota(await loadQuota(nextSettings.dailyReviewLimit));
        setHydrated(true);
      })
      .catch((error) => {
        console.warn('Local storage initialization failed:', error);
        if (alive) { setHydrated(true); setToast({ message: 'Local storage is unavailable; this session will not persist.', kind: 'error' }); }
      });
    return () => { alive = false; };
  }, []);

  useEffect(() => {
    document.documentElement.dataset.theme = settings.theme;
    document.documentElement.style.colorScheme = settings.theme;
    if (!hydrated) return;
    void saveSettings(settings).catch((error) => console.warn('Could not save settings:', error));
    setQuota((current) => {
      const next = { ...current, dailyLimit: settings.dailyReviewLimit };
      void saveQuota(next).catch(() => undefined);
      return next;
    });
  }, [settings, hydrated]);

  // Persist every game-tree edit with a short debounce. Original PGN and branch
  // nodes live in one transactionally replaced record, but are separate fields.
  useEffect(() => {
    if (!hydrated || !currentGame) return;
    if (saveTimer.current !== null) window.clearTimeout(saveTimer.current);
    saveTimer.current = window.setTimeout(() => {
      void saveGame(currentGame).then(() => {
        setGames((items) => [currentGame, ...items.filter((item) => item.id !== currentGame.id)]);
      }).catch((error) => console.warn('Could not save game:', error));
    }, 350);
    return () => { if (saveTimer.current !== null) window.clearTimeout(saveTimer.current); };
  }, [currentGame, hydrated]);

  useEffect(() => () => {
    abortRef.current?.abort();
    enginePoolRef.current?.destroy();
  }, []);

  useEffect(() => {
    if (!toast) return;
    const timer = window.setTimeout(() => setToast(null), 4200);
    return () => window.clearTimeout(timer);
  }, [toast]);

  // The quota banner only ever belongs to the game that was blocked;
  // opening another game clears it.
  useEffect(() => {
    setQuotaBlocked(false);
  }, [currentGame?.id]);

  const selectedNode = currentGame && selectedNodeId ? currentGame.nodes[selectedNodeId] : null;
  const navigationLine = useMemo(
    () => currentGame && selectedNodeId ? branchLine(currentGame, selectedNodeId, activeTipId) : [],
    [currentGame, selectedNodeId, activeTipId],
  );
  const selectedIndex = navigationLine.findIndex((node) => node.id === selectedNodeId);

  const selectNode = useCallback((id: string) => {
    if (!currentGame?.nodes[id]) return;
    if (pane === 'variations' && id === currentGame.rootId && selectedNode && !selectedNode.isMainLine) {
      setActiveTipId(null);
    } else if (!currentGame.nodes[id].isMainLine) {
      setActiveTipId(id);
    }
    setSelectedNodeId(id);
    setArrows([]);
  }, [currentGame, pane, selectedNode]);

  const navigateTo = useCallback((index: number) => {
    const clamped = Math.max(0, Math.min(navigationLine.length - 1, index));
    const node = navigationLine[clamped];
    if (node) { setSelectedNodeId(node.id); setArrows([]); }
  }, [navigationLine]);
  const first = useCallback(() => navigateTo(0), [navigateTo]);
  const previous = useCallback(() => navigateTo(selectedIndex - 1), [navigateTo, selectedIndex]);
  const next = useCallback(() => {
    if (selectedIndex >= navigationLine.length - 1) setPlaying(false);
    else navigateTo(selectedIndex + 1);
  }, [navigateTo, navigationLine.length, selectedIndex]);
  const last = useCallback(() => navigateTo(navigationLine.length - 1), [navigateTo, navigationLine.length]);

  useEffect(() => {
    if (!playing || screen !== 'review') return;
    const timer = window.setInterval(next, Math.max(450, settings.board.animationMs + 450));
    return () => window.clearInterval(timer);
  }, [next, playing, screen, settings.board.animationMs]);

  useEffect(() => {
    const handle = (event: KeyboardEvent) => {
      if (screen !== 'review' || ['INPUT', 'TEXTAREA', 'SELECT'].includes((event.target as HTMLElement)?.tagName)) return;
      if (event.key === 'ArrowLeft') { event.preventDefault(); previous(); }
      else if (event.key === 'ArrowRight') { event.preventDefault(); next(); }
      else if (event.key === 'Home') { event.preventDefault(); first(); }
      else if (event.key === 'End') { event.preventDefault(); last(); }
      else if (event.key === ' ') { event.preventDefault(); setPlaying((value) => !value); }
    };
    window.addEventListener('keydown', handle);
    return () => window.removeEventListener('keydown', handle);
  }, [first, last, next, previous, screen]);

  const stopAnalysis = useCallback(() => {
    abortRef.current?.abort();
    void enginePoolRef.current?.stop();
    setProgress(IDLE_PROGRESS);
    setScreen((current) => current === 'loading' ? 'review' : current);
    setToast({ message: 'Analysis stopped. Completed positions remain saved.', kind: 'info' });
  }, []);

  const exportLibrary = useCallback(async () => {
    try {
      const items = await listGames();
      downloadText(
        JSON.stringify({ app: 'chess-review-studio', version: 1, exportedAt: new Date().toISOString(), games: items }, null, 2),
        `chess-review-studio-library-${new Date().toISOString().slice(0, 10)}.json`,
      );
      setToast({ message: `Exported ${items.length} game${items.length === 1 ? '' : 's'} to a backup file.`, kind: 'success' });
    } catch (error) {
      console.error(error);
      setToast({ message: 'Library export failed.', kind: 'error' });
    }
  }, []);

  const importLibrary = useCallback(async (file: File) => {
    try {
      const incoming = parseLibraryExport(await file.text());
      const imported = await importLibraryGames(incoming);
      setGames(await listGames());
      setToast({
        message: imported ? `Imported ${imported} game${imported === 1 ? '' : 's'} from backup.` : 'Backup checked: nothing newer to import.',
        kind: imported ? 'success' : 'info',
      });
    } catch {
      // Invalid backup files are an expected user error, not a console error.
      setToast({ message: 'That file is not a valid Chess Review Studio library backup.', kind: 'error' });
    }
  }, []);

  const startFullReview = useCallback(async (gameOverride?: GameRecord) => {
    const game = gameOverride ?? currentGame;
    if (!game) return;
    if (game.reviewed) { setScreen('highlights'); return; }
    const currentQuota = await loadQuota(settings.dailyReviewLimit).catch(() => quota);
    if (currentQuota.dailyLimit >= 0 && currentQuota.reviewsUsed >= currentQuota.dailyLimit) {
      setQuota(currentQuota);
      setScreen('review');
      setQuotaBlocked(true);
      return;
    }

    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;
    setCurrentGame(game);
    setSelectedNodeId(game.rootId);
    setScreen('loading');
    setProgress({ status: 'loading-engine', fraction: 0, message: 'Loading Stockfish WASM…', depth: 0, nodes: 0, evalText: '—', position: 1, total: game.originalNodeIds.length });

    try {
      const reviewed = await reviewGame(
        engine(),
        game,
        settings.engine,
        {
          onProgress: (nextProgress) => setProgress(nextProgress),
          onGameUpdate: (partial) => setCurrentGame(partial),
        },
        controller.signal,
      );
      setCurrentGame(reviewed);
      setSelectedNodeId(reviewed.rootId);
      setQuota(await consumeReviewQuota(settings.dailyReviewLimit));
      setQuotaBlocked(false);
      await saveGame(reviewed);
      setGames((items) => [reviewed, ...items.filter((item) => item.id !== reviewed.id)]);
      setProgress({ ...IDLE_PROGRESS, status: 'done', fraction: 1, message: 'Review complete' });
      setScreen('highlights');
      setToast({ message: 'Game review complete and saved locally.', kind: 'success' });
    } catch (error) {
      if (error instanceof EngineCancelledError || controller.signal.aborted) return;
      console.error(error);
      setProgress({ ...IDLE_PROGRESS, status: 'error', message: error instanceof Error ? error.message : String(error) });
      setScreen('review');
      setToast({ message: error instanceof Error ? error.message : 'Engine analysis failed.', kind: 'error' });
    }
  }, [currentGame, engine, quota, settings.dailyReviewLimit, settings.engine]);

  const openGame = useCallback((game: GameRecord) => {
    abortRef.current?.abort();
    setCurrentGame(game);
    setSelectedNodeId(game.rootId);
    setActiveTipId(null);
    setArrows([]);
    setPane('coach');
    setScreen(game.reviewed ? 'highlights' : 'review');
  }, []);

  const chooseImportedGame = useCallback((game: GameRecord) => {
    setCurrentGame(game);
    setSelectedNodeId(game.rootId);
    setActiveTipId(null);
    setPane('coach');
    void saveGame(game);
    setGames((items) => [game, ...items.filter((item) => item.id !== game.id)]);
    void startFullReview(game);
  }, [startFullReview]);

  const loadSample = useCallback(() => {
    try { chooseImportedGame(gameRecordFromPgn(SAMPLE_PGN)); }
    catch (error) { setToast({ message: String(error), kind: 'error' }); }
  }, [chooseImportedGame]);

  const applyAnalyzedResult = useCallback((result: GameRecord, focusId: string) => {
    setCurrentGame((current) => current ? mergeAnalyzedGame(current, result) : result);
    setSelectedNodeId(focusId);
  }, []);

  const analyzeNode = useCallback(async (game: GameRecord, nodeId: string, showResponseArrow = false) => {
    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;
    setProgress({ status: 'loading-engine', fraction: 0, message: 'Loading Stockfish…', depth: 0, nodes: 0, evalText: '—' });
    try {
      const result = await analyzeVariationNode(
        engine(), game, nodeId, settings.engine,
        (nextProgress) => setProgress(nextProgress), controller.signal,
      );
      applyAnalyzedResult(result, nodeId);
      const analyzedNode = result.nodes[nodeId];
      if (showResponseArrow && analyzedNode?.analysis?.best?.pv[0]) {
        const uci = analyzedNode.analysis.best.pv[0];
        setArrows([{ from: uci.slice(0, 2), to: uci.slice(2, 4), color: 'red' }]);
      }
      setProgress(IDLE_PROGRESS);
      return result;
    } catch (error) {
      if (error instanceof EngineCancelledError || controller.signal.aborted) return null;
      setProgress({ ...IDLE_PROGRESS, status: 'error', message: error instanceof Error ? error.message : String(error) });
      setToast({ message: error instanceof Error ? error.message : 'Position analysis failed.', kind: 'error' });
      return null;
    }
  }, [applyAnalyzedResult, engine, settings.engine]);

  const playFromNode = useCallback((baseGame: GameRecord, parentId: string, from: string, to: string, promotion: PieceSymbol, branchName?: string) => {
    try {
      const result = addVariationMove(baseGame, parentId, from, to, promotion, branchName);
      setCurrentGame(result.game);
      setSelectedNodeId(result.node.id);
      if (!result.node.isMainLine) setActiveTipId(result.node.id);
      setArrows([]);
      if (!result.node.analysis) void analyzeNode(result.game, result.node.id, true);
      return result.node.id;
    } catch (error) {
      setToast({ message: error instanceof Error ? error.message : String(error), kind: 'error' });
      return null;
    }
  }, [analyzeNode]);

  const handleBoardMove = useCallback((from: string, to: string, promotion: PieceSymbol) => {
    if (!currentGame || !selectedNodeId) return;
    playFromNode(currentGame, selectedNodeId, from, to, promotion);
  }, [currentGame, playFromNode, selectedNodeId]);

  const playAlternative = useCallback((uci: string) => {
    if (!currentGame || !selectedNode || !/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(uci)) return;
    const parentId = selectedNode.parentId ?? selectedNode.id;
    playFromNode(currentGame, parentId, uci.slice(0, 2), uci.slice(2, 4), (uci[4] as PieceSymbol | undefined) ?? 'q');
    setPane('variations');
  }, [currentGame, playFromNode, selectedNode]);

  const showBestMove = useCallback(() => {
    if (!currentGame || !selectedNode) return;
    const base = selectedNode.parentId ? currentGame.nodes[selectedNode.parentId] : selectedNode;
    const uci = base.analysis?.best?.pv[0];
    if (!uci) { setToast({ message: 'Analyze this position to reveal Stockfish’s best move.', kind: 'info' }); return; }
    if (base.id !== selectedNode.id) setSelectedNodeId(base.id);
    setArrows([{ from: uci.slice(0, 2), to: uci.slice(2, 4), color: 'green' }]);
  }, [currentGame, selectedNode]);

  const showThreats = useCallback(() => {
    const uci = selectedNode?.analysis?.best?.pv[0];
    if (!uci) { setToast({ message: 'Analyze this position to show the strongest reply.', kind: 'info' }); return; }
    setArrows([{ from: uci.slice(0, 2), to: uci.slice(2, 4), color: 'red' }]);
  }, [selectedNode]);

  const showTacticArrows = useCallback(() => {
    if (!currentGame || !selectedNode?.parentId) return;
    const tactical = detectTactics(selectedNode, currentGame.nodes[selectedNode.parentId]);
    setArrows(tactical.flatMap((item) => item.arrows));
  }, [currentGame, selectedNode]);

  const startRetry = useCallback(() => {
    if (!currentGame || !selectedNodeId) return;
    let target = currentGame.nodes[selectedNodeId];
    if (!['inaccuracy', 'mistake', 'miss', 'blunder'].includes(target.classification)) {
      target = currentGame.originalNodeIds.slice(1).map((id) => currentGame.nodes[id]).find((node) => ['inaccuracy', 'mistake', 'miss', 'blunder'].includes(node.classification)) ?? target;
    }
    if (!target.parentId || !['inaccuracy', 'mistake', 'miss', 'blunder'].includes(target.classification)) {
      setToast({ message: 'No analyzed retry position is available in this game.', kind: 'info' });
      return;
    }
    setRetryTargetId(target.id);
    setRetryAttemptId(null);
    setScreen('retry');
  }, [currentGame, selectedNodeId]);

  const retryMove = useCallback((from: string, to: string, promotion: PieceSymbol) => {
    if (!currentGame || !retryTargetId) return;
    const target = currentGame.nodes[retryTargetId];
    if (!target?.parentId) return;
    const attemptId = playFromNode(currentGame, target.parentId, from, to, promotion, `Retry · move ${target.moveNumber}`);
    if (attemptId) setRetryAttemptId(attemptId);
  }, [currentGame, playFromNode, retryTargetId]);

  const updateBoardSettings = useCallback((patch: Partial<BoardSettings>) => {
    setSettings((current) => ({ ...current, board: { ...current.board, ...patch } }));
  }, []);

  const handleTab = (tab: AppTab) => {
    setPlaying(false);
    if (tab === 'home') setScreen('home');
    else if (tab === 'games') setScreen('games');
    else if (tab === 'settings') setScreen('settings');
    else if (!currentGame) setScreen('import');
    else {
      setPane(tab === 'analyze' ? 'analysis' : 'coach');
      setScreen('review');
    }
  };

  const activeTab: AppTab = screen === 'games' ? 'games'
    : screen === 'settings' ? 'settings'
      : screen === 'home' || screen === 'import' ? 'home'
        : screen === 'review' && pane === 'analysis' ? 'analyze'
          : 'review';

  const report = useMemo(() => currentGame ? generateGameReport(currentGame) : null, [currentGame]);
  const deleteSavedGame = async (game: GameRecord) => {
    if (!window.confirm(`Delete ${game.meta.white} vs ${game.meta.black}? The original PGN and all variations will be removed from this browser.`)) return;
    await deleteGame(game.id);
    setGames((items) => items.filter((item) => item.id !== game.id));
    if (currentGame?.id === game.id) { setCurrentGame(null); setSelectedNodeId(null); setScreen('games'); }
  };

  if (!hydrated) {
    return <div className="app-boot"><span className="boot-knight">♞</span><div className="progress-track"><span /></div><small>Opening your local studio…</small></div>;
  }

  let content: React.ReactNode;
  if (screen === 'home') content = <HomeScreen recentGames={games} quota={quota} onImport={() => setScreen('import')} onOpenGame={openGame} onLoadSample={loadSample} onOpenLibrary={() => setScreen('games')} />;
  else if (screen === 'import') content = <ImportScreen onBack={() => setScreen('home')} onChooseGame={chooseImportedGame} />;
  else if (screen === 'games') content = <LibraryScreen games={games} onOpen={openGame} onDelete={(game) => void deleteSavedGame(game)} onExportOriginal={(game) => downloadText(exportOriginalPgn(game), safeFileName(game))} onExportAnalysis={(game) => downloadText(exportAnnotatedPgn(game), safeFileName(game, '-analysis'))} onImport={() => setScreen('import')} />;
  else if (screen === 'settings') content = <SettingsScreen settings={settings} quota={quota} onChange={setSettings} onClearCache={() => void clearAnalysisCache()} onExportLibrary={() => void exportLibrary()} onImportLibrary={(file) => void importLibrary(file)} />;
  else if (currentGame && selectedNodeId && screen === 'loading') content = <ReviewLoadingScreen game={currentGame} progress={progress} onStop={stopAnalysis} />;
  else if (currentGame && report && screen === 'highlights') content = <ReviewHighlights game={currentGame} report={report} onStart={() => setScreen('review')} onCritical={(id) => { setSelectedNodeId(id); setScreen('review'); }} onReport={() => setScreen('report')} />;
  else if (currentGame && report && screen === 'report') content = <ReportScreen game={currentGame} report={report} onBack={() => setScreen('review')} onSelectPly={(ply) => { const id = currentGame.originalNodeIds[ply]; if (id) setSelectedNodeId(id); setScreen('review'); }} onExport={() => downloadText(exportAnnotatedPgn(currentGame), safeFileName(currentGame, '-analysis'))} />;
  else if (currentGame && retryTargetId && screen === 'retry') content = <RetryScreen game={currentGame} targetId={retryTargetId} attemptId={retryAttemptId} boardSettings={settings.board} progress={progress} onMove={retryMove} onResetAttempt={() => setRetryAttemptId(null)} onBack={() => { setSelectedNodeId(retryTargetId); setScreen('review'); }} />;
  else if (currentGame && selectedNodeId) content = <ReviewWorkspace
    game={currentGame}
    nodeId={selectedNodeId}
    line={navigationLine}
    boardSettings={settings.board}
    progress={progress}
    pane={pane}
    navigation={{ position: Math.max(0, selectedIndex), total: Math.max(0, navigationLine.length - 1), canPrevious: selectedIndex > 0, canNext: selectedIndex >= 0 && selectedIndex < navigationLine.length - 1, playing, first, previous, togglePlay: () => setPlaying((value) => !value), next, last }}
    arrows={arrows}
    onPane={setPane}
    onSelect={selectNode}
    onMove={handleBoardMove}
    onBoardSettings={updateBoardSettings}
    onOpenSettings={() => setScreen('settings')}
    onShowBest={showBestMove}
    onShowThreats={showThreats}
    onPlayAlternative={playAlternative}
    onRetry={startRetry}
    onAnalyzePosition={() => void analyzeNode(currentGame, selectedNodeId, true)}
    onStartReview={() => void startFullReview()}
    quotaBanner={quotaBlocked ? (quota.dailyLimit >= 0 && quota.reviewsUsed >= quota.dailyLimit ? 'blocked' : 'available') : null}
    onQuotaDismiss={() => setQuotaBlocked(false)}
    onStopAnalysis={stopAnalysis}
    onReport={() => setScreen('report')}
    aiSettings={settings.aiCoach ?? null}
    onRenameBranch={(id, name) => setCurrentGame((game) => game ? renameBranch(game, id, name) : game)}
    onDeleteBranch={(id) => setCurrentGame((game) => { if (!game) return game; const root = game.nodes[id]; const nextGame = deleteBranch(game, id); setSelectedNodeId(root?.parentId ?? nextGame.rootId); setActiveTipId(null); return nextGame; })}
    onResetBranch={(id) => setCurrentGame((game) => { if (!game) return game; setSelectedNodeId(id); setActiveTipId(id); return resetBranch(game, id); })}
    onSaveVariations={() => { void saveGame(currentGame).then(() => setToast({ message: 'Variation tree saved locally.', kind: 'success' })).catch(() => setToast({ message: 'Could not save the variation tree.', kind: 'error' })); }}
    onTacticArrows={showTacticArrows}
  />;
  else content = <HomeScreen recentGames={games} quota={quota} onImport={() => setScreen('import')} onOpenGame={openGame} onLoadSample={loadSample} onOpenLibrary={() => setScreen('games')} />;

  const hideNavigation = screen === 'loading';
  return (
    <div className={`app-shell screen-${screen}`}>
      {!hideNavigation && <AppNavigation active={activeTab} onChange={handleTab} hasGame={Boolean(currentGame)} quota={quota} />}
      <div className={hideNavigation ? 'app-content full' : 'app-content'}>{content}</div>
      {toast && <div className={`toast ${toast.kind}`} role="status"><Icon name={toast.kind === 'error' ? 'warning' : toast.kind === 'success' ? 'check' : 'info'} /><span>{toast.message}</span><button type="button" onClick={() => setToast(null)} aria-label="Dismiss"><Icon name="close" size={15} /></button></div>}
    </div>
  );
}
