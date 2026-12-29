import { useMemo, useState } from 'react';
import type { AnalysisProgress, GameRecord } from '../types';
import { buildCoachExplanation } from '../chess/coach';
import { CLASSIFICATION_META } from '../chess/classification';
import { Icon } from './Icon';
import { ClassificationIcon } from './ClassificationIcon';

interface CoachPanelProps {
  game: GameRecord;
  nodeId: string;
  progress: AnalysisProgress;
  onPlayAlternative: (uci: string) => void;
  onRetry: () => void;
  onAnalyzePosition: () => void;
  onUseTacticArrows: () => void;
}

export function CoachPanel({
  game,
  nodeId,
  progress,
  onPlayAlternative,
  onRetry,
  onAnalyzePosition,
  onUseTacticArrows,
}: CoachPanelProps) {
  const [expanded, setExpanded] = useState(false);
  const explanation = useMemo(() => buildCoachExplanation(game, nodeId), [game, nodeId]);
  const node = game.nodes[nodeId];
  const critical = node && ['inaccuracy', 'mistake', 'miss', 'blunder'].includes(node.classification);
  const meta = node ? CLASSIFICATION_META[node.classification] : CLASSIFICATION_META.none;
  const analyzing = progress.status === 'analyzing' || progress.status === 'loading-engine';

  return (
    <aside className="coach-panel">
      <header className="coach-header">
        <div className="coach-avatar"><span>♞</span><i /></div>
        <div><span className="eyebrow">STUDIO COACH</span><h2>{explanation.headline}</h2></div>
        <span className="coach-live"><i /> LOCAL</span>
      </header>

      {analyzing && (
        <div className="engine-progress-card">
          <div className="engine-progress-row">
            <span><Icon name="engine" size={16} /> Stockfish 18</span>
            <b>{progress.depth ? `depth ${progress.depth} · ${progress.nodes.toLocaleString()} nodes` : 'starting'}</b>
          </div>
          <div className="progress-track"><span style={{ width: `${Math.max(2, progress.fraction * 100)}%` }} /></div>
          <small>{progress.message} <em>{progress.evalText}</em></small>
        </div>
      )}

      <section className="classification-hero" style={{ '--class-color': meta.color } as React.CSSProperties}>
        <span className="classification-symbol"><ClassificationIcon classification={node?.classification ?? 'none'} size={45} /></span>
        <div><span>CLASSIFICATION</span><strong>{explanation.classification}</strong></div>
        {node?.analysis?.depth ? <small>depth {node.analysis.depth} · {node.analysis.nodes.toLocaleString()} nodes</small> : null}
      </section>

      <section className="coach-narrative">
        <p>{explanation.summary}</p>
        <div className="eval-comparison">
          <div><span>Before</span><strong>{explanation.evaluationBefore}</strong></div>
          <i>→</i>
          <div><span>After</span><strong>{explanation.evaluationAfter}</strong></div>
        </div>
        <p className="why-matters"><Icon name="info" size={16} /> {explanation.whyItMatters}</p>
      </section>

      {critical && (
        <button type="button" className="retry-cta" onClick={onRetry}>
          <span className="retry-icon"><Icon name="retry" /></span>
          <span><strong>You had a better opportunity</strong><small>Can you find the stronger move?</small></span>
          <Icon name="next" />
        </button>
      )}

      <section className="candidate-section">
        <div className="section-title-row">
          <div><span className="eyebrow">ENGINE CANDIDATES</span><h3>{explanation.bestAlternative ? `Best: ${explanation.bestAlternative}` : 'Alternatives'}</h3></div>
          {!node?.analysis && <button type="button" className="text-button" onClick={onAnalyzePosition}>Analyze</button>}
        </div>
        {explanation.alternatives.length ? (
          <div className="candidate-list">
            {explanation.alternatives.slice(0, 3).map((alternative) => (
              <button type="button" key={`${alternative.rank}-${alternative.uci}`} onClick={() => onPlayAlternative(alternative.uci)}>
                <span className="candidate-rank">{alternative.rank}</span>
                <span className="candidate-main"><strong>{alternative.san}</strong><small>{alternative.line.join(' ')}</small></span>
                <span className="candidate-eval">{alternative.evaluation}</span>
              </button>
            ))}
          </div>
        ) : (
          <div className="empty-candidates"><Icon name="engine" size={22} /><span>Analyze the preceding position for MultiPV lines.</span></div>
        )}
      </section>

      {explanation.tactics.length > 0 && (
        <section className="tactic-strip">
          <div className="section-title-row"><h3>Verified board themes</h3><button type="button" className="text-button" onClick={onUseTacticArrows}>Show arrows</button></div>
          <div className="tactic-chips">
            {explanation.tactics.map((tactic) => <span key={tactic.id} title={tactic.description}>{tactic.title}<i>{tactic.confidence === 'verified' ? '✓' : 'SF'}</i></span>)}
          </div>
        </section>
      )}

      <section className={`explanation-details ${expanded ? 'expanded' : ''}`}>
        <button type="button" className="details-toggle" onClick={() => setExpanded((value) => !value)}>
          <span><Icon name="sparkles" size={17} /> Explain this move</span><Icon name="chevron" size={17} />
        </button>
        {expanded && (
          <div className="details-body">
            <div><span>Opponent’s threat</span><p>{explanation.opponentThreat}</p></div>
            <div><span>Why the alternative matters</span><p>{explanation.whyAlternative}</p></div>
            <div><span>What happens next</span><p>{explanation.whatHappensNext}</p></div>
            <div className="lesson-box"><Icon name="book" size={18} /><span><b>Takeaway</b>{explanation.lesson}</span></div>
          </div>
        )}
      </section>
    </aside>
  );
}
