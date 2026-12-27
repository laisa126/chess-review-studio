package studio.chessreview.app.engine

import android.content.Context
import java.io.BufferedWriter
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class ScoreKind { CP, MATE }

data class EngineScore(
    val kind: ScoreKind,
    /** UCI scores are from the side-to-move perspective. */
    val value: Int
)

data class EngineInfo(
    val depth: Int = 0,
    val selDepth: Int = 0,
    val multiPv: Int = 1,
    val score: EngineScore? = null,
    val nodes: Long? = null,
    val nps: Int? = null,
    val hashfull: Int? = null,
    val pv: List<String> = emptyList()
)

data class SearchRequest(
    val fen: String,
    val depth: Int,
    val movetimeMs: Long,
    val multiPv: Int = 1
)

data class SearchResult(
    val bestMove: String?,
    val ponder: String?,
    val lastInfo: EngineInfo?
)

object UciParser {
    fun parseInfo(line: String): EngineInfo? {
        if (!line.startsWith("info ")) return null
        val tokens = line.split(' ').filter { it.isNotEmpty() }
        var depth = 0
        var selDepth = 0
        var multiPv = 1
        var score: EngineScore? = null
        var nodes: Long? = null
        var nps: Int? = null
        var hashfull: Int? = null
        var pv: List<String> = emptyList()

        var index = 1
        while (index < tokens.size) {
            when (tokens[index]) {
                "depth" -> {
                    depth = tokens.getOrNull(index + 1)?.toIntOrNull() ?: depth
                    index++
                }
                "seldepth" -> {
                    selDepth = tokens.getOrNull(index + 1)?.toIntOrNull() ?: selDepth
                    index++
                }
                "multipv" -> {
                    multiPv = tokens.getOrNull(index + 1)?.toIntOrNull() ?: multiPv
                    index++
                }
                "score" -> {
                    val kindText = tokens.getOrNull(index + 1)
                    val value = tokens.getOrNull(index + 2)?.toIntOrNull()
                    if (kindText != null && value != null) {
                        val kind = if (kindText == "mate") ScoreKind.MATE else ScoreKind.CP
                        score = EngineScore(kind, value)
                    }
                    index += 2
                }
                "nodes" -> {
                    nodes = tokens.getOrNull(index + 1)?.toLongOrNull()
                    index++
                }
                "nps" -> {
                    nps = tokens.getOrNull(index + 1)?.toIntOrNull()
                    index++
                }
                "hashfull" -> {
                    hashfull = tokens.getOrNull(index + 1)?.toIntOrNull()
                    index++
                }
                "pv" -> {
                    pv = tokens.drop(index + 1)
                    index = tokens.size
                }
                "currmove" -> index++
                "currline" -> {
                    // Skip the remainder of a currline token stream.
                    index = tokens.size
                }
            }
            index++
        }
        return EngineInfo(depth, selDepth, multiPv, score, nodes, nps, hashfull, pv)
    }

    fun parseBestMove(line: String): Pair<String?, String?>? {
        if (!line.startsWith("bestmove")) return null
        val tokens = line.split(' ').filter { it.isNotEmpty() }
        val best = tokens.getOrNull(1)?.takeIf { it != "(none)" }
        val ponderIndex = tokens.indexOf("ponder")
        val ponder = if (ponderIndex >= 0) tokens.getOrNull(ponderIndex + 1) else null
        return best to ponder
    }
}

fun mateToCp(mateForWhite: Int): Int {
    if (mateForWhite == 0) return 0
    val magnitude = 100_000 - (abs(mateForWhite) - 1) * 100
    return if (mateForWhite > 0) magnitude else -magnitude
}

fun scoreToWhiteMate(score: EngineScore?, turnIsWhite: Boolean): Int? {
    if (score == null || score.kind != ScoreKind.MATE) return null
    if (score.value == 0) return if (turnIsWhite) -1 else 1
    return if (turnIsWhite) score.value else -score.value
}

