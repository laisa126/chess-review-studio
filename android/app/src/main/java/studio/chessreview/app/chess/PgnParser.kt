package studio.chessreview.app.chess

data class PgnGame(
    val headers: Map<String, String>,
    val startPosition: Position,
    val moves: List<Move>,
    val sans: List<String>,
    val result: String,
    /** Raw `[%clk …]` values, one per ply, when the PGN carries a clock
     *  comment after every move (Chess.com/Lichess exports); else empty. */
    val clocks: List<String?> = emptyList()
) {
    val title: String
        get() {
            val white = headers["White"]?.takeIf { it.isNotBlank() } ?: "White"
            val black = headers["Black"]?.takeIf { it.isNotBlank() } ?: "Black"
            val event = headers["Event"]?.takeIf { it.isNotBlank() }
            return if (event != null) "$white vs $black • $event" else "$white vs $black"
        }
}

class PgnParseException(message: String) : Exception(message)

object PgnParser {
    private val headerRegex = Regex("""\[([A-Za-z0-9_]+)\s+"([^"]*)"\]""")
    private val eventStartRegex = Regex("""(?m)^[ \t]*\[Event\s+\"""")
    private val whitespaceRegex = Regex("""\s+""")
    private val moveNumberRegex = Regex("""^\d+\.{1,3}""")
    private val resultTokens = setOf("1-0", "0-1", "1/2-1/2", "½-½", "*")
    private val clkRegex = Regex("""\[%clk\s+([^\]\s]+)""")

    const val SAMPLE_PGN = """[Event "Opera Game"]
[Site "Paris FRA"]
[Date "1858.??.??"]
[Round "-"]
[White "Paul Morphy"]
[Black "Duke Karl / Count Isouard"]
[Result "1-0"]

1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5 6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5 11. Bxb5+ Nbd7 12. O-O-O Rd8 13. Rxd7 Rxd7 14. Rd1 Qe6 15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8# 1-0
"""

    fun parseGames(text: String): List<PgnGame> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) throw PgnParseException("The PGN text is empty.")
        val segments = splitGames(trimmed)
        val games = segments.mapNotNull { segment ->
            try {
                parseGame(segment)
            } catch (e: PgnParseException) {
                // If a file contains preamble or a malformed extra segment, surface the
                // error only when no valid game was parsed.
                if (segments.size == 1) throw e else null
            }
        }.filter { it.moves.isNotEmpty() || it.headers.isNotEmpty() }
        if (games.isEmpty()) throw PgnParseException("No PGN games could be found in the imported text.")
        return games
    }

    fun parseGame(text: String): PgnGame {
        val headers = headerRegex.findAll(text).associate { match ->
            match.groupValues[1] to match.groupValues[2]
        }
        val lastHeaderEnd = headerRegex.findAll(text).lastOrNull()?.range?.last?.plus(1) ?: 0
        var moveText = text.substring(lastHeaderEnd.coerceAtMost(text.length))
        // Capture per-move clock readings before comments are stripped.
        val clkTokens = clkRegex.findAll(moveText).map { it.groupValues[1] }.toList()
        moveText = stripCommentsAndVariations(moveText)

        var position = headers["FEN"]?.let { Position.fromFen(it) } ?: Position.startPosition()
        val startPosition = position
        val moves = mutableListOf<Move>()
        val sans = mutableListOf<String>()
        var result = "*"

        for (rawToken in moveText.split(whitespaceRegex)) {
            var token = rawToken.trim()
            if (token.isEmpty()) continue
            if (token in resultTokens) {
                result = token
                break
            }
            if (token.startsWith("$")) continue
            token = token.replace(moveNumberRegex, "").trim()
            if (token.isEmpty()) continue
            if (token in resultTokens) {
                result = token
                break
            }

            val move = parseMoveToken(position, token)
            sans += position.toSan(move)
            moves += move
            position = position.apply(move)
        }

        return PgnGame(headers, startPosition, moves, sans, result)
    }

    fun toPgn(game: PgnGame): String {
        val lines = mutableListOf<String>()
        val headerOrder = listOf("Event", "Site", "Date", "Round", "White", "Black", "Result")
        for (key in headerOrder) {
            val value = game.headers[key]
            if (!value.isNullOrBlank()) lines += "[$key \"$value\"]"
        }
        val startKey = Position.startPosition().positionKey()
        if (game.startPosition.positionKey() != startKey) {
            lines += "[SetUp \"1\"]"
            lines += "[FEN \"${game.startPosition.toFen()}\"]"
        }
        if (lines.isNotEmpty()) lines += ""

        val moveParts = mutableListOf<String>()
        var moveNumber = game.startPosition.fullmoveNumber
        var expectedTurn = game.startPosition.turn
        game.moves.forEachIndexed { index, _ ->
            if (expectedTurn == Color.WHITE) {
                moveParts += "$moveNumber."
            } else if (index == 0) {
                moveParts += "$moveNumber..."
            }
            moveParts += game.sans[index]
            val clk = game.clocks.getOrNull(index)
            if (!clk.isNullOrBlank() && game.clocks.size == game.moves.size) {
                moveParts += "{ [%clk $clk] }"
            }
            if (expectedTurn == Color.BLACK) moveNumber++
            expectedTurn = expectedTurn.opposite()
        }
        moveParts += game.result
        lines += moveParts.joinToString(" ")
        return lines.joinToString("\n")
    }

    private fun parseMoveToken(position: Position, token: String): Move {
        // Accept UCI (for example e2e4 or e7e8q) as a fallback to SAN. This also makes
        // debugging imported engine lines easier.
        if (token.length in 4..5) {
            position.findLegalByUci(token)?.let { return it }
        }
        return try {
            position.moveFromSan(token)
        } catch (e: Exception) {
            throw PgnParseException("Could not parse move '$token' in position ${position.toFen()}: ${e.message}")
        }
    }

    private fun splitGames(text: String): List<String> {
        val starts = eventStartRegex.findAll(text).map { it.range.first }.toList()
        if (starts.size <= 1) return listOf(text)
        val segments = mutableListOf<String>()
        for (index in starts.indices) {
            val start = starts[index]
            val end = if (index + 1 < starts.size) starts[index + 1] else text.length
            val segment = text.substring(start, end).trim()
            if (segment.isNotEmpty()) segments += segment
        }
        return segments.ifEmpty { listOf(text) }
    }

    private fun stripCommentsAndVariations(input: String): String {
        val output = StringBuilder(input.length)
        var braceComment = false
        var variationDepth = 0
        var index = 0
        while (index < input.length) {
            val ch = input[index]
            when {
                braceComment -> {
                    if (ch == '}') braceComment = false
                }
                variationDepth > 0 -> {
                    if (ch == '(') variationDepth++
                    if (ch == ')') variationDepth--
                }
                ch == '{' -> braceComment = true
                ch == ';' -> {
                    while (index < input.length && input[index] != '\n') index++
                    if (index < input.length) output.append('\n')
                }
                ch == '(' -> variationDepth = 1
                else -> output.append(ch)
            }
            index++
        }
        return output.toString()
    }
}
