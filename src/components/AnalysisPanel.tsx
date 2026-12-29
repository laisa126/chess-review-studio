import { Chess } from 'chess.js';
import type { GameNode, GameRecord, MultiPVLine } from '../types';
import { CLASSIFICATION_META } from '../chess/classification';
import { detectTactics } from '../chess/tactics';
import { formatEngineEval } from '../engine/engineClient';
import { EvaluationGraph } from './Evaluation';
import { Icon } from './Icon';
import { ClassificationIcon } from './ClassificationIcon';

interface AnalysisPanelProps {
  game: GameRecord;
  nodeId: string;
  line: GameNode[];
  onSelect: (nodeId: string) => void;
  onAnalyzePosition: () => void;
}

/** UCI principal variation -> SAN list starting from `fen` (best effort). */
function pvToSanList(fen: string, pv: string[]): string[] {
  try {
    const chess = new Chess(fen);
    const sans: string[] = [];
    for (const uci of pv) {
      const move = chess.move({
        from: uci.slice(0, 2),
        to: uci.slice(2, 4),
        promotion: (uci[4] as 'q' | 'r' | 'b' | 'n' | undefined) ?? undefined,
      });
      if (!move) break;
      sans.push(move.san);
    }
    return sans.length ? sans : pv;
  } catch {
    return pv;
  }
}

function EngineLines({ fen, lines, emptyText }: { fen: string; lines: MultiPVLine[]; emptyText: string }) {
  if (!lines.length) return <div className="empty-candidates"><Icon name="engine" size={22} /><span>{emptyText}</span></div>;
  return (
    <div className="analysis-lines">
      {lines.slice(0, 4).map((line) => {
        const sans = pvToSanList(fen, line.pv);
        return (
          <div className="analysis-line-row" key={line.multipv}>
            <span className="candidate-rank">{line.multipv}</span>
            <span className="candidate-main">
              <strong>{sans[0] ?? '—'}</strong>
              <small>{sans.slice(1, 7).join(' ')}</small>
            </span>
            <span className="candidate-eval">{formatEngineEval(line.eval)}</span>
          </div>
        );
      })}
    </div>
  );
}

/**
 * The Analysis pane: raw engine view of the selected position.
 * (The Review pane shows the coach narrative; this pane shows the
 * numbers behind it - evaluation, principal variations for the
 * position and for the move before it, verified tactics, and the
 * full evaluation graph.)
 */
export function AnalysisPanel({ game, nodeId, line, onSelect, onAnalyzePosition }: AnalysisPanelProps) {
  const node = game.nodes[nodeId];
  if (!node) return null;
  const parent = node.parentId ? game.nodes[node.parentId] ?? null : null;
  const analysis = node.analysis;
  const tactics = detectTactics(node, parent);
  const meta = CLASSIFICATION_META[node.classification];

  return (
    <aside className="coach-panel analysis-panel">
      <header className="coach-header">
        <div className="coach-avatar"><span>♞</span><i /></div>
        <div>
          <span className="eyebrow">ENGINE ANALYSIS</span>
          <h2>{node.san ? `${node.moveNumber}${node.color === 'w' ? '.' : '…'} ${node.san}` : 'Starting position'}</h2>
        </div>
        <span className="coach-live"><i /> LOCAL</span>
      </header>

      <section className="candidate-section" style={{ marginTop: 4 }}>
        <div className="section-title-row">
          <h3>Position evaluation</h3>
          {!analysis && <button type="button" className="text-button" onClick={onAnalyzePosition}>Analyze</button>}
        </div>
        <div className="analysis-eval-row">
          <strong className="analysis-eval-big">{formatEngineEval(analysis?.evalWhite ?? null)}</strong>
          <span className="analysis-meta">
            {analysis ? `depth ${analysis.depth} · ${analysis.nodes.toLocaleString()} nodes` : 'not analyzed yet'}
          </span>
          {node.classification !== 'none' && (
            <span className="analysis-class-chip">
              <ClassificationIcon classification={node.classification} size={20} /> {meta.label}
            </span>
          )}
        </div>
      </section>

      <section className="candidate-section">
        <h3>Best lines — this position</h3>
        <EngineLines
          fen={node.fen}
          lines={analysis?.lines ?? []}
          emptyText="Analyze this position to see Stockfish's principal variations."
        />
      </section>

      {parent && (
        <section className="candidate-section">
          <h3>Alternatives before the move</h3>
          <EngineLines
            fen={parent.fen}
            lines={parent.analysis?.lines ?? []}
            emptyText="The preceding position has not been analyzed with multiple lines."
          />
        </section>
      )}

      {tactics.length > 0 && (
        <section className="candidate-section">
          <h3>Verified tactics</h3>
          <div className="analysis-tactics">
            {tactics.map((tactic) => (
              <div className="analysis-tactic" key={tactic.id}>
                <strong>{tactic.title}</strong>
                <span>{tactic.description}</span>
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="candidate-section">
        <h3>Evaluation graph</h3>
        <EvaluationGraph nodes={line} selectedId={nodeId} onSelect={onSelect} />
      </section>
    </aside>
  );
}