fun scoreToWhiteCp(score: EngineScore?, turnIsWhite: Boolean): Int? {
    if (score == null) return null
    return when (score.kind) {
        ScoreKind.CP -> if (turnIsWhite) score.value else -score.value
        ScoreKind.MATE -> {
            val mateWhite = scoreToWhiteMate(score, turnIsWhite) ?: return null
            // mate 0 in UCI means the side to move is already checkmated.
            if (score.value == 0) {
                if (turnIsWhite) -100_000 else 100_000
            } else {
                mateToCp(mateWhite)
            }
        }
    }
}

/**
 * Owns one native Stockfish child process and serializes UCI searches.
 *
 * The Stockfish executable is packaged in jniLibs as libstockfish.so. With
 * useLegacyPackaging=true Android extracts it to nativeLibraryDir, from where
 * the app can launch it as a separate process and speak UCI over stdin/stdout.
 */
class StockfishEngine(context: Context) {
    private val appContext = context.applicationContext
    private val stateLock = Any()
    private val startLock = Any()
    private val searchMutex = Mutex()

    @Volatile private var process: Process? = null
    @Volatile private var writer: BufferedWriter? = null
    @Volatile private var started = false
    @Volatile private var uciLatch: CountDownLatch? = null
    @Volatile private var readyLatch: CountDownLatch? = null

    @Volatile private var activeDeferred: CompletableDeferred<SearchResult>? = null
    @Volatile private var activeOnInfo: ((EngineInfo) -> Unit)? = null
    @Volatile private var lastInfo: EngineInfo? = null

    val stockfishFile: File
        get() = File(appContext.applicationInfo.nativeLibraryDir, LIBSTOCKFISH)

    fun isBinaryPresent(): Boolean = stockfishFile.exists()

    suspend fun ensureStarted() {
        withContext(Dispatchers.IO) {
            synchronized(startLock) {
                if (started && process?.isAlive == true && writer != null) return@synchronized
                startProcessLocked()
            }
        }
    }

    suspend fun search(
        request: SearchRequest,
        onInfo: (EngineInfo) -> Unit = {}
    ): SearchResult {
        ensureStarted()
        return searchMutex.withLock {
            val deferred = CompletableDeferred<SearchResult>()
            synchronized(stateLock) {
                activeDeferred = deferred
                activeOnInfo = onInfo
                lastInfo = null
            }
            try {
                sendLine("setoption name MultiPV value ${request.multiPv.coerceIn(1, 5)}")
                sendLine("position fen ${request.fen}")
                val go = buildString {
                    append("go")
                    if (request.depth > 0) append(" depth ${request.depth}")
                    if (request.movetimeMs > 0) append(" movetime ${request.movetimeMs}")
                }
                sendLine(go)
                val timeoutMs = maxOf(4_000L, request.movetimeMs.coerceAtLeast(1_000L) + 3_000L)
                withTimeout(timeoutMs) { deferred.await() }
            } catch (e: TimeoutCancellationException) {
                restart()
                throw IOException("Stockfish did not reply in time")
            } catch (e: CancellationException) {
                withContext(NonCancellable) { stopAndDrainInternal(1_500L) }
                throw e
            } finally {
                synchronized(stateLock) {
                    if (activeDeferred === deferred) {
                        activeDeferred = null
                        activeOnInfo = null
                    }
                }
            }
        }
    }

    suspend fun stopAndDrain(timeoutMs: Long = 1_500L): SearchResult? =
        withContext(Dispatchers.IO) { stopAndDrainInternal(timeoutMs) }

    fun stop() {
        try {
            sendLine("stop")
        } catch (_: Exception) {
            // The owning coroutine/process restart path will clean up.
        }
    }

    fun shutdown() {
        try {
            sendLine("quit")
        } catch (_: Exception) {
            // Ignore: destroy below is the important part.
        }
        restart()
    }

