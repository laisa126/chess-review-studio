import { useMemo, useState } from 'react';
import type { GameNode } from '../types';
import { CLASSIFICATION_META, evaluationToCp, expectedScoreWhite } from '../chess/classification';
import { formatEngineEval } from '../engine/engineClient';

interface EvaluationBarProps {
  node: GameNode;
  orientation: 'w' | 'b';
}

export function EvaluationBar({ node, orientation }: EvaluationBarProps) {
  const evaluation = node.analysis?.evalWhite ?? null;
  const whiteShare = expectedScoreWhite(evaluation) * 100;
  const visualWhite = orientation === 'w' ? whiteShare : 100 - whiteShare;
  const topColor = orientation === 'w' ? 'var(--eval-black)' : 'var(--eval-white)';
  const bottomColor = orientation === 'w' ? 'var(--eval-white)' : 'var(--eval-black)';
  const label = formatEngineEval(evaluation);
  const labelTop = evaluation?.mate !== null
    ? (evaluation?.mate ?? 0) < 0
    : (evaluation?.cp ?? 0) < 0;
  return (
    <div className="evaluation-bar" aria-label={`Position evaluation ${label}`}>
      <div className="eval-top" style={{ height: `${100 - visualWhite}%`, background: topColor }} />
      <div className="eval-bottom" style={{ height: `${visualWhite}%`, background: bottomColor }} />
      <span className={`eval-label ${labelTop ? 'at-top' : 'at-bottom'}`}>{label}</span>
      {!evaluation && <span className="eval-thinking">···</span>}
    </div>
  );
}

interface EvaluationGraphProps {
  nodes: GameNode[];
  selectedId: string;
  onSelect: (id: string) => void;
  compact?: boolean;
}

function graphValue(node: GameNode): number | null {
  const evaluation = node.analysis?.evalWhite;
  if (!evaluation) return null;
  if (evaluation.mate !== null) return evaluation.mate > 0 ? 1000 : -1000;
  return evaluationToCp(evaluation);
}

export function EvaluationGraph({ nodes, selectedId, onSelect, compact = false }: EvaluationGraphProps) {
  const [hovered, setHovered] = useState<number | null>(null);
  const width = 900;
  const height = compact ? 160 : 220;
  const insetX = 16;
  const insetY = 18;
  const usableW = width - insetX * 2;
  const usableH = height - insetY * 2;
  const points = useMemo(() => nodes.map((node, index) => {
    const value = graphValue(node);
    const x = insetX + (nodes.length <= 1 ? 0 : (index / (nodes.length - 1)) * usableW);
    // Compress large evaluations while retaining equality detail.
    const normalized = value === null ? 0 : Math.tanh(value / 450);
    const y = insetY + (1 - (normalized + 1) / 2) * usableH;
    return { node, value, x, y };
  }), [nodes, usableH, usableW]);

  const analysed = points.filter((point) => point.value !== null);
  const line = analysed.map((point) => `${point.x},${point.y}`).join(' ');
  const area = analysed.length
    ? `${analysed[0].x},${insetY + usableH / 2} ${line} ${analysed[analysed.length - 1].x},${insetY + usableH / 2}`
    : '';
  const selectedIndex = nodes.findIndex((node) => node.id === selectedId);
  const tooltipPoint = hovered !== null ? points[hovered] : null;

  return (
    <div className={`evaluation-graph ${compact ? 'compact' : ''}`}>
      <svg viewBox={`0 0 ${width} ${height}`} role="img" aria-label="Interactive game evaluation graph">
        <defs>
          <linearGradient id="eval-area" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#8cbd57" stopOpacity=".42" />
            <stop offset=".5" stopColor="#8cbd57" stopOpacity=".08" />
            <stop offset="1" stopColor="#e05a4f" stopOpacity=".25" />
          </linearGradient>
        </defs>
        <rect x={insetX} y={insetY} width={usableW} height={usableH} rx="10" className="graph-bg" />
        <line x1={insetX} y1={insetY + usableH / 2} x2={insetX + usableW} y2={insetY + usableH / 2} className="graph-zero" />
        <line x1={insetX} y1={insetY + usableH * .25} x2={insetX + usableW} y2={insetY + usableH * .25} className="graph-guide" />
        <line x1={insetX} y1={insetY + usableH * .75} x2={insetX + usableW} y2={insetY + usableH * .75} className="graph-guide" />
        {area && <polygon points={area} fill="url(#eval-area)" />}
        {line && <polyline points={line} className="graph-line" />}
        {selectedIndex >= 0 && points[selectedIndex] && (
          <line x1={points[selectedIndex].x} y1={insetY} x2={points[selectedIndex].x} y2={insetY + usableH} className="graph-cursor" />
        )}
        {points.map((point, index) => {
          if (point.value === null) return null;
          const classification = point.node.classification;
          const important = ['brilliant', 'great', 'tricky', 'inaccuracy', 'mistake', 'miss', 'blunder'].includes(classification);
          return (
            <g key={point.node.id}>
              <circle
                cx={point.x}
                cy={point.y}
                r={important ? 6 : 3.2}
                fill={important ? CLASSIFICATION_META[classification].color : '#d8e0d0'}
                className="graph-point"
                tabIndex={0}
                role="button"
                aria-label={`Move ${index}: ${point.node.san ?? 'start'}, evaluation ${formatEngineEval(point.node.analysis?.evalWhite ?? null)}`}
                onClick={() => onSelect(point.node.id)}
                onKeyDown={(event) => { if (event.key === 'Enter' || event.key === ' ') onSelect(point.node.id); }}
                onMouseEnter={() => setHovered(index)}
                onMouseLeave={() => setHovered(null)}
              />
              {important && <text x={point.x} y={point.y - 10} textAnchor="middle" className="graph-symbol">{CLASSIFICATION_META[classification].symbol}</text>}
            </g>
          );
        })}
        <text x={insetX + 5} y={insetY + 12} className="graph-axis">WHITE</text>
        <text x={insetX + 5} y={insetY + usableH - 5} className="graph-axis">BLACK</text>
      </svg>
      {tooltipPoint && (
        <div className="graph-tooltip" style={{ left: `${(tooltipPoint.x / width) * 100}%` }}>
          <strong>{tooltipPoint.node.san ?? 'Start'}</strong>
          <span>{formatEngineEval(tooltipPoint.node.analysis?.evalWhite ?? null)}</span>
          <small>{CLASSIFICATION_META[tooltipPoint.node.classification].label}</small>
        </div>
      )}
      {analysed.length === 0 && <div className="graph-empty">Run a review to draw the real evaluation curve.</div>}
    </div>
  );
}
