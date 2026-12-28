package studio.chessreview.app.ui

import java.io.File
import java.security.MessageDigest
import java.util.Base64

/**
 * Local storage for reviewed games and the linked Chess.com account.
 *
 * Everything lives in one internal-storage file (`filesDir`), so games you
 * have reviewed — including the Stockfish analysis and move labels from
 * the scan — survive the app being closed, the phone rebooting, or the
 * process being killed. Writes are atomic (temp file + rename) and every
 * load failure falls back to an empty library instead of crashing.
 *
 * The on-disk format is a tiny line-oriented text format with Base64
 * fields, chosen so the encode/decode helpers stay pure Kotlin/JVM and
 * unit-testable without Android classes:
 *
 * ```
 * link|<b64 username>|<b64 avatarUrl>|<b64 profileUrl>
 * session|<lastGameId>|<lastPly>
 * game
 * id|<hex>
 * title|<b64>
 * white|<b64>
 * black|<b64>
 * result|<b64>
 * source|<b64>
 * perspective|<b64>
 * flipped|<0/1>
 * ply|<n>
 * moves|<n>
 * reviewed|<epochMs>
 * pgn|<b64>
 * analyses|<b64 of pipe-lines>
 * labels|<b64 of pipe-lines>
 * summary|<b64>
 * END
 * ```
 */

data class StoredGame(
    val id: String,
    val title: String,
    val whiteUsername: String,
    val blackUsername: String,
    val result: String,
    val source: String,
    val perspectiveUsername: String,
    val flipped: Boolean,
    val currentPly: Int,
    val moveCount: Int,
    val reviewedAtMs: Long,
    val pgn: String,
    val analyses: Map<Int, PositionAnalysis> = emptyMap(),
    val labels: Map<Int, MoveLabel> = emptyMap(),
    val summaryText: String = ""
) {
    val hasAnalyses: Boolean get() = analyses.isNotEmpty()

    fun summary(): StoredGameSummary = StoredGameSummary(
        id = id,
        title = title,
        whiteUsername = whiteUsername,
        blackUsername = blackUsername,
        result = result,
        source = source,
        currentPly = currentPly,
        moveCount = moveCount,
        hasAnalyses = hasAnalyses,
        reviewedAtMs = reviewedAtMs
    )
}

/** Lightweight row shown in the "Recent reviews" list on the landing screen. */
data class StoredGameSummary(
    val id: String,
    val title: String,
    val whiteUsername: String,
    val blackUsername: String,
    val result: String,
    val source: String,
    val currentPly: Int,
    val moveCount: Int,
    val hasAnalyses: Boolean,
    val reviewedAtMs: Long
)

data class StoredLibrary(
    val games: List<StoredGame> = emptyList(),
    val linkedUsername: String = "",
    val linkedAvatarUrl: String = "",
    val linkedProfileUrl: String = "",
    val lastGameId: String = "",
    val lastPly: Int = 0
)

