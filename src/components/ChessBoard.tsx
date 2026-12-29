import { useEffect, useId, useMemo, useRef, useState } from 'react';
import { Chess, type Color, type Move, type PieceSymbol, type Square } from 'chess.js';
import type { BoardSettings } from '../types';

export interface BoardArrow {
  from: string;
  to: string;
  color?: 'green' | 'red' | 'gold' | 'blue';
}

interface ChessBoardProps {
  fen: string;
  settings: BoardSettings;
  lastMove?: string | null;
  arrows?: BoardArrow[];
  hintSquares?: string[];
  disabled?: boolean;
  onMove?: (from: string, to: string, promotion: PieceSymbol) => void;
  onSwipe?: (direction: 'previous' | 'next') => void;
}

const PIECE_GLYPHS: Record<PieceSymbol, string> = {
  k: '♚', q: '♛', r: '♜', b: '♝', n: '♞', p: '♟',
};

const PIECE_LABELS: Record<PieceSymbol, string> = {
  k: 'king', q: 'queen', r: 'rook', b: 'bishop', n: 'knight', p: 'pawn',
};

const files = ['a', 'b', 'c', 'd', 'e', 'f', 'g', 'h'];
const ranks = ['8', '7', '6', '5', '4', '3', '2', '1'];

function squareList(orientation: 'w' | 'b'): Square[] {
  const orientedFiles = orientation === 'w' ? files : [...files].reverse();
  const orientedRanks = orientation === 'w' ? ranks : [...ranks].reverse();
  return orientedRanks.flatMap((rank) => orientedFiles.map((file) => `${file}${rank}` as Square));
}

function centerFor(square: string, orientation: 'w' | 'b'): [number, number] {
  const file = square.charCodeAt(0) - 97;
  const rank = Number(square[1]) - 1;
  const column = orientation === 'w' ? file : 7 - file;
  const row = orientation === 'w' ? 7 - rank : rank;
  return [((column + 0.5) / 8) * 100, ((row + 0.5) / 8) * 100];
}

interface PendingPromotion { from: Square; to: Square; color: Color; choices: PieceSymbol[]; }

