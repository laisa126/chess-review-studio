import { useEffect, useMemo, useRef } from 'react';
import type { GameNode, GameRecord } from '../types';
import { CLASSIFICATION_META } from '../chess/classification';
import { ClassificationIcon } from './ClassificationIcon';

interface MoveListProps {
  game: GameRecord;
  line: GameNode[];
  selectedId: string;
  onSelect: (id: string) => void;
}

interface MoveRow { number: number; white?: GameNode; black?: GameNode; }

export function MoveList({ game, line, selectedId, onSelect }: MoveListProps) {
  const selectedRef = useRef<HTMLButtonElement | null>(null);
  const rows = useMemo(() => {
    const map = new Map<number, MoveRow>();
    line.filter((node) => node.san).forEach((node) => {
      const row = map.get(node.moveNumber) ?? { number: node.moveNumber };
      if (node.color === 'w') row.white = node;
      else row.black = node;
      map.set(node.moveNumber, row);
    });
    return [...map.values()].sort((a, b) => a.number - b.number);
  }, [line]);

  useEffect(() => {
    selectedRef.current?.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  }, [selectedId]);

  const renderMove = (node?: GameNode) => {
    if (!node) return <span className="move-placeholder">—</span>;
    const meta = CLASSIFICATION_META[node.classification];
    const isSelected = node.id === selectedId;
    const branch = !node.isMainLine;
    return (
      <button
        type="button"
        ref={isSelected ? selectedRef : undefined}
        className={`move-button ${isSelected ? 'active' : ''} ${branch ? 'variation-move' : ''}`}
        onClick={() => onSelect(node.id)}
        title={`${node.san} · ${meta.label}`}
      >
        <span className="move-san">{node.san}</span>
        {node.classification !== 'none' ? (
          <span className="move-classification"><ClassificationIcon classification={node.classification} size={17} /></span>
        ) : node.analysis ? <span className="move-pending">·</span> : null}
      </button>
    );
  };

  const isBranch = line.some((node) => !node.isMainLine);
  return (
    <section className="move-list" aria-label="Game moves">
      <header className="move-list-header">
        <span>{isBranch ? 'Selected variation' : 'Original game'}</span>
        <small>{Math.max(0, line.length - 1)} plies</small>
      </header>
      <div className="move-list-scroll">
        {rows.map((row) => (
          <div className="move-row" key={row.number}>
            <span className="move-number">{row.number}.</span>
            {renderMove(row.white)}
            {renderMove(row.black)}
          </div>
        ))}
        {rows.length === 0 && <div className="move-list-empty">No moves yet. Play a legal move on the board.</div>}
      </div>
      <footer className="move-list-footer">
        <span>{game.meta.result}</span>
        <span>{game.meta.opening}</span>
      </footer>
    </section>
  );
}
