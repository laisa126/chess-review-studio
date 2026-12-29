import { Chess, SQUARES, type Color, type Square } from 'chess.js';
import type { AiCoachSettings, GameInsights, GameNode, GameRecord, PlayerPattern, TurningPoint } from '../types';
import { expectedScoreWhite } from './classification';
import { detectTactics, PIECE_NAMES, PIECE_VALUES } from './tactics';
import { pvToSan } from './gameModel';

export type { AiCoachSettings };

function opposite(color: Color): Color {
  return color === 'w' ? 'b' : 'w';
}

function sideName(color: Color): string {
  return color === 'w' ? 'White' : 'Black';
}

const HOME_MINOR_SQUARES: Record<Color, string[]> = {
  w: ['b1', 'g1', 'c1', 'f1'],
  b: ['b8', 'g8', 'c8', 'f8'],
};

export interface PositionThemes {
  material: Record<Color, number>;
  materialBalance: number;
  /** Minor pieces (knights+bishops) off their home squares, 0..4 per side. */
  developed: Record<Color, number>;
  castled: Record<Color, boolean>;
  /** Pawns directly in front of the king, 0..3. */
  pawnShield: Record<Color, number>;
  /** Own pawns standing on central squares (d4/e4/d5/e5). */
  centerPawns: Record<Color, number>;
  /** Non-king pieces attacked with no direct defender, most valuable first. */
  hanging: Record<Color, Square[]>;
}

export function analyzePositionThemes(fen: string): PositionThemes {
  const chess = new Chess(fen);
  const material: Record<Color, number> = { w: 0, b: 0 };
  const developed: Record<Color, number> = { w: 0, b: 0 };
  const castled: Record<Color, boolean> = { w: false, b: false };
  const pawnShield: Record<Color, number> = { w: 0, b: 0 };
  const centerPawns: Record<Color, number> = { w: 0, b: 0 };
  const hanging: Record<Color, Square[]> = { w: [], b: [] };

  for (const square of SQUARES) {
    const piece = chess.get(square);
    if (!piece) continue;
    const enemy = opposite(piece.color);
    if (piece.type !== 'k') {
      material[piece.color] += PIECE_VALUES[piece.type];
      if ((piece.type === 'n' || piece.type === 'b') && !HOME_MINOR_SQUARES[piece.color].includes(square)) {
        developed[piece.color] += 1;
      }
      if (piece.type === 'p' && ['d4', 'e4', 'd5', 'e5'].includes(square)) {
        centerPawns[piece.color] += 1;
      }
      if (chess.attackers(square, enemy).length > 0 && chess.attackers(square, piece.color).length === 0) {
        hanging[piece.color].push(square);
      }
    } else {
      castled[piece.color] = square === 'g1' || square === 'c1' || square === 'g8' || square === 'c8';
      const file = square.charCodeAt(0) - 97;
      const rank = Number(square[1]) - 1;
      const forward = piece.color === 'w' ? 1 : -1;
      for (let df = -1; df <= 1; df += 1) {
        const shieldSquare = `${String.fromCharCode(97 + file + df)}${rank + 1 + forward}` as Square;
        const shield = chess.get(shieldSquare);
        if (shield?.type === 'p' && shield.color === piece.color) pawnShield[piece.color] += 1;
      }
    }
  }

  const byValue = (a: Square, b: Square) => {
    const pa = chess.get(a);
    const pb = chess.get(b);
    return (pb ? PIECE_VALUES[pb.type] : 0) - (pa ? PIECE_VALUES[pa.type] : 0);
  };
  hanging.w.sort(byValue);
  hanging.b.sort(byValue);

  return {
    material,
    materialBalance: Math.round((material.w - material.b) * 10) / 10,
    developed,
    castled,
    pawnShield,
    centerPawns,
    hanging,
  };
}

export interface MoveDeepDive {
  chips: string[];
  plan: string;
  checklist: string[];
  followUps: string[];
}

function formatMaterial(balance: number): string {
  if (Math.abs(balance) < 0.5) return 'Material level';
  const rounded = Math.round(Math.abs(balance) * 2) / 2;
  return `${balance > 0 ? 'White' : 'Black'} +${rounded.toFixed(1).replace(/\.0$/, '')} material`;
}

