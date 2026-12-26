import { Chess, SQUARES, type Color, type Piece, type PieceSymbol, type Square } from 'chess.js';
import type { GameNode, TacticalInsight } from '../types';

export const PIECE_VALUES: Record<PieceSymbol, number> = {
  p: 1,
  n: 3,
  b: 3.15,
  r: 5,
  q: 9,
  k: 100,
};

export const PIECE_NAMES: Record<PieceSymbol, string> = {
  p: 'pawn',
  n: 'knight',
  b: 'bishop',
  r: 'rook',
  q: 'queen',
  k: 'king',
};

function opposite(color: Color): Color {
  return color === 'w' ? 'b' : 'w';
}

function coords(square: string): [number, number] {
  return [square.charCodeAt(0) - 97, Number(square[1]) - 1];
}

function squareAt(file: number, rank: number): Square | null {
  if (file < 0 || file > 7 || rank < 0 || rank > 7) return null;
  return `${String.fromCharCode(97 + file)}${rank + 1}` as Square;
}

function clearRay(chess: Chess, from: Square, to: Square): boolean {
  const [ff, fr] = coords(from);
  const [tf, tr] = coords(to);
  const df = Math.sign(tf - ff);
  const dr = Math.sign(tr - fr);
  let f = ff + df;
  let r = fr + dr;
  while (f !== tf || r !== tr) {
    const sq = squareAt(f, r);
    if (!sq || chess.get(sq)) return false;
    f += df;
    r += dr;
  }
  return true;
}

/** Geometry-only attack test for one known piece (independent of other attackers). */
export function pieceAttacks(
  chess: Chess,
  from: Square,
  to: Square,
  piece: Piece,
): boolean {
  if (from === to) return false;
  const [ff, fr] = coords(from);
  const [tf, tr] = coords(to);
  const af = Math.abs(tf - ff);
  const ar = Math.abs(tr - fr);
  switch (piece.type) {
    case 'p':
      return af === 1 && tr - fr === (piece.color === 'w' ? 1 : -1);
    case 'n':
      return (af === 1 && ar === 2) || (af === 2 && ar === 1);
    case 'b':
      return af === ar && clearRay(chess, from, to);
    case 'r':
      return (af === 0 || ar === 0) && clearRay(chess, from, to);
    case 'q':
      return (af === ar || af === 0 || ar === 0) && clearRay(chess, from, to);
    case 'k':
      return af <= 1 && ar <= 1;
  }
}

export function materialScore(fen: string, color: Color): number {
  const chess = new Chess(fen);
  let total = 0;
  for (const square of SQUARES) {
    const piece = chess.get(square);
    if (piece?.color === color && piece.type !== 'k') total += PIECE_VALUES[piece.type];
  }
  return total;
}

/**
 * Conservative sacrifice detector. It only reports a sacrifice when a
 * non-pawn piece (or a clearly unfavorable capture) is deliberately left
 * legally capturable. If an engine PV is supplied, the line can verify that
 * the opponent actually accepts it.
 */
export function isSacrificeMove(beforeFen: string, uci: string, bestPv: string[] = []): boolean {
  if (!/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(uci)) return false;
  const chess = new Chess(beforeFen);
  const from = uci.slice(0, 2) as Square;
  const to = uci.slice(2, 4) as Square;
  const moving = chess.get(from);
  if (!moving || moving.type === 'k') return false;
  let captured: Piece | undefined;
  try {
    const move = chess.move({ from, to, promotion: (uci[4] as PieceSymbol | undefined) ?? 'q' });
    if (!move) return false;
    captured = move.captured ? { type: move.captured, color: opposite(moving.color) } : undefined;
  } catch {
    return false;
  }

  const opponentCaptures = chess
    .moves({ verbose: true })
    .filter((reply) => reply.to === to && reply.isCapture());
  if (opponentCaptures.length === 0) return false;

  const unfavorableCapture = captured
    ? PIECE_VALUES[moving.type] >= PIECE_VALUES[captured.type] + 2
    : PIECE_VALUES[moving.type] >= 3;
  if (!unfavorableCapture) return false;

  if (bestPv.length > 1) {
    const reply = bestPv[1];
    const acceptedInPv = reply.slice(2, 4) === to;
    // A PV that declines the offer does not disprove a sacrifice, but a direct
    // acceptance is the strongest available engine-backed signal.
    return acceptedInPv || PIECE_VALUES[moving.type] >= 5;
  }
  return true;
}

