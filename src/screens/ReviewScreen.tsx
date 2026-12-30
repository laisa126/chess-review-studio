import { Chess, type PieceSymbol } from 'chess.js';
import type { AiCoachSettings, AnalysisProgress, BoardSettings, GameNode, GameRecord, GameReport } from '../types';
import { CLASSIFICATION_META } from '../chess/classification';
import { detectTactics } from '../chess/tactics';
import { formatEngineEval } from '../engine/engineClient';
import { ChessBoard, type BoardArrow } from '../components/ChessBoard';
import { CoachPanel } from '../components/CoachPanel';
import { AnalysisPanel } from '../components/AnalysisPanel';
import { ClassificationIcon } from '../components/ClassificationIcon';
import { EvaluationBar, EvaluationGraph } from '../components/Evaluation';
import { MoveList } from '../components/MoveList';
import { BoardToolbar, MoveControls } from '../components/Navigation';
import { VariationTree } from '../components/VariationTree';
import { Icon } from '../components/Icon';

export type ReviewPane = 'coach' | 'analysis' | 'variations';

interface NavigationState {
  position: number;
  total: number;
  canPrevious: boolean;
  canNext: boolean;
  playing: boolean;
  first: () => void;
  previous: () => void;
  togglePlay: () => void;
  next: () => void;
  last: () => void;
}

interface ReviewWorkspaceProps {
  game: GameRecord;
  nodeId: string;
  line: GameNode[];
  boardSettings: BoardSettings;
  progress: AnalysisProgress;
  pane: ReviewPane;
  navigation: NavigationState;
  arrows: BoardArrow[];
  onPane: (pane: ReviewPane) => void;
  onSelect: (id: string) => void;
  onMove: (from: string, to: string, promotion: PieceSymbol) => void;
  onBoardSettings: (patch: Partial<BoardSettings>) => void;
  onOpenSettings: () => void;
  onShowBest: () => void;
  onShowThreats: () => void;
  onPlayAlternative: (uci: string) => void;
  onRetry: () => void;
  onAnalyzePosition: () => void;
  onStartReview: () => void;
  quotaBanner?: 'blocked' | 'available' | null;
  onQuotaDismiss?: () => void;
  onStopAnalysis: () => void;
  onReport: () => void;
  onRenameBranch: (id: string, name: string) => void;
  onDeleteBranch: (id: string) => void;
  onResetBranch: (id: string) => void;
  onSaveVariations: () => void;
  onTacticArrows: () => void;
  aiSettings?: AiCoachSettings | null;
}

function terminalBadge(node: GameNode): string | null {
  try {
    const chess = new Chess(node.fen);
    if (chess.isCheckmate()) return 'Checkmate';
    if (chess.isStalemate()) return 'Stalemate';
    if (chess.isInsufficientMaterial()) return 'Draw · material';
    if (chess.isDrawByFiftyMoves()) return 'Draw · fifty-move rule';
    if (node.analysis?.terminalKind === 'threefold-repetition') return 'Draw · repetition';
    if (chess.isCheck()) return 'Check';
  } catch { /* already validated */ }
  return null;
}