export function moveDeepDive(game: GameRecord, nodeId: string): MoveDeepDive {
  const node = game.nodes[nodeId];
  const parent = node?.parentId ? game.nodes[node.parentId] : null;
  const empty: MoveDeepDive = {
    chips: [],
    plan: 'Analyze the position to receive an engine-guided plan.',
    checklist: [],
    followUps: ['How did the whole game go?'],
  };
  if (!node || !parent || !node.uci) return empty;

  const mover = node.color;
  const opponent = opposite(mover);
  const after = analyzePositionThemes(node.fen);
  const before = analyzePositionThemes(parent.fen);
  const ply = game.originalNodeIds.indexOf(nodeId);

  const chips: string[] = [formatMaterial(after.materialBalance)];
  if (after.castled[mover]) chips.push(`${sideName(mover)} castled`);
  if (!after.castled[opponent] && ply > 12) chips.push(`${sideName(opponent)} king still central`);
  if (ply >= 0 && ply < 30) chips.push(`Development ${after.developed[mover]}–${after.developed[opponent]}`);
  if (after.centerPawns[mover] > after.centerPawns[opponent]) chips.push(`${sideName(mover)} owns the center`);
  if (after.pawnShield[mover] === 0 && after.castled[mover]) chips.push(`${sideName(mover)} king exposed`);
  const hangingSelf = after.hanging[mover][0];
  if (hangingSelf) {
    const piece = new Chess(node.fen).get(hangingSelf);
    chips.push(piece ? `${PIECE_NAMES[piece.type]} on ${hangingSelf} hangs` : `Piece on ${hangingSelf} hangs`);
  }

  const bestSanList = pvToSan(parent.fen, parent.analysis?.best?.pv ?? [], 6);
  const bestSan = bestSanList[0] ?? null;
  const responseSan = pvToSan(node.fen, node.analysis?.best?.pv ?? [], 6);
  const moverExpected = mover === 'w'
    ? expectedScoreWhite(node.analysis?.evalWhite ?? null)
    : 1 - expectedScoreWhite(node.analysis?.evalWhite ?? null);
  const mateForMover = node.analysis?.evalWhite?.mate;
  const matingNow = mateForMover !== null && mateForMover !== undefined && (mover === 'w' ? mateForMover > 0 : mateForMover < 0);

  let plan: string;
  if (matingNow) {
    plan = `This is a forced mate — the finish runs through ${responseSan.slice(0, 4).join(' ') || 'the engine line'}. Convert it move by move; don't rush.`;
  } else if (moverExpected >= 0.72) {
    plan = after.materialBalance * (mover === 'w' ? 1 : -1) > 0.5 && after.material[mover] >= 6
      ? 'You are winning — trade pieces (not pawns) into a clean endgame and convert the extra material step by step.'
      : 'You are better — keep the pressure simple: improve your worst piece, create a second weakness, and avoid giving counterplay.';
  } else if (moverExpected <= 0.3) {
    plan = `The position needs care: first solve the concrete problems (${responseSan[0] ? `expect ${responseSan[0]}` : 'meet the threats'}), then improve your worst piece.`;
  } else if (!after.castled[opponent] && after.castled[mover] && ply > 10) {
    plan = 'The enemy king is still in the center — open files and diagonals toward it while your own king is safe. Tactics against the king come first.';
  } else if (!after.castled[mover] && ply > 14) {
    plan = 'Your king is still central, so mating attacks against you matter. Castle (or walk the king over) before starting anything ambitious.';
  } else if (bestSan) {
    plan = `The engine's route starts ${bestSanList.slice(0, 4).join(' ')}. Follow the ideas — develop, centralize, then strike where you are stronger.`;
  } else {
    plan = 'No engine plan is stored for this position yet — analyze it to reveal the concrete route.';
  }

  const checklist: string[] = [];
  if (hangingSelf) {
    const piece = new Chess(node.fen).get(hangingSelf);
    const wasHanging = before.hanging[mover].includes(hangingSelf);
    checklist.push(piece
      ? `Your ${PIECE_NAMES[piece.type]} on ${hangingSelf} is attacked and undefended${wasHanging ? '' : ' — this move left it en prise'}.`
      : `A piece on ${hangingSelf} is attacked and undefended.`);
  }
  const opponentMateThreat = node.analysis?.evalWhite?.mate !== null
    && node.analysis?.evalWhite?.mate !== undefined
    && ((mover === 'w' && (node.analysis?.evalWhite?.mate ?? 0) < 0) || (mover === 'b' && (node.analysis?.evalWhite?.mate ?? 0) > 0));
  if (opponentMateThreat) checklist.push('The opponent has a forced mating threat — checks, blocks and captures that slow it come first.');
  if (responseSan[0]?.includes('+')) checklist.push(`Expect ${responseSan[0]} with check — decide your answer now.`);
  if (['inaccuracy', 'mistake', 'miss', 'blunder'].includes(node.classification)) {
    checklist.push(`Before quiet moves, scan checks, captures and threats${bestSan ? ` — here ${bestSan} was the move to calculate` : ''}.`);
  } else if (!after.castled[mover] && ply > 18) {
    checklist.push('King safety check: your king is still in the center while enemy pieces are developed.');
  }

  const followUps: string[] = [];
  if (['inaccuracy', 'mistake', 'miss', 'blunder'].includes(node.classification)) {
    followUps.push('Why was this a mistake?', 'What was the threat?');
    if (bestSan && bestSan !== node.san) followUps.push(`Why not ${bestSan}?`);
  } else {
    followUps.push('What happens next?', 'What is the plan here?');
  }
  followUps.push('How did the whole game go?');

  return { chips: chips.slice(0, 4), plan, checklist: checklist.slice(0, 3), followUps: followUps.slice(0, 4) };
}