export function ChessBoard({
  fen,
  settings,
  lastMove,
  arrows = [],
  hintSquares = [],
  disabled = false,
  onMove,
  onSwipe,
}: ChessBoardProps) {
  const chess = useMemo(() => {
    try { return new Chess(fen); } catch { return new Chess(); }
  }, [fen]);
  const [selected, setSelected] = useState<Square | null>(null);
  const [dragFrom, setDragFrom] = useState<Square | null>(null);
  const [promotion, setPromotion] = useState<PendingPromotion | null>(null);
  const touchStart = useRef<{ x: number; y: number; piece: boolean } | null>(null);
  const markerPrefix = useId().replace(/:/g, '');
  const squares = useMemo(() => squareList(settings.orientation), [settings.orientation]);

  useEffect(() => {
    setSelected(null);
    setPromotion(null);
  }, [fen]);

  const legalMoves = useMemo<Move[]>(() => {
    if (!selected) return [];
    try { return chess.moves({ square: selected, verbose: true }); } catch { return []; }
  }, [chess, selected]);
  const legalTargets = useMemo(() => new Set(legalMoves.map((move) => move.to)), [legalMoves]);

  const checkSquare = useMemo(() => {
    if (!chess.isCheck()) return null;
    return chess.findPiece({ type: 'k', color: chess.turn() })[0] ?? null;
  }, [chess]);

  const requestMove = (from: Square, to: Square) => {
    if (disabled || !onMove) return;
    let moves: Move[] = [];
    try { moves = chess.moves({ square: from, verbose: true }).filter((move) => move.to === to); } catch { return; }
    if (!moves.length) return;
    const promotions = [...new Set(moves.map((move) => move.promotion).filter(Boolean))] as PieceSymbol[];
    if (promotions.length > 1) {
      setPromotion({ from, to, color: chess.turn(), choices: promotions });
      return;
    }
    onMove(from, to, promotions[0] ?? 'q');
    setSelected(null);
  };

  const clickSquare = (square: Square) => {
    if (disabled) return;
    const piece = chess.get(square);
    if (selected && legalTargets.has(square)) {
      requestMove(selected, square);
      return;
    }
    if (piece?.color === chess.turn()) setSelected(square);
    else setSelected(null);
  };

  const lastFrom = lastMove?.slice(0, 2);
  const lastTo = lastMove?.slice(2, 4);

  return (
    <div
      className={`chess-board board-theme-${settings.theme}`}
      role="grid"
      aria-label={`Chessboard, ${settings.orientation === 'w' ? 'White' : 'Black'} orientation`}
      style={{ '--piece-speed': `${settings.animationMs}ms` } as React.CSSProperties}
      onTouchStart={(event) => {
        const touch = event.changedTouches[0];
        touchStart.current = {
          x: touch.clientX,
          y: touch.clientY,
          piece: Boolean((event.target as HTMLElement).closest('.chess-piece')),
        };
      }}
      onTouchEnd={(event) => {
        const start = touchStart.current;
        touchStart.current = null;
        if (!start || start.piece || selected) return;
        const touch = event.changedTouches[0];
        const dx = touch.clientX - start.x;
        const dy = touch.clientY - start.y;
        if (Math.abs(dx) > 55 && Math.abs(dx) > Math.abs(dy) * 1.4) onSwipe?.(dx < 0 ? 'next' : 'previous');
      }}
    >
      {squares.map((square, index) => {
        const fileIndex = square.charCodeAt(0) - 97;
        const rankIndex = Number(square[1]) - 1;
        const dark = (fileIndex + rankIndex) % 2 === 0;
        const piece = chess.get(square);
        const isSelected = selected === square;
        const isLegal = legalTargets.has(square);
        const showFile = index >= 56;
        const showRank = index % 8 === 0;
        return (
          <button
            type="button"
            role="gridcell"
            aria-label={`${square}${piece ? `, ${piece.color === 'w' ? 'White' : 'Black'} ${PIECE_LABELS[piece.type]}` : ''}`}
            key={square}
            data-square={square}
            className={[
              'board-square', dark ? 'dark' : 'light',
              isSelected ? 'selected' : '',
              settings.showLastMove && (square === lastFrom || square === lastTo) ? 'last-move' : '',
              square === checkSquare ? 'in-check' : '',
              hintSquares.includes(square) ? 'hint-square' : '',
            ].filter(Boolean).join(' ')}
            onClick={() => clickSquare(square)}
            onDragOver={(event) => { if (dragFrom) event.preventDefault(); }}
            onDrop={(event) => {
              event.preventDefault();
              const from = (event.dataTransfer.getData('text/plain') || dragFrom) as Square;
              if (from) requestMove(from, square);
              setDragFrom(null);
            }}
          >
            {settings.showCoordinates && showFile && <span className="coord coord-file">{square[0]}</span>}
            {settings.showCoordinates && showRank && <span className="coord coord-rank">{square[1]}</span>}
            {settings.showLegalMoves && isLegal && <span className={piece ? 'legal-ring' : 'legal-dot'} />}
            {piece && (
              <span
                className={`chess-piece piece-${piece.color} piece-set-${settings.pieceSet}`}
                draggable={!disabled && piece.color === chess.turn()}
                onDragStart={(event) => {
                  event.stopPropagation();
                  setSelected(square);
                  setDragFrom(square);
                  event.dataTransfer.effectAllowed = 'move';
                  event.dataTransfer.setData('text/plain', square);
                }}
                onDragEnd={() => setDragFrom(null)}
              >
                <svg viewBox="0 0 100 100" aria-hidden="true">
                  <text x="50" y="76" textAnchor="middle">{PIECE_GLYPHS[piece.type]}</text>
                </svg>
              </span>
            )}
          </button>
        );
      })}

      {settings.showArrows && arrows.length > 0 && (
        <svg className="board-arrows" viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
          <defs>
            {(['green', 'red', 'gold', 'blue'] as const).map((color) => (
              <marker key={color} id={`${markerPrefix}-${color}`} markerWidth="7" markerHeight="7" viewBox="0 0 7 7" refX="5.2" refY="3.5" orient="auto" markerUnits="userSpaceOnUse">
                <path d="M0 0 L7 3.5 L0 7 z" className={`arrow-${color}`} />
              </marker>
            ))}
          </defs>
          {arrows.map((arrow, index) => {
            const [x1, y1] = centerFor(arrow.from, settings.orientation);
            const [x2, y2] = centerFor(arrow.to, settings.orientation);
            const color = arrow.color ?? 'green';
            return <line key={`${arrow.from}-${arrow.to}-${index}`} x1={x1} y1={y1} x2={x2} y2={y2} className={`board-arrow arrow-${color}`} markerEnd={`url(#${markerPrefix}-${color})`} />;
          })}
        </svg>
      )}

      {promotion && (
        <div className="promotion-picker" role="dialog" aria-label="Choose promotion piece">
          <div className="promotion-card">
            <span>Promote to</span>
            <div>
              {promotion.choices.map((choice) => (
                <button key={choice} type="button" onClick={() => {
                  onMove?.(promotion.from, promotion.to, choice);
                  setPromotion(null);
                  setSelected(null);
                }} aria-label={`Promote to ${PIECE_LABELS[choice]}`}>
                  <svg viewBox="0 0 100 100"><text x="50" y="76" textAnchor="middle">{PIECE_GLYPHS[choice]}</text></svg>
                </button>
              ))}
            </div>
            <button type="button" className="promotion-cancel" onClick={() => setPromotion(null)}>Cancel</button>
          </div>
        </div>
      )}
    </div>
  );
}