/** Stable id for a stored game: first 20 hex chars of the PGN's SHA-256. */
internal fun storedGameIdForPgn(pgn: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(pgn.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { byte -> "%02x".format(byte) }.take(20)
}

private fun b64(text: String): String =
    Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

private fun unb64(text: String): String =
    String(Base64.getDecoder().decode(text), Charsets.UTF_8)

/**
 * Encodes per-position analyses as pipe-joined lines (FENs and SANs never
 * contain `|` or newlines, PVs are comma-joined). Empty numeric fields
 * are written as the empty string.
 */
internal fun encodeAnalysesBlock(analyses: Map<Int, PositionAnalysis>): String =
    analyses.entries.sortedBy { it.key }.joinToString("\n") { (index, analysis) ->
        listOf(
            index.toString(),
            analysis.fen,
            analysis.evalWhiteCp?.toString().orEmpty(),
            analysis.mateWhite?.toString().orEmpty(),
            analysis.bestMove.orEmpty(),
            analysis.bestSan.orEmpty(),
            analysis.pvSan.joinToString(","),
            analysis.depth.toString(),
            analysis.nodes?.toString().orEmpty(),
            analysis.nps?.toString().orEmpty(),
            analysis.secondEvalWhiteCp?.toString().orEmpty(),
            analysis.secondMateWhite?.toString().orEmpty(),
            analysis.pvUci.joinToString(",")
        ).joinToString("|")
    }

internal fun decodeAnalysesBlock(block: String): Map<Int, PositionAnalysis> {
    if (block.isBlank()) return emptyMap()
    val result = mutableMapOf<Int, PositionAnalysis>()
    for (line in block.lineSequence()) {
        if (line.isBlank()) continue
        val parts = line.split("|")
        if (parts.size != 13) continue
        val index = parts[0].trim().toIntOrNull() ?: continue
        result[index] = PositionAnalysis(
            fen = parts[1],
            evalWhiteCp = parts[2].toIntOrNull(),
            mateWhite = parts[3].toIntOrNull(),
            bestMove = parts[4].takeIf { it.isNotBlank() },
            bestSan = parts[5].takeIf { it.isNotBlank() },
            pvSan = parts[6].split(",").filter { it.isNotBlank() },
            depth = parts[7].toIntOrNull() ?: 0,
            nodes = parts[8].toLongOrNull(),
            nps = parts[9].toLongOrNull(),
            secondEvalWhiteCp = parts[10].toIntOrNull(),
            secondMateWhite = parts[11].toIntOrNull(),
            pvUci = parts[12].split(",").filter { it.isNotBlank() }
        )
    }
    return result
}

internal fun encodeLabelsBlock(labels: Map<Int, MoveLabel>): String =
    labels.entries.sortedBy { it.key }.joinToString("\n") { (index, label) ->
        listOf(
            index.toString(),
            label.label,
            label.cpLoss.toString(),
            label.bestMove.orEmpty(),
            label.expectedLoss.toString()
        ).joinToString("|")
    }

internal fun decodeLabelsBlock(block: String): Map<Int, MoveLabel> {
    if (block.isBlank()) return emptyMap()
    val result = mutableMapOf<Int, MoveLabel>()
    for (line in block.lineSequence()) {
        if (line.isBlank()) continue
        val parts = line.split("|")
        if (parts.size != 5) continue
        val index = parts[0].trim().toIntOrNull() ?: continue
        result[index] = MoveLabel(
            label = parts[1],
            cpLoss = parts[2].toIntOrNull() ?: 0,
            bestMove = parts[3].takeIf { it.isNotBlank() },
            expectedLoss = parts[4].toDoubleOrNull() ?: 0.0
        )
    }
    return result
}

class ReviewedGamesStore(private val file: File) {

    /** Loads the library; any corruption yields an empty library, never a crash. */
    @Synchronized
    fun load(): StoredLibrary {
        return try {
            if (!file.isFile) {
                StoredLibrary()
            } else {
                parse(file.readText(Charsets.UTF_8))
            }
        } catch (e: Exception) {
            StoredLibrary()
        }
    }

    /** Atomic save: write a temp file next to the target, then rename over it. */
    @Synchronized
    fun save(library: StoredLibrary) {
        try {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeText(serialize(library), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
        } catch (e: Exception) {
            // Storage is best-effort: a failed write must never crash the app.
        }
    }

    internal fun serialize(library: StoredLibrary): String = buildString {
        appendLine("link|${b64(library.linkedUsername)}|${b64(library.linkedAvatarUrl)}|${b64(library.linkedProfileUrl)}")
        appendLine("session|${library.lastGameId}|${library.lastPly}")
        for (game in library.games) {
            appendLine("game")
            appendLine("id|${game.id}")
            appendLine("title|${b64(game.title)}")
            appendLine("white|${b64(game.whiteUsername)}")
            appendLine("black|${b64(game.blackUsername)}")
            appendLine("result|${b64(game.result)}")
            appendLine("source|${b64(game.source)}")
            appendLine("perspective|${b64(game.perspectiveUsername)}")
            appendLine("flipped|${if (game.flipped) 1 else 0}")
            appendLine("ply|${game.currentPly}")
            appendLine("moves|${game.moveCount}")
            appendLine("reviewed|${game.reviewedAtMs}")
            appendLine("pgn|${b64(game.pgn)}")
            appendLine("analyses|${b64(encodeAnalysesBlock(game.analyses))}")
            appendLine("labels|${b64(encodeLabelsBlock(game.labels))}")
            appendLine("summary|${b64(game.summaryText)}")
            appendLine("END")
        }
    }

    internal fun parse(text: String): StoredLibrary {
        var linkedUsername = ""
        var linkedAvatarUrl = ""
        var linkedProfileUrl = ""
        var lastGameId = ""
        var lastPly = 0
        val games = mutableListOf<StoredGame>()
        var fields: MutableMap<String, String>? = null

        fun finishGame(map: Map<String, String>) {
            val id = map["id"].orEmpty()
            val pgn = runCatching { unb64(map["pgn"].orEmpty()) }.getOrNull().orEmpty()
            if (id.isBlank() || pgn.isBlank()) return
            fun text(key: String): String = runCatching { unb64(map[key].orEmpty()) }.getOrDefault("")
            games += StoredGame(
                id = id,
                title = text("title"),
                whiteUsername = text("white"),
                blackUsername = text("black"),
                result = text("result"),
                source = text("source"),
                perspectiveUsername = text("perspective"),
                flipped = map["flipped"] == "1",
                currentPly = map["ply"]?.toIntOrNull() ?: 0,
                moveCount = map["moves"]?.toIntOrNull() ?: 0,
                reviewedAtMs = map["reviewed"]?.toLongOrNull() ?: 0L,
                pgn = pgn,
                analyses = runCatching { decodeAnalysesBlock(text("analyses")) }.getOrDefault(emptyMap()),
                labels = runCatching { decodeLabelsBlock(text("labels")) }.getOrDefault(emptyMap()),
                summaryText = text("summary")
            )
        }

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trimEnd('\r')
            when {
                line == "game" -> fields = mutableMapOf()
                line == "END" -> {
                    fields?.let { finishGame(it) }
                    fields = null
                }
                fields != null -> {
                    val currentFields = fields
                    val cut = line.indexOf('|')
                    if (currentFields != null && cut > 0) {
                        currentFields[line.substring(0, cut)] = line.substring(cut + 1)
                    }
                }
                line.startsWith("link|") -> {
                    val parts = line.split("|")
                    if (parts.size >= 4) {
                        linkedUsername = runCatching { unb64(parts[1]) }.getOrDefault("")
                        linkedAvatarUrl = runCatching { unb64(parts[2]) }.getOrDefault("")
                        linkedProfileUrl = runCatching { unb64(parts[3]) }.getOrDefault("")
                    }
                }
                line.startsWith("session|") -> {
                    val parts = line.split("|")
                    if (parts.size >= 3) {
                        lastGameId = parts[1]
                        lastPly = parts[2].toIntOrNull() ?: 0
                    }
                }
            }
        }
        fields?.let { finishGame(it) }
        return StoredLibrary(
            games = games.sortedByDescending { it.reviewedAtMs },
            linkedUsername = linkedUsername,
            linkedAvatarUrl = linkedAvatarUrl,
            linkedProfileUrl = linkedProfileUrl,
            lastGameId = lastGameId,
            lastPly = lastPly
        )
    }
}
