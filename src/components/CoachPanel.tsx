import { useEffect, useMemo, useRef, useState } from 'react';
import type { AiCoachSettings, AnalysisProgress, GameRecord } from '../types';
import { buildCoachExplanation } from '../chess/coach';
import { answerCoachQuestion, type CoachChatMessage } from '../chess/coachChat';
import { askAiCoach, isAiConfigured } from '../chess/aiCoach';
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
  aiSettings?: AiCoachSettings | null;
  onSelectNode?: (nodeId: string) => void;
}

const CHAT_GREETING: CoachChatMessage = {
  role: 'coach',
  source: 'local',
  text: 'Ask me anything about this move — why it worked (or didn\'t), what was threatened, or what the plan is. The suggestions below are a good start.',
};

export function CoachPanel({
  game,
  nodeId,
  progress,
  onPlayAlternative,
  onRetry,
  onAnalyzePosition,
  onUseTacticArrows,
  aiSettings,
  onSelectNode,
}: CoachPanelProps) {
  const [expanded, setExpanded] = useState(false);
  const [messages, setMessages] = useState<CoachChatMessage[]>([CHAT_GREETING]);
  const [draft, setDraft] = useState('');
  const [busy, setBusy] = useState(false);
  const chatScrollRef = useRef<HTMLDivElement | null>(null);
  const explanation = useMemo(() => buildCoachExplanation(game, nodeId), [game, nodeId]);
  const node = game.nodes[nodeId];
  const critical = node && ['inaccuracy', 'mistake', 'miss', 'blunder'].includes(node.classification);
  const meta = node ? CLASSIFICATION_META[node.classification] : CLASSIFICATION_META.none;
  const analyzing = progress.status === 'analyzing' || progress.status === 'loading-engine';
  const aiReady = isAiConfigured(aiSettings ?? null);

  useEffect(() => {
    setMessages([CHAT_GREETING]);
    setDraft('');
    setBusy(false);
  }, [game.id, nodeId]);

  useEffect(() => {
    const element = chatScrollRef.current;
    if (element) element.scrollTop = element.scrollHeight;
  }, [messages, busy]);

  const sendQuestion = async (rawQuestion: string) => {
    const question = rawQuestion.trim();
    if (!question || busy) return;
    const userMessage: CoachChatMessage = { role: 'user', text: question, source: 'local' };
    const history = [...messages, userMessage];
    setMessages(history);
    setDraft('');

    if (aiReady && aiSettings) {
      setBusy(true);
      try {
        const text = await askAiCoach(aiSettings, game, nodeId, question, messages);
        setMessages([...history, { role: 'coach', text, source: 'ai' }]);
        setBusy(false);
        return;
      } catch {
        // Any AI failure (offline, bad key, endpoint down) falls back silently
        // to the built-in local coach — the answer below.
        setBusy(false);
      }
    }
    setMessages([...history, answerCoachQuestion(game, nodeId, question, messages)]);
  };

  return (
    <aside className="coach-panel">
      <header className="coach-header">
        <div className="coach-avatar"><span>♞</span><i /></div>
        <div><span className="eyebrow">STUDIO COACH</span><h2>{explanation.headline}</h2></div>
        <span className="coach-live"><i /> {aiReady ? 'AI + LOCAL' : 'LOCAL'}</span>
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
        {explanation.themes.length > 0 && (
          <div className="theme-chips" aria-label="Position themes">
            {explanation.themes.map((theme) => <span key={theme} className="theme-chip">{theme}</span>)}
          </div>
        )}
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
            <div><span>Plan</span><p>{explanation.plan}</p></div>
            {explanation.checklist.length > 0 && (
              <div><span>Watch-points</span><ul className="checklist">{explanation.checklist.map((item) => <li key={item}>{item}</li>)}</ul></div>
            )}
            <div className="lesson-box"><Icon name="book" size={18} /><span><b>Takeaway</b>{explanation.lesson}</span></div>
          </div>
        )}
      </section>

      <section className="coach-chat" aria-label="Talk to the coach">
        <div className="section-title-row">
          <div><span className="eyebrow">ASK THE COACH</span><h3>Dialogue</h3></div>
          <span className="chat-mode">{aiReady ? (aiSettings?.provider === 'pollinations' ? 'AI · Pollinations free' : 'AI · your key') : 'Built-in coach'}</span>
        </div>
        <div className="chat-messages" ref={chatScrollRef}>
          {messages.map((message, index) => (
            <div key={index} className={`chat-message ${message.role}`}>
              <p>{message.text}</p>
              {message.role === 'coach' && <span className="chat-source">{message.source === 'ai' ? 'AI' : 'Coach'}</span>}
              {message.action && (
                <button
                  type="button"
                  className="secondary-button compact chat-action"
                  onClick={() => {
                    const action = message.action;
                    if (!action) return;
                    if (action.type === 'play-uci') onPlayAlternative(action.uci);
                    else onSelectNode?.(action.nodeId);
                  }}
                >
                  <Icon name="next" size={14} /> {message.action.label}
                </button>
              )}
            </div>
          ))}
          {busy && <div className="chat-message coach pending"><p>Thinking…</p></div>}
        </div>
        <div className="chat-chips">
          {explanation.followUps.map((followUp) => (
            <button type="button" key={followUp} className="chat-chip" disabled={busy} onClick={() => void sendQuestion(followUp)}>{followUp}</button>
          ))}
        </div>
        <form
          className="chat-form"
          onSubmit={(event) => { event.preventDefault(); void sendQuestion(draft); }}
        >
          <input
            type="text"
            value={draft}
            onChange={(event) => setDraft(event.target.value)}
            placeholder="Why was this a mistake? What was the threat?"
            aria-label="Ask the coach a question"
            disabled={busy}
          />
          <button type="submit" className="primary-button compact" disabled={busy || !draft.trim()}>Ask</button>
        </form>
      </section>
    </aside>
  );
}