export function ReviewWorkspace(props: ReviewWorkspaceProps) {
  const node = props.game.nodes[props.nodeId];
  const status = terminalBadge(node);
  const topColor = props.boardSettings.orientation === 'w' ? 'b' : 'w';
  const bottomColor = topColor === 'w' ? 'b' : 'w';
  const player = (color: 'w' | 'b') => color === 'w'
    ? { name: props.game.meta.white, rating: props.game.meta.whiteRating }
    : { name: props.game.meta.black, rating: props.game.meta.blackRating };
  const topPlayer = player(topColor);
  const bottomPlayer = player(bottomColor);
  const analyzing = props.progress.status === 'analyzing' || props.progress.status === 'loading-engine';
  const selectedIsBranch = !node.isMainLine;
  const boardArrows: BoardArrow[] = props.arrows.length
    ? props.arrows
    : node.uci
      ? [{ from: node.uci.slice(0, 2), to: node.uci.slice(2, 4), color: 'blue' }]
      : [];

  return (
    <main className="review-screen">
      <header className="review-topbar glass">
        <div className="game-identity"><button type="button" className="mini-brand" aria-label="Game menu">♞</button><div><strong>{props.game.meta.white} <i>vs</i> {props.game.meta.black}</strong><small>{props.game.meta.opening} {props.game.meta.eco ? `· ${props.game.meta.eco}` : ''}</small></div></div>
        <div className="review-mode-tabs" role="tablist">
          <button type="button" className={props.pane === 'coach' ? 'active' : ''} onClick={() => props.onPane('coach')}><Icon name="review" /> Review</button>
          <button type="button" className={props.pane === 'analysis' ? 'active' : ''} onClick={() => props.onPane('analysis')}><Icon name="analyze" /> Analysis</button>
          <button type="button" className={props.pane === 'variations' ? 'active' : ''} onClick={() => props.onPane('variations')}><Icon name="tree" /> Variations</button>
        </div>
        <div className="topbar-actions">
          {analyzing ? <button type="button" className="stop-button" onClick={props.onStopAnalysis}><Icon name="stop" size={15} /> Stop</button> : !props.game.reviewed ? <button type="button" className="primary-button compact" onClick={props.onStartReview}><Icon name="sparkles" size={16} /> Review game</button> : null}
          <button type="button" className="secondary-button compact" onClick={props.onReport}><Icon name="report" size={16} /> Report</button>
        </div>
      </header>

      {props.quotaBanner && (
        <div className="quota-banner" role="status">
          <div className="quota-banner-copy">
            <strong>{props.quotaBanner === 'blocked' ? 'Daily review limit reached' : 'Review limit raised'}</strong>
            <span>
              {props.quotaBanner === 'blocked'
                ? 'This game has not been scanned yet. You can still explore the position and play variations, or raise the limit to scan the full game now.'
                : 'The full-game scan is available again for this game.'}
            </span>
          </div>
          <div className="quota-banner-actions">
            {props.quotaBanner === 'blocked' ? (
              <button type="button" className="primary-button compact" onClick={props.onOpenSettings}>Raise limit in Settings</button>
            ) : (
              <button type="button" className="primary-button compact" onClick={props.onStartReview}>Scan this game</button>
            )}
            <button type="button" className="secondary-button compact" onClick={() => props.onQuotaDismiss?.()}>Dismiss</button>
          </div>
        </div>
      )}

      <div className="review-workspace">
        <section className="board-column">
          <div className="player-strip top"><span className={`player-piece ${topColor}`}>♟</span><div><strong>{topPlayer.name}</strong><small>{topPlayer.rating ?? 'Unrated'}</small></div><span className="player-eval">{topColor === 'w' ? formatEngineEval(node.analysis?.evalWhite ?? null) : ''}</span></div>
          <div className="review-board-shell">
            {props.boardSettings.showEvalBar && <EvaluationBar node={node} orientation={props.boardSettings.orientation} />}
            <ChessBoard
              fen={node.fen}
              settings={props.boardSettings}
              lastMove={node.uci}
              arrows={boardArrows}
              onMove={props.onMove}
              onSwipe={(direction) => direction === 'next' ? props.navigation.next() : props.navigation.previous()}
            />
            {status && <span className="board-status-pill">{status}</span>}
            {selectedIsBranch && <span className="branch-mode-pill"><Icon name="tree" size={13} /> Variation</span>}
          </div>
          <div className="player-strip bottom"><span className={`player-piece ${bottomColor}`}>♟</span><div><strong>{bottomPlayer.name}</strong><small>{bottomPlayer.rating ?? 'Unrated'}</small></div><span className="turn-indicator">{new Chess(node.fen).turn() === bottomColor ? 'TO MOVE' : ''}</span></div>
          <div className="floating-board-controls"><BoardToolbar settings={props.boardSettings} onUpdate={props.onBoardSettings} onOpenSettings={props.onOpenSettings} onShowBest={props.onShowBest} onShowThreats={props.onShowThreats} /></div>
          <MoveControls {...props.navigation} onFirst={props.navigation.first} onPrevious={props.navigation.previous} onTogglePlay={props.navigation.togglePlay} onNext={props.navigation.next} onLast={props.navigation.last} />
        </section>

        <section className="insight-column">
          {props.pane === 'variations' ? (
            <VariationTree game={props.game} selectedId={props.nodeId} onSelect={props.onSelect} onRename={props.onRenameBranch} onDelete={props.onDeleteBranch} onReset={props.onResetBranch} onSave={props.onSaveVariations} />
          ) : props.pane === 'analysis' ? (
            <AnalysisPanel game={props.game} nodeId={props.nodeId} line={props.line} onSelect={props.onSelect} onAnalyzePosition={props.onAnalyzePosition} />
          ) : (
            <CoachPanel game={props.game} nodeId={props.nodeId} progress={props.progress} onPlayAlternative={props.onPlayAlternative} onRetry={props.onRetry} onAnalyzePosition={props.onAnalyzePosition} onUseTacticArrows={props.onTacticArrows} aiSettings={props.aiSettings ?? null} onSelectNode={props.onSelect} />
          )}
        </section>

        <section className="review-bottom-panel glass-panel">
          <div className="bottom-moves"><MoveList game={props.game} line={props.line} selectedId={props.nodeId} onSelect={props.onSelect} /></div>
          <div className="bottom-graph">
            <div className="section-title-row"><div><span className="eyebrow">EVALUATION</span><h3>{selectedIsBranch ? 'Selected variation' : 'Original game'}</h3></div><span className="graph-legend"><i className="white" /> White <i className="black" /> Black</span></div>
            <EvaluationGraph nodes={props.line} selectedId={props.nodeId} onSelect={props.onSelect} compact />
          </div>
        </section>
      </div>
    </main>
  );
}