    private suspend fun stopAndDrainInternal(timeoutMs: Long): SearchResult? {
        val deferred = synchronized(stateLock) { activeDeferred } ?: return null
        if (deferred.isCompleted) {
            return deferred.getCompletionExceptionOrNull()?.let { null } ?: deferred.await()
        }
        try {
            sendLine("stop")
        } catch (e: Exception) {
            restart()
            return null
        }
        return try {
            withTimeout(timeoutMs) { deferred.await() }
        } catch (e: Exception) {
            restart()
            null
        }
    }

    private fun startProcessLocked() {
        val file = stockfishFile
        if (!file.exists()) {
            throw IllegalStateException(
                "Stockfish binary is missing. Build/release the APK with GitHub Actions " +
                    "(android/scripts/build-stockfish.sh) so libstockfish.so is packaged."
            )
        }
        try {
            file.setExecutable(true, false)
        } catch (_: Exception) {
            // nativeLibraryDir is normally executable already.
        }

        val newProcess = ProcessBuilder(file.absolutePath)
            .directory(appContext.filesDir)
            .redirectErrorStream(false)
            .start()

        process = newProcess
        writer = newProcess.outputStream.bufferedWriter()
        started = false
        uciLatch = CountDownLatch(1)
        readyLatch = CountDownLatch(1)
        lastInfo = null
        synchronized(stateLock) {
            activeDeferred = null
            activeOnInfo = null
        }

        thread(name = "stockfish-stdout", isDaemon = true) {
            try {
                newProcess.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line -> handleLine(line) }
                }
            } catch (_: IOException) {
                // Process ended; restart happens on the next search if needed.
            }
        }
        thread(name = "stockfish-stderr", isDaemon = true) {
            try {
                newProcess.errorStream.bufferedReader().useLines { _ ->
                    // Drain stderr so a chatty engine cannot block on a full pipe.
                }
            } catch (_: IOException) {
                // Process ended.
            }
        }

        sendLine("uci")
        val uciOk = uciLatch?.await(3, TimeUnit.SECONDS) ?: false
        if (!uciOk) {
            restart()
            throw IOException("Stockfish did not answer 'uci'")
        }

        val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        sendLine("setoption name Hash value 256")
        sendLine("setoption name Threads value $threads")
        sendLine("setoption name MultiPV value 1")
        sendLine("isready")
        val readyOk = readyLatch?.await(5, TimeUnit.SECONDS) ?: false
        if (!readyOk) {
            restart()
            throw IOException("Stockfish did not answer 'isready'")
        }
        started = true
    }

    private fun handleLine(line: String) {
        when {
            line == "uciok" -> uciLatch?.countDown()
            line == "readyok" -> readyLatch?.countDown()
            line.startsWith("info ") -> {
                val info = UciParser.parseInfo(line) ?: return
                // Keep lastInfo on the MultiPV 1 line: with MultiPV > 1 the
                // final info line before bestmove is the runner-up line.
                if (info.multiPv == 1) {
                    lastInfo = info
                }
                val callback = synchronized(stateLock) { activeOnInfo }
                try {
                    callback?.invoke(info)
                } catch (_: Exception) {
                    // UI callbacks must never kill the reader thread.
                }
            }
            line.startsWith("bestmove") -> {
                val parsed = UciParser.parseBestMove(line)
                val deferred = synchronized(stateLock) { activeDeferred }
                deferred?.complete(
                    SearchResult(
                        bestMove = parsed?.first,
                        ponder = parsed?.second,
                        lastInfo = lastInfo
                    )
                )
            }
        }
    }

    private fun sendLine(line: String) {
        val currentWriter = writer ?: throw IOException("Stockfish is not running")
        synchronized(currentWriter) {
            currentWriter.write(line)
            currentWriter.newLine()
            currentWriter.flush()
        }
    }

    private fun restart() {
        synchronized(startLock) {
            started = false
            try {
                writer?.close()
            } catch (_: Exception) {
            }
            try {
                process?.destroyForcibly()
            } catch (_: Exception) {
            }
            process = null
            writer = null
            synchronized(stateLock) {
                activeDeferred = null
                activeOnInfo = null
                lastInfo = null
            }
        }
    }

    companion object {
        const val LIBSTOCKFISH = "libstockfish.so"
    }
}