function rayInsights(chess: Chess, from: Square, piece: Piece): TacticalInsight[] {
  if (!['b', 'r', 'q'].includes(piece.type)) return [];
  const directions: Array<[number, number]> = [];
  if (piece.type === 'b' || piece.type === 'q') directions.push([1, 1], [1, -1], [-1, 1], [-1, -1]);
  if (piece.type === 'r' || piece.type === 'q') directions.push([1, 0], [-1, 0], [0, 1], [0, -1]);

  const insights: TacticalInsight[] = [];
  const [ff, fr] = coords(from);
  directions.forEach(([df, dr]) => {
    const enemies: Array<{ square: Square; piece: Piece }> = [];
    let f = ff + df;
    let r = fr + dr;
    while (true) {
      const square = squareAt(f, r);
      if (!square) break;
      const target = chess.get(square);
      if (target) {
        if (target.color === piece.color) break;
        enemies.push({ square, piece: target });
        if (enemies.length === 2) break;
      }
      f += df;
      r += dr;
    }
    if (enemies.length < 2) return;
    const [front, behind] = enemies;
    if (behind.piece.type === 'k' && front.piece.type !== 'k') {
      insights.push({
        id: `pin-${from}-${front.square}`,
        type: 'pin',
        title: 'Absolute pin',
        description: `The ${PIECE_NAMES[front.piece.type]} on ${front.square} is pinned to the king by the ${PIECE_NAMES[piece.type]}.`,
        arrows: [{ from, to: behind.square, color: 'gold' }],
        confidence: 'verified',
      });
    } else if (
      front.piece.type === 'k' ||
      PIECE_VALUES[front.piece.type] > PIECE_VALUES[behind.piece.type] + 1
    ) {
      insights.push({
        id: `skewer-${from}-${front.square}`,
        type: 'skewer',
        title: 'Skewer',
        description: `The ${PIECE_NAMES[front.piece.type]} is attacked first, exposing the ${PIECE_NAMES[behind.piece.type]} behind it.`,
        arrows: [{ from, to: behind.square, color: 'gold' }],
        confidence: 'verified',
      });
    }
  });
  return insights;
}

function liesBetween(a: Square, b: Square, middle: Square): boolean {
  const [af, ar] = coords(a);
  const [bf, br] = coords(b);
  const [mf, mr] = coords(middle);
  const cross = (mf - af) * (br - ar) - (mr - ar) * (bf - af);
  if (cross !== 0) return false;
  return mf >= Math.min(af, bf) && mf <= Math.max(af, bf) && mr >= Math.min(ar, br) && mr <= Math.max(ar, br);
}

function legalUciMove(chess: Chess, uci: string) {
  if (!/^[a-h][1-8][a-h][1-8][qrbn]?$/.test(uci)) return null;
  try {
    return chess.move({
      from: uci.slice(0, 2) as Square,
      to: uci.slice(2, 4) as Square,
      promotion: (uci[4] as PieceSymbol | undefined) ?? 'q',
    });
  } catch {
    return null;
  }
}