interface ReviewLoadingScreenProps {
  game: GameRecord;
  progress: AnalysisProgress & { position?: number; total?: number };
  onStop: () => void;
}

export function ReviewLoadingScreen({ game, progress, onStop }: ReviewLoadingScreenProps) {
  const index = Math.max(0, Math.min(game.originalNodeIds.length - 1, (progress.position ?? 1) - 1));
  const node = game.nodes[game.originalNodeIds[index]];
  const fraction = Math.max(0, Math.min(1, progress.fraction));
  return (
    <main className="loading-screen">
      <div className="loading-ambient one" /><div className="loading-ambient two" />
      <section className="loading-card glass-panel">
        <div className="loading-brand"><span>♞</span><div><b>CHESS</b><small>REVIEW STUDIO</small></div></div>
        <div className="loading-board-wrap"><div className="loading-board-glow" /><ChessBoard fen={node.fen} settings={{ orientation: 'w', showCoordinates: false, showArrows: false, showEvalBar: false, showLegalMoves: false, showLastMove: true, theme: 'green', pieceSet: 'staunton', animationMs: 100 }} lastMove={node.uci} disabled /><span className="engine-orbit"><Icon name="engine" /></span></div>
        <span className="eyebrow">STOCKFISH 18 · LOCAL WASM</span>
        <h1>Reading the story<br />of your game.</h1>
        <p>{progress.message}</p>
        <div className="loading-progress"><span style={{ width: `${fraction * 100}%` }} /></div>
        <div className="loading-stats"><span><b>{Math.round(fraction * 100)}%</b> complete</span><span><b>{progress.depth || '—'}</b> depth</span><span><b>{progress.nodes ? progress.nodes.toLocaleString() : '—'}</b> nodes</span><span><b>{progress.evalText}</b> evaluation</span></div>
        <div className="loading-game"><span>{game.meta.white}</span><i>{game.meta.result}</i><span>{game.meta.black}</span></div>
        <button type="button" className="text-button boxed" onClick={onStop}><Icon name="stop" size={15} /> Stop analysis</button>
      </section>
    </main>
  );
}

interface ReviewHighlightsProps {
  game: GameRecord;
  report: GameReport;
  onStart: () => void;
  onCritical: (nodeId: string) => void;
  onReport: () => void;
}