const ERROR_CLASSIFICATIONS = ['inaccuracy', 'mistake', 'miss', 'blunder'];
const GOOD_CLASSIFICATIONS = ['brilliant', 'great', 'best', 'excellent'];

const PATTERN_LABELS: Record<string, string> = {
  hanging: 'Leaves pieces hanging',
  missedCapture: 'Misses winning captures',
  missedCheck: 'Misses checking opportunities',
  tacticalBlindness: 'Overlooks opponent tactics',
  missedTactics: 'Misses forced tactics or mates',
};

function errorCauses(game: GameRecord, node: GameNode): string[] {
  const parent = node.parentId ? game.nodes[node.parentId] : null;
  if (!parent || !node.uci) return [];
  const causes = new Set<string>();
  const before = analyzePositionThemes(parent.fen);
  const afterMove = analyzePositionThemes(node.fen);
  const newlyHanging = afterMove.hanging[node.color].some(
    (square) => {
      const piece = new Chess(node.fen).get(square);
      return piece && PIECE_VALUES[piece.type] >= 3 && !before.hanging[node.color].includes(square);
    },
  );
  if (newlyHanging) causes.add('hanging');

  const bestUci = parent.analysis?.best?.pv[0];
  const tactics = detectTactics(node, parent);
  const playedCapture = tactics.some((item) => item.type === 'capture');
  if (bestUci && bestUci !== node.uci) {
    const bestTactics = detectTactics({ ...parent, uci: bestUci, san: null, fen: node.fen, id: `${node.id}-best` }, parent);
    if (bestTactics.some((item) => item.type === 'capture') && !playedCapture) causes.add('missedCapture');
    if (bestTactics.some((item) => ['check', 'double-check', 'discovered-check'].includes(item.type)) && !tactics.some((item) => item.description.includes('check'))) {
      causes.add('missedCheck');
    }
  }
  if (node.classification === 'miss') causes.add('missedTactics');

  const grandparent = parent.parentId ? game.nodes[parent.parentId] : null;
  if (grandparent && parent.uci) {
    const opponentTactics = detectTactics(parent, grandparent).filter((item) => item.type !== 'capture');
    if (opponentTactics.length > 0 && ERROR_CLASSIFICATIONS.includes(node.classification)) {
      causes.add('tacticalBlindness');
    }
  }
  return [...causes];
}

