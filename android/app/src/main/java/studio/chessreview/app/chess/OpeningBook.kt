package studio.chessreview.app.chess

/**
 * Small built-in opening book: common main lines from the starting
 * position, used to label book moves in the Game Review coach UI.
 * Histories are SAN move lists from the initial position.
 */
object OpeningBook {
    private val lines: List<List<String>> = listOf(
        listOf("d4", "d5", "c4", "e6", "Nf3", "Nf6"),
        listOf("d4", "d5", "c4", "c6", "Nf3", "Nf6"),
        listOf("d4", "d5", "c4", "dxc4", "Nf3", "Nf6", "e3", "e6", "Bxc4"),
        listOf("d4", "Nf6", "c4", "e6", "Nf3", "d5"),
        listOf("d4", "Nf6", "c4", "c5", "Nf3", "e6"),
        listOf("d4", "d5", "Bf4", "Nf6", "e3", "e6", "Nf3"),
        listOf("d4", "f5", "g3", "Nf6", "Bg2", "e6"),
        listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6", "Ba4", "Nf6"),
        listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "c3", "Nf6"),
        listOf("e4", "e5", "Nf3", "d6", "d4", "exd4", "Nxd4", "Nf6"),
        listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "a6"),
        listOf("e4", "c6", "d4", "d5", "Nc3", "Nf6"),
        listOf("e4", "e6", "d4", "d5", "Nc3", "Nf6"),
        listOf("e4", "d5", "exd5", "Nf6"),
        listOf("c4", "e5", "Nc3", "Nf6", "g3", "d5"),
        listOf("c4", "c5", "Nc3", "Nc6", "g3", "g6", "Bg2", "Bg7"),
        listOf("Nf3", "d5", "g3", "Nf6", "Bg2", "e6"),
        listOf("e4", "d6", "d4", "Nf6", "Nc3", "g6"),
        listOf("d4", "g6", "e4", "Bg7", "Nc3", "d6"),
        listOf("e4", "g6", "d4", "Bg7", "Nc3", "d6")
    )

    private val commentaryByHistory: Map<String, String> = mapOf(
        "d4" to "This is the second-most popular starting move.",
        "e4" to "The most popular starting move — fighting for the centre.",
        "d4 d5 c4" to "Immediately pressuring you with a wing pawn.",
        "e4 e5" to "Open and tactical — the oldest reply in the book.",
        "e4 c5" to "The Sicilian Defence: sharp play from move one.",
        "d4 Nf6" to "A flexible reply, keeping options open.",
        "c4" to "The English Opening: pressure from the queenside."
    )

    fun isBookMove(historyBefore: List<String>, san: String): Boolean {
        if (san.isBlank()) return false
        val full = historyBefore + san
        return lines.any { it.size >= full.size && it.subList(0, full.size) == full }
    }

    fun isLastBookMove(historyIncludingMove: List<String>): Boolean {
        val isBook = lines.any {
            it.size >= historyIncludingMove.size &&
                it.subList(0, historyIncludingMove.size) == historyIncludingMove
        }
        if (!isBook) return false
        return lines.none {
            it.size > historyIncludingMove.size &&
                it.subList(0, historyIncludingMove.size) == historyIncludingMove
        }
    }

    fun commentary(historyIncludingMove: List<String>): String? =
        commentaryByHistory[historyIncludingMove.joinToString(" ")]
}
