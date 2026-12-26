import { useMemo, useState } from 'react';
import type { GameNode, GameRecord } from '../types';
import { getBranchRoot, pathToNode } from '../chess/gameModel';
import { formatEngineEval } from '../engine/engineClient';
import { Icon } from './Icon';

interface VariationTreeProps {
  game: GameRecord;
  selectedId: string;
  onSelect: (id: string) => void;
  onRename: (id: string, name: string) => void;
  onDelete: (id: string) => void;
  onReset: (id: string) => void;
  onSave: () => void;
}

function branchSequence(game: GameRecord, root: GameNode): GameNode[] {
  const line = [root];
  const seen = new Set([root.id]);
  let current = root;
  while (current.children.length) {
    const next = current.children.map((id) => game.nodes[id]).find((node) => node && node.branchName === null);
    if (!next || seen.has(next.id)) break;
    seen.add(next.id);
    line.push(next);
    current = next;
  }
  return line;
}

export function VariationTree({ game, selectedId, onSelect, onRename, onDelete, onReset, onSave }: VariationTreeProps) {
  const [editing, setEditing] = useState<string | null>(null);
  const [name, setName] = useState('');
  const selectedPath = useMemo(() => new Set(pathToNode(game, selectedId).map((node) => node.id)), [game, selectedId]);
  const branches = useMemo(
    () => Object.values(game.nodes).filter((node) => node.branchName !== null).sort((a, b) => a.createdAt - b.createdAt),
    [game],
  );
  const activeRoot = getBranchRoot(game, selectedId);

  return (
    <section className="variation-tree-panel">
      <header className="panel-heading">
        <div><span className="eyebrow">WHAT IF?</span><h3>Variation explorer</h3></div>
        <div className="variation-heading-actions"><button type="button" className="icon-button subtle" onClick={onSave} title="Save variations now"><Icon name="save" size={15} /></button><span className="count-pill">{branches.length}</span></div>
      </header>

      <button type="button" className={`original-line-card ${!activeRoot ? 'active' : ''}`} onClick={() => onSelect(game.rootId)}>
        <span className="tree-node-dot main" />
        <span><strong>Original game</strong><small>{game.originalPlyCount} plies · protected</small></span>
        <Icon name="chevron" size={16} />
      </button>

      <div className="branch-list">
        {branches.map((root, index) => {
          const sequence = branchSequence(game, root);
          const parent = root.parentId ? game.nodes[root.parentId] : null;
          const originalReply = parent?.children.map((id) => game.nodes[id]).find((node) => node?.isMainLine);
          const active = selectedPath.has(root.id);
          return (
            <article className={`branch-card ${active ? 'active' : ''}`} key={root.id}>
              <div className="branch-rail"><span>{String.fromCharCode(65 + (index % 26))}</span></div>
              <div className="branch-content">
                <div className="branch-title-row">
                  {editing === root.id ? (
                    <form onSubmit={(event) => { event.preventDefault(); onRename(root.id, name); setEditing(null); }}>
                      <input autoFocus value={name} onChange={(event) => setName(event.target.value)} maxLength={60} aria-label="Variation name" />
                    </form>
                  ) : (
                    <button type="button" className="branch-title" onClick={() => onSelect(sequence[sequence.length - 1]?.id ?? root.id)}>
                      <strong>{root.branchName}</strong>
                      <small>from {parent?.san ? `${parent.moveNumber}${parent.color === 'b' ? '…' : '.'} ${parent.san}` : 'start'}</small>
                    </button>
                  )}
                  <button type="button" className="icon-button subtle" title="Rename variation" onClick={() => { setEditing(root.id); setName(root.branchName ?? 'Variation'); }}><Icon name="edit" size={15} /></button>
                </div>
                <button type="button" className="branch-moves" onClick={() => onSelect(sequence[sequence.length - 1]?.id ?? root.id)}>
                  {sequence.slice(0, 8).map((node) => <span key={node.id}>{node.san}</span>)}
                  {sequence.length > 8 && <span>+{sequence.length - 8}</span>}
                </button>
                <div className="branch-compare">
                  <span>Branch <b>{formatEngineEval(sequence[sequence.length - 1]?.analysis?.evalWhite ?? null)}</b></span>
                  {originalReply && <span>Original <b>{formatEngineEval(originalReply.analysis?.evalWhite ?? null)}</b></span>}
                </div>
                {active && (
                  <div className="branch-actions">
                    <button type="button" onClick={() => onReset(root.id)}><Icon name="retry" size={14} /> Reset</button>
                    <button type="button" className="danger" onClick={() => onDelete(root.id)}><Icon name="trash" size={14} /> Delete</button>
                  </div>
                )}
              </div>
            </article>
          );
        })}
        {branches.length === 0 && (
          <div className="empty-branches">
            <Icon name="tree" size={28} />
            <strong>No alternatives yet</strong>
            <p>Choose any position and play a different legal move. The original game will stay untouched.</p>
          </div>
        )}
      </div>
    </section>
  );
}
