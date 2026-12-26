interface OpeningEntry {
  name: string;
  eco: string;
  moves: string[];
}

/**
 * Compact offline opening index. It intentionally covers common families rather
 * than pretending to be a complete opening book. PGN-provided Opening/ECO tags
 * take precedence. Entries are ordered automatically by longest match.
 */
export const OPENINGS: OpeningEntry[] = [
  { eco: 'C60', name: 'Ruy López', moves: ['e4', 'e5', 'Nf3', 'Nc6', 'Bb5'] },
  { eco: 'C65', name: 'Ruy López · Berlin Defense', moves: ['e4', 'e5', 'Nf3', 'Nc6', 'Bb5', 'Nf6'] },
  { eco: 'C70', name: 'Ruy López · Morphy Defense', moves: ['e4', 'e5', 'Nf3', 'Nc6', 'Bb5', 'a6'] },
  { eco: 'C50', name: 'Italian Game', moves: ['e4', 'e5', 'Nf3', 'Nc6', 'Bc4'] },
  { eco: 'C54', name: 'Italian Game · Giuoco Piano', moves: ['e4', 'e5', 'Nf3', 'Nc6', 'Bc4', 'Bc5'] },
  { eco: 'C55', name: 'Italian Game · Two Knights Defense', moves: ['e4', 'e5', 'Nf3', 'Nc6', 'Bc4', 'Nf6'] },
  { eco: 'C45', name: 'Scotch Game', moves: ['e4', 'e5', 'Nf3', 'Nc6', 'd4'] },
  { eco: 'C44', name: "King's Pawn Game", moves: ['e4', 'e5', 'Nf3', 'Nc6'] },
  { eco: 'C42', name: 'Petrov Defense', moves: ['e4', 'e5', 'Nf3', 'Nf6'] },
  { eco: 'C20', name: "King's Pawn Game", moves: ['e4', 'e5'] },
  { eco: 'C30', name: "King's Gambit", moves: ['e4', 'e5', 'f4'] },
  { eco: 'C00', name: 'French Defense', moves: ['e4', 'e6'] },
  { eco: 'C10', name: 'French Defense · Classical', moves: ['e4', 'e6', 'd4', 'd5', 'Nc3'] },
  { eco: 'B10', name: 'Caro–Kann Defense', moves: ['e4', 'c6'] },
  { eco: 'B12', name: 'Caro–Kann Defense · Advance', moves: ['e4', 'c6', 'd4', 'd5', 'e5'] },
  { eco: 'B20', name: 'Sicilian Defense', moves: ['e4', 'c5'] },
  { eco: 'B27', name: 'Sicilian Defense · Hyperaccelerated Dragon', moves: ['e4', 'c5', 'Nf3', 'g6'] },
  { eco: 'B33', name: 'Sicilian Defense · Sveshnikov', moves: ['e4', 'c5', 'Nf3', 'Nc6', 'd4', 'cxd4', 'Nxd4', 'Nf6', 'Nc3', 'e5'] },
  { eco: 'B90', name: 'Sicilian Defense · Najdorf', moves: ['e4', 'c5', 'Nf3', 'd6', 'd4', 'cxd4', 'Nxd4', 'Nf6', 'Nc3', 'a6'] },
  { eco: 'B70', name: 'Sicilian Defense · Dragon', moves: ['e4', 'c5', 'Nf3', 'd6', 'd4', 'cxd4', 'Nxd4', 'Nf6', 'Nc3', 'g6'] },
  { eco: 'B06', name: 'Modern Defense', moves: ['e4', 'g6'] },
  { eco: 'B07', name: 'Pirc Defense', moves: ['e4', 'd6', 'd4', 'Nf6', 'Nc3', 'g6'] },
  { eco: 'B01', name: 'Scandinavian Defense', moves: ['e4', 'd5'] },
  { eco: 'A00', name: 'Nimzowitsch–Larsen Attack', moves: ['b3'] },
  { eco: 'A04', name: 'Réti Opening', moves: ['Nf3'] },
  { eco: 'A10', name: 'English Opening', moves: ['c4'] },
  { eco: 'A20', name: 'English Opening · King’s English', moves: ['c4', 'e5'] },
  { eco: 'A40', name: "Queen's Pawn Game", moves: ['d4'] },
  { eco: 'A45', name: 'Trompowsky Attack', moves: ['d4', 'Nf6', 'Bg5'] },
  { eco: 'A46', name: 'London System', moves: ['d4', 'Nf6', 'Nf3', 'e6', 'Bf4'] },
  { eco: 'D00', name: "Queen's Pawn Game", moves: ['d4', 'd5'] },
  { eco: 'D02', name: 'London System', moves: ['d4', 'd5', 'Nf3', 'Nf6', 'Bf4'] },
  { eco: 'D06', name: "Queen's Gambit", moves: ['d4', 'd5', 'c4'] },
  { eco: 'D20', name: "Queen's Gambit Accepted", moves: ['d4', 'd5', 'c4', 'dxc4'] },
  { eco: 'D30', name: "Queen's Gambit Declined", moves: ['d4', 'd5', 'c4', 'e6'] },
  { eco: 'D10', name: 'Slav Defense', moves: ['d4', 'd5', 'c4', 'c6'] },
  { eco: 'D70', name: 'Grünfeld Defense', moves: ['d4', 'Nf6', 'c4', 'g6', 'Nc3', 'd5'] },
  { eco: 'E60', name: "King's Indian Defense", moves: ['d4', 'Nf6', 'c4', 'g6'] },
  { eco: 'E20', name: 'Nimzo-Indian Defense', moves: ['d4', 'Nf6', 'c4', 'e6', 'Nc3', 'Bb4'] },
  { eco: 'E10', name: "Queen's Indian Setup", moves: ['d4', 'Nf6', 'c4', 'e6'] },
  { eco: 'A80', name: 'Dutch Defense', moves: ['d4', 'f5'] },
].sort((a, b) => b.moves.length - a.moves.length);

export function identifyOpening(sans: string[]): { name: string; eco: string } {
  const match = OPENINGS.find((entry) =>
    entry.moves.every((move, index) => sans[index] === move),
  );
  return match ? { name: match.name, eco: match.eco } : { name: 'Unclassified opening', eco: '' };
}

/** True only when this exact prefix exists in the compact offline book. */
export function isKnownBookPrefix(sans: string[]): boolean {
  if (sans.length === 0) return false;
  return OPENINGS.some((entry) =>
    sans.length <= entry.moves.length && sans.every((move, index) => entry.moves[index] === move),
  );
}