export function ReviewHighlights({ game, report, onStart, onCritical, onReport }: ReviewHighlightsProps) {
  const critical = game.originalNodeIds.slice(1).map((id) => game.nodes[id]).filter((node) => ['brilliant', 'great', 'inaccuracy', 'mistake', 'miss', 'blunder'].includes(node.classification));
  const errors = critical.filter((node) => ['mistake', 'miss', 'blunder'].includes(node.classification));
  const insights = report.insights;
  const biggestTurn = insights?.turningPoints.reduce<typeof insights.turningPoints[number] | null>(
    (max, point) => (!max || Math.abs(point.swing) > Math.abs(max.swing) ? point : max),
    null,
  );
  const headline = biggestTurn
    ? `The game turned at ${biggestTurn.san} — a ${Math.abs(Math.round(biggestTurn.swing * 100))}-point swing.`
    : errors.length
      ? `The game turned around ${errors[0].moveNumber}${errors[0].color === 'w' ? '.' : '…'} ${errors[0].san}.`
      : 'Both sides kept the game under control.';
  const openingExitNode = insights?.openingExitPly != null ? game.nodes[game.originalNodeIds[insights.openingExitPly]] : null;
  const topPattern = insights?.patterns[0] ?? null;
  return (
    <main className="highlights-screen screen-scroll">
      <header className="highlights-header"><div><span className="eyebrow">REVIEW COMPLETE</span><h1>The story of the game.</h1><p>{game.meta.white} vs {game.meta.black} · {game.meta.opening}</p></div><button type="button" className="secondary-button" onClick={onReport}><Icon name="report" /> Full report</button></header>
      <section className="highlight-summary glass-panel">
        <div className="summary-coach"><span className="coach-avatar">♞</span><div><span className="eyebrow">COACH SUMMARY</span><h2>{headline}</h2><p>{errors.length ? `${errors.length} critical moment${errors.length === 1 ? '' : 's'} deserve a closer look. Retry them before reading the engine line.` : 'The review found no mistakes or blunders at the selected engine depth.'}</p></div></div>
        <div className="mini-accuracy"><span><b>{report.white.accuracy.toFixed(1)}</b><small>{game.meta.white}</small></span><i>ACCURACY</i><span><b>{report.black.accuracy.toFixed(1)}</b><small>{game.meta.black}</small></span></div>
      </section>
      {insights && (
        <section className="insights-strip">
          {biggestTurn ? (
            <button type="button" className="insight-card glass-panel" onClick={() => onCritical(biggestTurn.nodeId)}>
              <span className="eyebrow">BIGGEST TURNING POINT</span>
              <strong>{biggestTurn.san}</strong>
              <p>{biggestTurn.description}</p>
            </button>
          ) : (
            <div className="insight-card glass-panel"><span className="eyebrow">BIGGEST TURNING POINT</span><strong>None detected</strong><p>No single move swung the expected score decisively.</p></div>
          )}
          <div className="insight-card glass-panel">
            <span className="eyebrow">OPENING THEORY</span>
            <strong>{openingExitNode ? `Book until move ${openingExitNode.moveNumber}${openingExitNode.color === 'w' ? '' : '…'}` : 'Left theory early'}</strong>
            <p>{openingExitNode ? `Last book move: ${openingExitNode.san}. After that, both sides were on their own.` : 'No long theoretical battle to follow in this game.'}</p>
          </div>
          <div className="insight-card glass-panel">
            <span className="eyebrow">TRAINING FOCUS</span>
            <strong>{topPattern ? `${topPattern.color === 'w' ? 'White' : 'Black'}: ${topPattern.label}` : 'No recurring pattern'}</strong>
            <p>{topPattern ? `Seen ${topPattern.count} time${topPattern.count === 1 ? '' : 's'}${topPattern.exampleSan ? `, e.g. ${topPattern.exampleSan}` : ''}. Run the checks-captures-threats scan before moving.` : 'Mistakes were isolated rather than systematic — keep the same disciplined process.'}</p>
          </div>
        </section>
      )}
      <section className="highlight-timeline">
        <div className="section-title-row"><div><span className="eyebrow">KEY MOMENTS</span><h2>Review highlights</h2></div><span>{critical.length} moments</span></div>
        <div className="highlight-cards">{critical.slice(0, 8).map((node) => { const meta = CLASSIFICATION_META[node.classification]; const parent = node.parentId ? game.nodes[node.parentId] : null; const tactics = detectTactics(node, parent); return <button type="button" key={node.id} className="highlight-card glass-panel" onClick={() => onCritical(node.id)} style={{ '--class-color': meta.color } as React.CSSProperties}><span className="highlight-symbol"><ClassificationIcon classification={node.classification} size={48} /></span><div><span>{node.moveNumber}{node.color === 'w' ? '.' : '…'} {node.san}</span><strong>{meta.label}</strong><p>{tactics[0]?.description ?? `${formatEngineEval(parent?.analysis?.evalWhite ?? null)} → ${formatEngineEval(node.analysis?.evalWhite ?? null)}`}</p></div><Icon name="next" /></button>; })}{critical.length === 0 && <div className="library-empty"><Icon name="check" size={30} /><h3>No critical classifications</h3><p>Open the move-by-move review to inspect every engine candidate.</p></div>}</div>
      </section>
      <div className="highlights-actions"><button type="button" className="primary-button large" onClick={onStart}>Start move-by-move review <Icon name="next" /></button></div>
    </main>
  );
}