export function computeGameInsights(game: GameRecord): GameInsights {
  const mainline = game.originalNodeIds
    .map((id, ply) => ({ node: game.nodes[id], ply }))
    .filter((entry): entry is { node: GameNode; ply: number } => Boolean(entry.node) && entry.ply > 0);

  const analyzed = mainline.filter((entry) => entry.node.analysisBefore?.evalWhite != null || entry.node.analysis?.evalWhite != null);
  if (analyzed.length === 0) {
    return {
      turningPoints: [],
      openingExitPly: null,
      decisivePly: null,
      patterns: [],
      bestStreak: { color: null, length: 0, endPly: null },
      story: 'Run a full engine review to unlock the story of this game — turning points, recurring patterns and a personal training focus.',
    };
  }

  const swings: TurningPoint[] = [];
  let decisivePly: number | null = null;
  for (const { node, ply } of mainline) {
    const parent = node.parentId ? game.nodes[node.parentId] : null;
    if (!parent) continue;
    const beforeExpected = expectedScoreWhite(node.analysisBefore?.evalWhite ?? parent.analysis?.evalWhite ?? null);
    const afterExpected = expectedScoreWhite(node.analysis?.evalWhite ?? null);
    const moverSwing = node.color === 'w' ? afterExpected - beforeExpected : beforeExpected - afterExpected;
    if (node.san) {
      swings.push({
        ply,
        nodeId: node.id,
        san: node.san,
        color: node.color,
        swing: moverSwing,
        description: `${node.moveNumber}${node.color === 'w' ? '.' : '…'} ${node.san} swung the expected score by ${Math.abs(Math.round(moverSwing * 100))} points ${moverSwing > 0 ? `in ${sideName(node.color)}'s favour` : `against ${sideName(node.color)}`}.`,
      });
    }
    if (decisivePly === null && (afterExpected >= 0.85 || afterExpected <= 0.15)) {
      decisivePly = ply;
    }
  }
  const bySwingDesc = (a: TurningPoint, b: TurningPoint) => Math.abs(b.swing) - Math.abs(a.swing);
  const strongSwings = swings.filter((point) => Math.abs(point.swing) >= 0.2);
  let turningPoints = [...strongSwings].sort(bySwingDesc).slice(0, 6).sort((a, b) => a.ply - b.ply);
  if (turningPoints.length === 0 && swings.length > 0) {
    // Short or one-sided games may have no single huge swing; still surface
    // the biggest one so the story has a concrete hinge.
    const biggest = [...swings].sort(bySwingDesc)[0];
    if (Math.abs(biggest.swing) >= 0.12) turningPoints = [biggest];
  }

  let openingExitPly: number | null = null;
  for (const { node, ply } of mainline) {
    if (node.classification === 'book') openingExitPly = ply;
  }

  const patternMap = new Map<string, PlayerPattern>();
  for (const { node } of mainline) {
    if (!ERROR_CLASSIFICATIONS.includes(node.classification)) continue;
    for (const key of errorCauses(game, node)) {
      const mapKey = `${node.color}-${key}`;
      const existing = patternMap.get(mapKey);
      if (existing) {
        existing.count += 1;
      } else {
        patternMap.set(mapKey, {
          color: node.color,
          key,
          label: PATTERN_LABELS[key] ?? key,
          count: 1,
          exampleNodeId: node.id,
          exampleSan: node.san,
        });
      }
    }
  }
  const patterns = [...patternMap.values()].sort((a, b) => b.count - a.count);
  const repeated = patterns.filter((pattern) => pattern.count >= 2);
  const trimmedPatterns = (repeated.length ? repeated : patterns).slice(0, 6);

  let bestStreak: GameInsights['bestStreak'] = { color: null, length: 0, endPly: null };
  const runs: Record<Color, { length: number; endPly: number | null }> = {
    w: { length: 0, endPly: null },
    b: { length: 0, endPly: null },
  };
  for (const { node, ply } of mainline) {
    if (GOOD_CLASSIFICATIONS.includes(node.classification)) {
      runs[node.color].length += 1;
      runs[node.color].endPly = ply;
      if (runs[node.color].length > bestStreak.length) {
        bestStreak = { color: node.color, length: runs[node.color].length, endPly: ply };
      }
    } else {
      runs[node.color] = { length: 0, endPly: null };
    }
  }

  const parts: string[] = [];
  if (openingExitPly !== null) {
    const exitNode = game.nodes[game.originalNodeIds[openingExitPly]];
    parts.push(exitNode
      ? `The game stayed in book territory until move ${exitNode.moveNumber}${exitNode.color === 'w' ? '' : '…'} (${exitNode.san}), then both sides were on their own.`
      : 'The game left theory early.');
  }
  if (decisivePly !== null) {
    const decisiveNode = game.nodes[game.originalNodeIds[decisivePly]];
    if (decisiveNode) {
      const expected = expectedScoreWhite(decisiveNode.analysis?.evalWhite ?? null);
      parts.push(`The balance became decisive around ${decisiveNode.moveNumber}${decisiveNode.color === 'w' ? '.' : '…'} ${decisiveNode.san}, when the expected score moved beyond ${Math.round(Math.max(expected, 1 - expected) * 100)}% for ${expected > 0.5 ? 'White' : 'Black'}.`);
    }
  }
  const biggest = swings.length ? [...swings].sort(bySwingDesc)[0] : undefined;
  if (biggest && Math.abs(biggest.swing) >= 0.12) {
    parts.push(`The single biggest swing was ${biggest.description}`);
  }
  const topPattern = trimmedPatterns[0];
  if (topPattern && topPattern.count >= 2) {
    parts.push(`The recurring theme to train: ${sideName(topPattern.color)} ${topPattern.label.toLowerCase()} (${topPattern.count} times).`);
  } else if (bestStreak.color && bestStreak.length >= 4) {
    parts.push(`${sideName(bestStreak.color)}'s longest hot streak was ${bestStreak.length} strong moves in a row.`);
  }
  if (parts.length === 0) {
    parts.push('Neither side seized a decisive edge — the game was decided by accumulated small advantages.');
  }

  return {
    turningPoints,
    openingExitPly,
    decisivePly,
    patterns: trimmedPatterns,
    bestStreak,
    story: parts.join(' '),
  };
}