/** Detect only patterns that can be verified from legal move geometry / engine data. */
export function detectTactics(node: GameNode, parent: GameNode | null): TacticalInsight[] {
  if (!node.uci || !parent) return [];
  const from = node.uci.slice(0, 2) as Square;
  const to = node.uci.slice(2, 4) as Square;
  const before = new Chess(parent.fen);
  const prePosition = new Chess(parent.fen);
  const moving = before.get(from);
  if (!moving) return [];

  let played;
  try {
    played = before.move({ from, to, promotion: (node.uci[4] as PieceSymbol | undefined) ?? 'q' });
  } catch {
    return [];
  }
  if (!played) return [];
  const after = before;
  const movedPiece = after.get(to);
  if (!movedPiece) return [];
  const enemy = opposite(moving.color);
  const insights: TacticalInsight[] = [];

  if (played.isCapture()) {
    insights.push({
      id: `capture-${node.id}`,
      type: 'capture',
      title: 'Material contact',
      description: `${PIECE_NAMES[moving.type][0].toUpperCase()}${PIECE_NAMES[moving.type].slice(1)} captures ${played.captured ? `a ${PIECE_NAMES[played.captured]}` : 'material'} on ${to}.`,
      arrows: [{ from, to, color: 'green' }],
      confidence: 'verified',
    });
  }

  const enemyKing = after.findPiece({ type: 'k', color: enemy })[0];
  if (after.isCheck() && enemyKing) {
    const checkers = after.attackers(enemyKing, moving.color);
    if (checkers.length >= 2) {
      insights.push({
        id: `double-check-${node.id}`,
        type: 'double-check',
        title: 'Double check',
        description: `Two pieces attack the king on ${enemyKing}; the king must answer the check.`,
        arrows: checkers.slice(0, 2).map((square) => ({ from: square, to: enemyKing, color: 'red' as const })),
        confidence: 'verified',
      });
    } else if (!checkers.includes(to)) {
      insights.push({
        id: `discovered-check-${node.id}`,
        type: 'discovered-check',
        title: 'Discovered check',
        description: `Moving from ${from} opened a line to the king on ${enemyKing}.`,
        arrows: checkers.map((square) => ({ from: square, to: enemyKing, color: 'red' as const })),
        confidence: 'verified',
      });
    } else {
      insights.push({
        id: `check-${node.id}`,
        type: 'check',
        title: 'Check',
        description: `The ${PIECE_NAMES[movedPiece.type]} on ${to} directly checks the king.`,
        arrows: [{ from: to, to: enemyKing, color: 'red' }],
        confidence: 'verified',
      });
    }
  }

  // Fork: the moved piece itself must attack at least two valuable targets.
  const forkTargets = SQUARES.filter((square) => {
    const target = after.get(square);
    return target?.color === enemy && PIECE_VALUES[target.type] >= 3 && pieceAttacks(after, to, square, movedPiece);
  });
  if (forkTargets.length >= 2) {
    insights.push({
      id: `fork-${node.id}`,
      type: 'fork',
      title: `${PIECE_NAMES[movedPiece.type][0].toUpperCase()}${PIECE_NAMES[movedPiece.type].slice(1)} fork`,
      description: `From ${to}, this ${PIECE_NAMES[movedPiece.type]} attacks ${forkTargets.slice(0, 3).join(' and ')} at the same time.`,
      arrows: forkTargets.slice(0, 3).map((square) => ({ from: to, to: square, color: 'gold' as const })),
      confidence: 'verified',
    });
  }

  insights.push(...rayInsights(after, to, movedPiece));

  // Discovered attack: moving from `from` must reveal a new slider attack on a
  // valuable non-king target. This compares the exact before/after attackers.
  const discoveredTarget = SQUARES.find((square) => {
    const target = after.get(square);
    if (!target || target.color !== enemy || target.type === 'k' || PIECE_VALUES[target.type] < 3) return false;
    const oldAttackers = new Set(prePosition.attackers(square, moving.color));
    return after.attackers(square, moving.color).some((attackerSquare) => {
      if (attackerSquare === to || oldAttackers.has(attackerSquare)) return false;
      const attacker = after.get(attackerSquare);
      return Boolean(attacker && ['b', 'r', 'q'].includes(attacker.type) && liesBetween(attackerSquare, square, from));
    });
  });
  if (discoveredTarget) {
    const attacker = after.attackers(discoveredTarget, moving.color).find((square) => square !== to && !prePosition.attackers(discoveredTarget, moving.color).includes(square));
    if (attacker) {
      insights.push({
        id: `discovered-attack-${node.id}`,
        type: 'discovered-attack',
        title: 'Discovered attack',
        description: `Leaving ${from} opens a new line from ${attacker} to the ${PIECE_NAMES[after.get(discoveredTarget)!.type]} on ${discoveredTarget}.`,
        arrows: [{ from: attacker, to: discoveredTarget, color: 'gold' }],
        confidence: 'verified',
      });
    }
  }

  // Removing the defender: a captured unit must have directly defended a
  // surviving valuable piece which is now attacked and has no direct defender.
  const capturedDefender = played.isCapture() ? prePosition.get(to) : undefined;
  if (capturedDefender && capturedDefender.color === enemy) {
    const exposed = SQUARES.find((square) => {
      const targetBefore = prePosition.get(square);
      const targetAfter = after.get(square);
      return Boolean(
        targetBefore && targetAfter &&
        targetBefore.color === enemy && targetBefore.type !== 'k' &&
        PIECE_VALUES[targetBefore.type] >= 3 &&
        pieceAttacks(prePosition, to, square, capturedDefender) &&
        after.attackers(square, moving.color).length > 0 &&
        after.attackers(square, enemy).length === 0
      );
    });
    if (exposed) {
      insights.push({
        id: `remove-defender-${node.id}`,
        type: 'removing-defender',
        title: 'Removing the defender',
        description: `Capturing on ${to} removes the defender of the ${PIECE_NAMES[after.get(exposed)!.type]} on ${exposed}.`,
        arrows: [{ from, to, color: 'gold' }, { from: to, to: exposed, color: 'red' }],
        confidence: 'verified',
      });
    }
  }

  // Overload: an enemy unit attacked by the moved piece must be the direct
  // defender of at least two other attacked valuable units.
  const overloaded = SQUARES.find((square) => {
    const defender = after.get(square);
    if (!defender || defender.color !== enemy || defender.type === 'k' || !pieceAttacks(after, to, square, movedPiece)) return false;
    const duties = SQUARES.filter((targetSquare) => {
      const target = after.get(targetSquare);
      return target?.color === enemy && target.type !== 'k' && PIECE_VALUES[target.type] >= 3 &&
        pieceAttacks(after, square, targetSquare, defender) && after.attackers(targetSquare, moving.color).length > 0;
    });
    return duties.length >= 2;
  });
  if (overloaded) {
    insights.push({
      id: `overload-${node.id}`,
      type: 'overload',
      title: 'Overloaded defender',
      description: `The ${PIECE_NAMES[after.get(overloaded)!.type]} on ${overloaded} is attacked while carrying at least two defensive duties.`,
      arrows: [{ from: to, to: overloaded, color: 'gold' }],
      confidence: 'verified',
    });
  }

  // Trapped piece: only report when the opponent is not in check, the attacked
  // major/minor piece has no legal move, and it is genuinely the side to move.
  if (!after.isCheck()) {
    const trapped = SQUARES.find((square) => {
      const target = after.get(square);
      if (!target || target.color !== enemy || target.type === 'p' || target.type === 'k') return false;
      if (after.attackers(square, moving.color).length === 0) return false;
      return after.moves({ square, verbose: true }).length === 0;
    });
    if (trapped) {
      insights.push({
        id: `trapped-${node.id}`,
        type: 'trapped-piece',
        title: 'Trapped piece',
        description: `The attacked ${PIECE_NAMES[after.get(trapped)!.type]} on ${trapped} has no legal move.`,
        arrows: after.attackers(trapped, moving.color).slice(0, 2).map((square) => ({ from: square, to: trapped, color: 'red' as const })),
        confidence: 'verified',
      });
    }
  }

  // Zwischenzug: a legal recapture existed after the previous capture, but the
  // player inserted a different forcing check/capture first.
  if (parent.uci && (played.san.includes('+') || played.isCapture())) {
    const previousTarget = parent.uci.slice(2, 4) as Square;
    const legalRecapture = prePosition.moves({ verbose: true }).some((candidate) => candidate.to === previousTarget && candidate.isCapture());
    if (legalRecapture && to !== previousTarget) {
      insights.push({
        id: `zwischenzug-${node.id}`,
        type: 'zwischenzug',
        title: 'Zwischenzug',
        description: `Instead of the available recapture on ${previousTarget}, ${node.san} inserts a forcing move first.`,
        arrows: [{ from, to, color: 'gold' }],
        confidence: 'verified',
      });
    }
  }

  if (after.isCheckmate() && enemyKing && enemyKing[1] === (enemy === 'w' ? '1' : '8') && (movedPiece.type === 'r' || movedPiece.type === 'q')) {
    insights.push({
      id: `back-rank-${node.id}`,
      type: 'back-rank',
      title: 'Back-rank mate',
      description: `The ${PIECE_NAMES[movedPiece.type]} delivers mate to the king on its back rank.`,
      arrows: [{ from: to, to: enemyKing, color: 'red' }],
      confidence: 'verified',
    });
  }

  // A target attacked by the moved piece with no same-color defender is hanging.
  const hanging = SQUARES.filter((square) => {
    const target = after.get(square);
    if (!target || target.color !== enemy || target.type === 'k') return false;
    if (!pieceAttacks(after, to, square, movedPiece)) return false;
    return after.attackers(square, enemy).length === 0;
  }).sort((a, b) => PIECE_VALUES[after.get(b)!.type] - PIECE_VALUES[after.get(a)!.type]);
  if (hanging[0]) {
    const target = after.get(hanging[0])!;
    insights.push({
      id: `hanging-${node.id}-${hanging[0]}`,
      type: 'hanging-piece',
      title: 'Hanging piece',
      description: `The ${PIECE_NAMES[target.type]} on ${hanging[0]} is attacked and has no direct defender.`,
      arrows: [{ from: to, to: hanging[0], color: 'red' }],
      confidence: 'verified',
    });
  }

  const parentPv = parent.analysis?.best?.pv ?? [];
  const sacrifice = isSacrificeMove(parent.fen, node.uci, parentPv);
  if (sacrifice) {
    insights.push({
      id: `sacrifice-${node.id}`,
      type: 'sacrifice',
      title: 'Candidate sacrifice',
      description: `The ${PIECE_NAMES[moving.type]} is deliberately left capturable; Stockfish's evaluation determines whether the compensation is sound.`,
      arrows: [{ from, to, color: 'gold' }],
      confidence: 'engine-backed',
    });
  }

  // Engine-backed decoy/deflection patterns require the played move to be the
  // PV move and a concrete forcing follow-up after the opponent's response.
  if (parentPv[0] === node.uci && parentPv[1] && parentPv[2]) {
    const lineBoard = new Chess(node.fen);
    const defenderFrom = parentPv[1].slice(0, 2) as Square;
    const defender = lineBoard.get(defenderFrom);
    const defendedTargets = defender
      ? SQUARES.filter((square) => {
          const target = lineBoard.get(square);
          return target?.color === defender.color && target.type !== 'k' && PIECE_VALUES[target.type] >= 3 && pieceAttacks(lineBoard, defenderFrom, square, defender);
        })
      : [];
    const response = legalUciMove(lineBoard, parentPv[1]);
    const followUp = response ? legalUciMove(lineBoard, parentPv[2]) : null;
    if (response && followUp) {
      const followTarget = parentPv[2].slice(2, 4) as Square;
      if (defendedTargets.includes(followTarget) && followUp.isCapture()) {
        insights.push({
          id: `deflection-${node.id}`,
          type: 'deflection',
          title: 'Deflection',
          description: `Stockfish’s main line draws the defender from ${defenderFrom} away, allowing ${followUp.san} on ${followTarget}.`,
          arrows: [{ from: defenderFrom, to: response.to, color: 'gold' }, { from: followUp.from, to: followTarget, color: 'red' }],
          confidence: 'engine-backed',
        });
      }
      if (sacrifice && response.isCapture() && response.to === to && (followUp.san.includes('+') || followUp.san.includes('#') || (followUp.captured && PIECE_VALUES[followUp.captured] >= 5))) {
        insights.push({
          id: `decoy-${node.id}`,
          type: 'decoy',
          title: 'Decoy sequence',
          description: `The engine line accepts the offer on ${to}, placing the capturing piece where ${followUp.san} becomes forcing.`,
          arrows: [{ from: response.from, to: response.to, color: 'gold' }, { from: followUp.from, to: followUp.to, color: 'red' }],
          confidence: 'engine-backed',
        });
      }
    }
  }

  const evalAfter = node.analysis?.evalWhite;
  if (evalAfter?.mate !== null && evalAfter?.mate !== undefined) {
    const matingColor: Color = evalAfter.mate > 0 ? 'w' : 'b';
    if (matingColor === moving.color) {
      insights.push({
        id: `mate-${node.id}`,
        type: 'forced-mate',
        title: 'Forced mating line',
        description: `Stockfish verifies a forced mate in ${Math.abs(evalAfter.mate)} from this position.`,
        arrows: parent.analysis?.best?.pv[0]
          ? [{ from: parent.analysis.best.pv[0].slice(0, 2), to: parent.analysis.best.pv[0].slice(2, 4), color: 'red' }]
          : [],
        confidence: 'engine-backed',
      });
    }
  }

  // Promotion threat: a pawn has reached the penultimate rank and its forward
  // promotion square is physically clear. We do not claim it is forced.
  const advancedPawns = after.findPiece({ type: 'p', color: moving.color }).filter((square) =>
    moving.color === 'w' ? square[1] === '7' : square[1] === '2',
  );
  advancedPawns.forEach((pawnSquare) => {
    const [file, rank] = coords(pawnSquare);
    const promotionSquare = squareAt(file, rank + (moving.color === 'w' ? 1 : -1));
    if (promotionSquare && !after.get(promotionSquare)) {
      insights.push({
        id: `promotion-${node.id}-${pawnSquare}`,
        type: 'promotion-threat',
        title: 'Promotion threat',
        description: `The pawn on ${pawnSquare} is one clear step from promotion.`,
        arrows: [{ from: pawnSquare, to: promotionSquare, color: 'gold' }],
        confidence: 'verified',
      });
    }
  });

  // De-duplicate related check labels and cap the panel to useful signals.
  const seen = new Set<string>();
  return insights.filter((insight) => {
    const key = `${insight.type}:${insight.description}`;
    if (seen.has(key)) return false;
    seen.add(key);
    return true;
  }).slice(0, 7);
}
