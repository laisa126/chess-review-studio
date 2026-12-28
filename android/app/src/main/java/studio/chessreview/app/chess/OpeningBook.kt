package studio.chessreview.app.chess

/**
 * Offline opening book ported from the web engine's openings index
 * (src/chess/openings.ts). It covers the common opening families with their
 * ECO codes and names, used to label book moves in the Game Review coach UI
 * and to name the opening in the Explain commentary. Histories are SAN move
 * lists from the initial position. Entries are ordered by longest match so the
 * most specific line wins.
 */
data class OpeningEntry(
    val eco: String,
    val name: String,
    val moves: List<String>
)

object OpeningBook {
    private val lines: List<OpeningEntry> = listOf(
        OpeningEntry("C60", "Ruy López", listOf("e4", "e5", "Nf3", "Nc6", "Bb5")),
        OpeningEntry("C65", "Ruy López · Berlin Defense", listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "Nf6")),
        OpeningEntry("C70", "Ruy López · Morphy Defense", listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6")),
        OpeningEntry("C50", "Italian Game", listOf("e4", "e5", "Nf3", "Nc6", "Bc4")),
        OpeningEntry("C54", "Italian Game · Giuoco Piano", listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5")),
        OpeningEntry("C55", "Italian Game · Two Knights Defense", listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Nf6")),
        OpeningEntry("C45", "Scotch Game", listOf("e4", "e5", "Nf3", "Nc6", "d4")),
        OpeningEntry("C44", "King's Pawn Game", listOf("e4", "e5", "Nf3", "Nc6")),
        OpeningEntry("C42", "Petrov Defense", listOf("e4", "e5", "Nf3", "Nf6")),
        OpeningEntry("C20", "King's Pawn Game", listOf("e4", "e5")),
        OpeningEntry("C30", "King's Gambit", listOf("e4", "e5", "f4")),
        OpeningEntry("C00", "French Defense", listOf("e4", "e6")),
        OpeningEntry("C10", "French Defense · Classical", listOf("e4", "e6", "d4", "d5", "Nc3")),
        OpeningEntry("B10", "Caro–Kann Defense", listOf("e4", "c6")),
        OpeningEntry("B12", "Caro–Kann Defense · Advance", listOf("e4", "c6", "d4", "d5", "e5")),
        OpeningEntry("B20", "Sicilian Defense", listOf("e4", "c5")),
        OpeningEntry("B27", "Sicilian Defense · Hyperaccelerated Dragon", listOf("e4", "c5", "Nf3", "g6")),
        OpeningEntry("B33", "Sicilian Defense · Sveshnikov", listOf("e4", "c5", "Nf3", "Nc6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "e5")),
        OpeningEntry("B90", "Sicilian Defense · Najdorf", listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "a6")),
        OpeningEntry("B70", "Sicilian Defense · Dragon", listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "g6")),
        OpeningEntry("B06", "Modern Defense", listOf("e4", "g6")),
        OpeningEntry("B07", "Pirc Defense", listOf("e4", "d6", "d4", "Nf6", "Nc3", "g6")),
        OpeningEntry("B01", "Scandinavian Defense", listOf("e4", "d5")),
        OpeningEntry("A00", "Nimzowitsch–Larsen Attack", listOf("b3")),
        OpeningEntry("A04", "Réti Opening", listOf("Nf3")),
        OpeningEntry("A10", "English Opening", listOf("c4")),
        OpeningEntry("A20", "English Opening · King's English", listOf("c4", "e5")),
        OpeningEntry("A40", "Queen's Pawn Game", listOf("d4")),
        OpeningEntry("A45", "Trompowsky Attack", listOf("d4", "Nf6", "Bg5")),
        OpeningEntry("A46", "London System", listOf("d4", "Nf6", "Nf3", "e6", "Bf4")),
        OpeningEntry("D00", "Queen's Pawn Game", listOf("d4", "d5")),
        OpeningEntry("D02", "London System", listOf("d4", "d5", "Nf3", "Nf6", "Bf4")),
        OpeningEntry("D06", "Queen's Gambit", listOf("d4", "d5", "c4")),
        OpeningEntry("D20", "Queen's Gambit Accepted", listOf("d4", "d5", "c4", "dxc4")),
        OpeningEntry("D30", "Queen's Gambit Declined", listOf("d4", "d5", "c4", "e6")),
        OpeningEntry("D10", "Slav Defense", listOf("d4", "d5", "c4", "c6")),
        OpeningEntry("D70", "Grünfeld Defense", listOf("d4", "Nf6", "c4", "g6", "Nc3", "d5")),
        OpeningEntry("E60", "King's Indian Defense", listOf("d4", "Nf6", "c4", "g6")),
        OpeningEntry("E20", "Nimzo-Indian Defense", listOf("d4", "Nf6", "c4", "e6", "Nc3", "Bb4")),
        OpeningEntry("E10", "Queen's Indian Setup", listOf("d4", "Nf6", "c4", "e6")),
        OpeningEntry("A80", "Dutch Defense", listOf("d4", "f5"))
    ).sortedByDescending { it.moves.size }

    /** True when this SAN prefix matches the start of any known opening line. */
    fun isBookMove(historyBefore: List<String>, san: String): Boolean {
        if (san.isBlank()) return false
        val full = historyBefore + san
        return lines.any {
            it.moves.size >= full.size && it.moves.subList(0, full.size) == full
        }
    }

    /** True when this is the last move of a known opening line (no deeper line continues it). */
    fun isLastBookMove(historyIncludingMove: List<String>): Boolean {
        val isBook = lines.any {
            it.moves.size >= historyIncludingMove.size &&
                it.moves.subList(0, historyIncludingMove.size) == historyIncludingMove
        }
        if (!isBook) return false
        return lines.none {
            it.moves.size > historyIncludingMove.size &&
                it.moves.subList(0, historyIncludingMove.size) == historyIncludingMove
        }
    }

    /**
     * Identify the opening from a SAN history, returning its name and ECO.
     * Mirrors the web engine (identifyOpening in src/chess/openings.ts): the
     * longest book line fully contained in the history wins, so a short
     * prefix like 1.e4 c5 names the Sicilian Defense — not whichever deep
     * Sicilian line happens to start the same way.
     */
    fun identify(history: List<String>): OpeningIdentification? {
        if (history.isEmpty()) return null
        val match = lines.firstOrNull { entry ->
            entry.moves.size <= history.size &&
                entry.moves.indices.all { history[it] == entry.moves[it] }
        } ?: return null
        return OpeningIdentification(match.eco, match.name)
    }

    /**
     * Coach commentary for a book move. Names the deepest book line reached
     * and falls back to a generic line when the move is known but the exact
     * line is not named in the commentary table.
     */
    fun commentary(historyIncludingMove: List<String>): String? {
        specificCommentary(historyIncludingMove)?.let { return it }
        val id = identify(historyIncludingMove) ?: return "A well-known opening move."
        return "${id.name} — a well-known opening move."
    }

    private val commentaryByHistory: Map<String, String> = mapOf(
        "d4" to "This is the second-most popular starting move.",
        "e4" to "The most popular starting move — fighting for the centre.",
        "d4 d5 c4" to "White immediately challenges the centre with the c-pawn.",
        "e4 e5" to "Open and tactical — the oldest reply in the book.",
        "e4 c5" to "The Sicilian Defence: sharp play from move one.",
        "d4 Nf6" to "A flexible reply, keeping options open.",
        "c4" to "The English Opening: pressure from the queenside."
    )

    private fun specificCommentary(history: List<String>): String? =
        commentaryByHistory[history.joinToString(" ")]
}

data class OpeningIdentification(val eco: String, val name: String)
