import { useMemo, useState } from 'react';
import type { PieceSymbol } from 'chess.js';
import type { AnalysisProgress, BoardSettings, GameRecord } from '../types';
import { buildRetryHints, evaluateRetryAttempt } from '../chess/retry';
import { CLASSIFICATION_META } from '../chess/classification';
import { pvToSan } from '../chess/gameModel';
import { ChessBoard, type BoardArrow } from '../components/ChessBoard';
import { EvaluationBar } from '../components/Evaluation';
import { Icon } from '../components/Icon';
import { ClassificationIcon } from '../components/ClassificationIcon';

interface RetryScreenProps {
  game: GameRecord;
  targetId: string;
  attemptId: string | null;
  boardSettings: BoardSettings;
  progress: AnalysisProgress;
  onMove: (from: string, to: string, promotion: PieceSymbol) => void;
  onResetAttempt: () => void;
  onBack: () => void;
}

export function RetryScreen({ game, targetId, attemptId, boardSettings, progress, onMove, onResetAttempt, onBack }: RetryScreenProps) {
  const [hintLevel, setHintLevel] = useState(0);
  const [revealLine, setRevealLine] = useState(false);
  const target = game.nodes[targetId];
  const parent = target?.parentId ? game.nodes[target.parentId] : null;
  const attempt = attemptId ? game.nodes[attemptId] : null;
  const hints = useMemo(() => buildRetryHints(game, targetId), [game, targetId]);
  const verdict = attempt ? evaluateRetryAttempt(game, targetId, attempt.id) : null;
  const bestUci = parent?.analysis?.best?.pv[0];
  const hint = hintLevel > 0 ? hints[Math.min(hintLevel, hints.length) - 1] : null;
  const arrows: BoardArrow[] = hintLevel >= 4 && bestUci ? [{ from: bestUci.slice(0, 2), to: bestUci.slice(2, 4), color: 'gold' }] : [];
  const boardNode = attempt ?? parent;
  const line = parent?.analysis?.best?.pv ? pvToSan(parent.fen, parent.analysis.best.pv, 10) : [];
  const analyzing = progress.status === 'analyzing' || progress.status === 'loading-engine';

  if (!target || !parent || !boardNode) {
    return <main className="retry-screen screen-scroll"><button type="button" className="back-button" onClick={onBack}><Icon name="back" /> Back</button><div className="library-empty"><Icon name="warning" size={32} /><h2>This retry position is unavailable.</h2></div></main>;
  }

  const meta = CLASSIFICATION_META[target.classification];
  return (
    <main className="retry-screen screen-scroll">
      <header className="retry-header"><button type="button" className="back-button" onClick={onBack}><Icon name="back" /> Review</button><div><span className="eyebrow">RETRY TRAINING</span><h1>Find the better opportunity.</h1><p>{game.meta.white} vs {game.meta.black} · before {target.moveNumber}{target.color === 'w' ? '.' : '…'} {target.san}</p></div><span className="retry-class-pill" style={{ '--class-color': meta.color } as React.CSSProperties}><ClassificationIcon classification={target.classification} size={22} />{meta.label}</span></header>

      <div className="retry-layout">
        <section className="retry-board-column">
          <div className="review-board-shell">
            {boardSettings.showEvalBar && <EvaluationBar node={boardNode} orientation={boardSettings.orientation} />}
            <ChessBoard fen={boardNode.fen} settings={boardSettings} lastMove={attempt?.uci ?? parent.uci} arrows={arrows} hintSquares={hint?.squares ?? []} disabled={Boolean(attempt) || analyzing} onMove={onMove} />
          </div>
          <div className="retry-board-caption"><span>{attempt ? `You played ${attempt.san}` : `${target.color === 'w' ? 'White' : 'Black'} to move`}</span><small>{attempt ? 'Engine-checked attempt' : 'Play your answer on the board'}</small></div>
        </section>

        <aside className="retry-coach glass-panel">
          <div className="retry-coach-top"><span className="coach-avatar small">♞</span><div><span className="eyebrow">STUDIO COACH</span><h2>You had a better opportunity here.</h2></div></div>
          {!attempt && !analyzing && <p className="retry-prompt">The original move <b>{target.san}</b> was classified as {meta.label.toLowerCase()}. Calculate the position, then play the move you would choose instead.</p>}
          {analyzing && <div className="retry-analyzing"><span className="engine-spinner" /><div><b>Checking your move with Stockfish</b><small>{progress.message} · {progress.evalText}</small></div></div>}
          {verdict && !analyzing && (
            <div className={`retry-verdict ${verdict.correct ? 'correct' : 'incorrect'}`}><span><Icon name={verdict.correct ? 'check' : 'warning'} /></span><div><h3>{verdict.correct ? 'Strong solution!' : 'Try once more'}</h3><p>{verdict.message}</p></div></div>
          )}

          {hint && !attempt && <div className="hint-card"><span>HINT {hint.level} OF 4</span><p>{hint.text}</p></div>}

          <div className="retry-actions">
            {!attempt ? <><button type="button" className="secondary-button" onClick={() => setHintLevel((level) => Math.min(4, level + 1))} disabled={hintLevel >= 4}><Icon name="sparkles" /> {hintLevel ? 'Next hint' : 'Hint'}</button><button type="button" className="text-button boxed" onClick={() => setHintLevel(4)}>Show best move</button></> : <button type="button" className="primary-button" onClick={() => { onResetAttempt(); setHintLevel(0); setRevealLine(false); }}><Icon name="retry" /> Try another move</button>}
            <button type="button" className="text-button boxed" onClick={() => setRevealLine((value) => !value)} disabled={!line.length}>{revealLine ? 'Hide' : 'Reveal'} continuation</button>
          </div>

          {revealLine && <div className="reveal-line"><span>STOCKFISH MAIN LINE</span><p>{line.map((san, index) => <b key={`${san}-${index}`}>{san}</b>)}</p></div>}

          <div className="retry-original"><span>Original game</span><p><s>{target.san}</s><small>{meta.symbol} {meta.label}</small></p></div>
          <div className="progressive-hints"><span>PROGRESSIVE HINTS</span>{hints.map((item) => <i key={item.level} className={hintLevel >= item.level ? 'revealed' : ''}>{item.level}</i>)}</div>
        </aside>
      </div>
    </main>
  );
}
