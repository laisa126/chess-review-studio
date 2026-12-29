package studio.chessreview.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.util.Locale
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import studio.chessreview.app.chess.Color
import studio.chessreview.app.chess.GameStatus
import studio.chessreview.app.chess.PieceType
import studio.chessreview.app.chess.Move
import studio.chessreview.app.chess.PgnGame
import studio.chessreview.app.chess.PgnParser
import studio.chessreview.app.chess.Position
import studio.chessreview.app.chess.OpeningBook
import studio.chessreview.app.chess.fileOf
import studio.chessreview.app.chess.Piece
import studio.chessreview.app.chess.rankOf
import studio.chessreview.app.chess.squareAt
import kotlin.math.pow
import studio.chessreview.app.engine.EngineInfo
import studio.chessreview.app.engine.SearchRequest
import studio.chessreview.app.engine.StockfishEngine
import studio.chessreview.app.engine.scoreToWhiteCp
import studio.chessreview.app.engine.scoreToWhiteMate

enum class AnalysisPreset(
    val label: String,
    val depth: Int,
    val movetimeMs: Long
) {
    QUICK("Quick", depth = 12, movetimeMs = 150),
    BALANCED("Balanced", depth = 16, movetimeMs = 400),
    DEEP("Deep", depth = 20, movetimeMs = 1_000)
}

data class LoadedGame(
    val title: String,
    val headers: Map<String, String>,
    val startPosition: Position,
    val moves: List<Move>,
    val sans: List<String>,
    val result: String,
    /** Per-ply `[%clk]` clock readings from the PGN (see PgnGame.clocks). */
    val clocks: List<String?> = emptyList()
) {
    val positions: List<Position> = run {
        val resultPositions = mutableListOf(startPosition)
        var current = startPosition
        for (move in moves) {
            current = current.apply(move)
            resultPositions += current
        }
        resultPositions
    }

    companion object {
        fun fromPgn(game: PgnGame): LoadedGame = LoadedGame(
            title = game.title,
            headers = game.headers,
            startPosition = game.startPosition,
            moves = game.moves,
            sans = game.sans,
            result = game.result,
            clocks = game.clocks
        )
    }
}

data class PositionAnalysis(
    val fen: String,
    val evalWhiteCp: Int?,
    val mateWhite: Int?,
    val bestMove: String?,
    val bestSan: String?,
    val pvSan: List<String>,
    val depth: Int,
    val nodes: Long?,
    val nps: Int?,
    val secondEvalWhiteCp: Int? = null,
    val secondMateWhite: Int? = null,
    val pvUci: List<String> = emptyList()
)

data class MoveLabel(
    val label: String,
    val cpLoss: Int,
    val bestMove: String?,
    val expectedLoss: Double = 0.0
)

data class ChessComGameSummary(
    val pgn: String,
    val whiteUsername: String,
    val blackUsername: String,
    val whiteRating: Int?,
    val blackRating: Int?,
    val whiteResult: String,
    val blackResult: String,
    val timeClass: String,
    val rated: Boolean,
    val endTimeSec: Long
) {
    val resultText: String
        get() = when {
            whiteResult == "win" -> "1-0"
            blackResult == "win" -> "0-1"
            whiteResult == "draw" || blackResult == "draw" -> "½-½"
            whiteResult.isBlank() && blackResult.isBlank() -> "unfinished"
            else -> "$whiteResult / $blackResult"
        }
}

/**
 * What should happen when the user plays a move on the review board by
 * tapping a piece and its target square (free exploration):
 * - [ExploreMoveAction.PLAY]: at the end of the game, simply extend it.
 * - [ExploreMoveAction.ADVANCE_RECORDED]: the played move IS the recorded
 *   next move, so just step forward and keep the recorded continuation.
 * - [ExploreMoveAction.CONFIRM_REPLACE]: mid-game alternative — the
 *   recorded continuation would be discarded, so the UI must confirm
 *   first (playing a move must never silently overwrite the game).
 */
internal enum class ExploreMoveAction { PLAY, ADVANCE_RECORDED, CONFIRM_REPLACE }

internal fun exploreMoveAction(
    currentIndex: Int,
    totalMoves: Int,
    playedUci: String,
    recordedUci: String?
): ExploreMoveAction = when {
    currentIndex >= totalMoves -> ExploreMoveAction.PLAY
    recordedUci != null && playedUci == recordedUci ->
        ExploreMoveAction.ADVANCE_RECORDED
    else -> ExploreMoveAction.CONFIRM_REPLACE
}

/**
 * Chess.com-style automatic Player POV for one game: returns true when
 * [user] played Black (board flipped, Black at the bottom), false when
 * they played White, and null when the account is not identifiable from
 * the given usernames (callers then default to White POV). Matching is
 * trimmed and case-insensitive. This is display orientation only — it
 * never mutates the position, PGN, notation or analysis.
 */
internal fun chessComPovFlipped(user: String, whiteUsername: String, blackUsername: String): Boolean? {
    val name = user.trim()
    if (name.isEmpty()) return null
    return when {
        name.equals(blackUsername.trim(), ignoreCase = true) -> true
        name.equals(whiteUsername.trim(), ignoreCase = true) -> false
        else -> null
    }
}

/**
 * Expected-points outcome band for the Great-move outcome-swing rule,
 * from the mover's perspective: 0 = losing (<0.40), 1 = equal
 * (0.40-0.60), 2 = winning (>0.60). Our own symmetric thresholds;
 * Chess.com publishes that its winning/equal/losing thresholds vary
 * by rating, but not the values.
 */
internal fun outcomeBand(expectedPoints: Double): Int = when {
    expectedPoints < 0.40 -> 0
    expectedPoints <= 0.60 -> 1
    else -> 2
}

/**
 * Base classification from expected-points loss, using the cutoffs
 * Chess.com publishes for Classification V2 (Excellent <= 0.02,
 * Good <= 0.05, Inaccuracy <= 0.10, Mistake <= 0.20, Blunder above;
 * a zero loss is a Best-equivalent outcome), widened by [factor] so
 * lower-rated players get the same generosity Chess.com describes.
 * The engine's actual top move is labelled Best by the caller; the
 * expected-points curve feeding this is our own logistic model, not
 * Chess.com's proprietary one.
 */
internal fun expectedBandLabel(expectedLoss: Double, factor: Double): String = when {
    expectedLoss <= 0.0 -> "Best"
    expectedLoss <= 0.02 * factor -> "Excellent"
    expectedLoss <= 0.05 * factor -> "Good"
    expectedLoss <= 0.10 * factor -> "Inaccuracy"
    expectedLoss <= 0.20 * factor -> "Mistake"
    else -> "Blunder"
}

data class ChessUiState(
    val game: LoadedGame? = null,
    val gameLabels: List<String> = emptyList(),
    val gameIndex: Int = 0,
    val currentIndex: Int = 0,
    val scanPreviewIndex: Int? = null,
    val flipped: Boolean = false,
    /**
     * The user's manually selected board POV, remembered across games and
     * launches (persisted in board_settings). A Chess.com pick overrides
     * [flipped] for that game alone via automatic account-colour detection
     * without changing this preference; manual flips update both.
     */
    val preferredFlipped: Boolean = false,
    /**
     * Chess.com account whose side the board should open from for the
     * current pick. Blank for sample, pasted and file games, which open
     * from the remembered manual POV instead.
     */
    val perspectiveUsername: String = "",
    /**
     * Chess.com profile avatar URLs for the current game's White/Black
     * players, fetched at import for the board player strips and the
     * Summary player cards. Blank for pasted/file/sample games (the UI
     * falls back to the colour disc / initial tile). Display only — never
     * written into the PGN headers.
     */
    val whiteAvatarUrl: String = "",
    val blackAvatarUrl: String = "",
    val selectedSquare: Int = -1,
    /**
     * A board-explored alternative move (by UCI/SAN) that would replace
     * the recorded continuation, waiting for the user's confirmation.
     * Blank when nothing is pending. Set only mid-game (see
     * [exploreMoveAction]); cleared on navigation, game change, confirm
     * or cancel.
     */
    val pendingReplaceUci: String = "",
    val pendingReplaceSan: String = "",
    val pendingReplaceCount: Int = 0,
    val autoAnalyze: Boolean = true,
    val soundEnabled: Boolean = true,
    val showArrows: Boolean = true,
    val animateMoves: Boolean = true,
    val preset: AnalysisPreset = AnalysisPreset.BALANCED,
    val engineStatus: String = "Native Stockfish not started",
    val isSearching: Boolean = false,
    val isScanning: Boolean = false,
    val scanProgressText: String = "",
    val scanCurrent: Int = 0,
    val scanTotal: Int = 0,
    val currentEvalText: String = "—",
    val currentBestText: String = "—",
    val currentPvText: String = "",
    val liveDepth: Int = 0,
    val liveNodes: Long? = null,
    val liveNps: Int? = null,
    val analyses: Map<Int, PositionAnalysis> = emptyMap(),
    val moveLabels: Map<Int, MoveLabel> = emptyMap(),
    val summaryText: String = "",
    val message: String = "",
    val chessComUsername: String = "",
    val chessComGames: List<ChessComGameSummary> = emptyList(),
    val isLoadingChessCom: Boolean = false,
    val chessComError: String = "",
    /**
     * Games kept in local storage (internal app storage) after being
     * imported/reviewed, most recent first. The landing screen lists
     * these under "Recent reviews" so a reviewed game is one tap away
     * again — even after the app was closed or the process killed.
     */
    val storedGames: List<StoredGameSummary> = emptyList(),
    /**
     * The user's linked Chess.com account (public username only — no
     * password is ever asked for or stored). When set, the app loads
     * that account's latest games automatically on open.
     */
    val linkedChessComUsername: String = "",
    val linkedAvatarUrl: String = "",
    val linkedProfileUrl: String = ""
) {
    val displayIndex: Int
        get() = scanPreviewIndex ?: currentIndex
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = StockfishEngine(application)

    private val boardPrefs = application.getSharedPreferences("board_settings", 0)

    // Reviewed games + linked account live in internal storage so they
    // survive the app/process being closed. Loading is guarded: a
    // missing or corrupt store simply starts with an empty library.
    private val reviewedStore = ReviewedGamesStore(
        File(application.filesDir, "reviewed_games/library.txt")
    )
    private val initialLibrary: StoredLibrary =
        runCatching { reviewedStore.load() }.getOrDefault(StoredLibrary())

    private val _uiState = MutableStateFlow(
        ChessUiState(
            flipped = boardPrefs.getBoolean("pov_flipped", false),
            preferredFlipped = boardPrefs.getBoolean("pov_flipped", false),
            soundEnabled = boardPrefs.getBoolean("sound_enabled", true),
            showArrows = boardPrefs.getBoolean("show_arrows", true),
            animateMoves = boardPrefs.getBoolean("animate_moves", true),
            chessComUsername = initialLibrary.linkedUsername,
            storedGames = initialLibrary.games.map { it.summary() },
            linkedChessComUsername = initialLibrary.linkedUsername,
            linkedAvatarUrl = initialLibrary.linkedAvatarUrl,
            linkedProfileUrl = initialLibrary.linkedProfileUrl
        )
    )
    val uiState: StateFlow<ChessUiState> = _uiState

    private var parsedGames: List<PgnGame> = emptyList()
    private val positionAnalyses = mutableMapOf<Int, PositionAnalysis>()
    private val moveLabels = mutableMapOf<Int, MoveLabel>()

    private var currentJob: Job? = null
    private var scanJob: Job? = null
    private var generation = 0

    // Local-storage mirror: full stored records (PGN + cached analysis),
    // the linked account, and the last session to restore on next launch.
    private val libraryGames: MutableList<StoredGame> = initialLibrary.games.toMutableList()
    private var lastGameId: String = initialLibrary.lastGameId
    private var lastPly: Int = initialLibrary.lastPly
    private var currentGameSource: String = "Imported game"
    private var restoringSession: Boolean = false
    private var suppressNextPersist: Boolean = false
    private val saveMutex = Mutex()
    private var navSaveJob: Job? = null

    init {
        restoreLastSession()
    }

    // On launch (including after the process was killed while the app
    // was in the background) the app restores the last reviewed game at
    // the ply it was left on, with its cached analysis — no re-scan, no
    // crash, nothing lost. A linked Chess.com account also refreshes
    // its latest games in the background so they are listed on open.
    private fun restoreLastSession() {
        val linked = initialLibrary.linkedUsername.trim()
        if (linked.isNotBlank()) {
            fetchChessComGames(linked)
        }
        val record = libraryGames.firstOrNull { it.id == lastGameId } ?: return
        installStoredGame(record, "Welcome back — restored your last review.", record.currentPly)
    }

    /**
     * Reopens a stored game exactly as it was left: PGN, board POV,
     * position and every cached Stockfish analysis/label, so navigating
     * needs no engine until a missing position is opened.
     */
    private fun installStoredGame(record: StoredGame, message: String, ply: Int) {
        viewModelScope.launch {
            val restored = withContext(Dispatchers.IO) {
                runCatching { PgnParser.parseGames(record.pgn) }.getOrNull()?.firstOrNull()
            } ?: return@launch
            parsedGames = listOf(restored)
            currentGameSource = record.source.ifBlank { "Reviewed game" }
            restoringSession = true
            selectParsedGame(
                index = 0,
                autoAnalyzeCurrent = false,
                message = message,
                perspectiveUsername = record.perspectiveUsername.takeIf { it.isNotBlank() },
                initialFlipped = record.flipped
            )
            positionAnalyses.clear()
            positionAnalyses.putAll(record.analyses)
            moveLabels.clear()
            moveLabels.putAll(record.labels)
            val loaded = _uiState.value.game
            _uiState.update {
                it.copy(
                    analyses = record.analyses,
                    moveLabels = record.labels,
                    summaryText = record.summaryText.ifBlank {
                        loaded?.let { game -> buildSummary(game) }.orEmpty()
                    }
                )
            }
            restoringSession = false
            lastGameId = record.id
            lastPly = ply.coerceIn(0, record.moveCount)
            goTo(lastPly)
            fetchStoredGameAvatars(record)
            saveLibraryAsync()
        }
    }

    /** Reopens a game from "Recent reviews" on the landing screen. */
    fun openStoredGame(id: String) {
        val record = libraryGames.firstOrNull { it.id == id } ?: return
        installStoredGame(record, "Reopened ${record.title}.", record.currentPly)
    }

    /** Removes a game from local storage (and unloads it if it is open). */
    fun deleteStoredGame(id: String) {
        val removed = libraryGames.removeAll { it.id == id }
        if (!removed) return
        if (lastGameId == id) {
            lastGameId = libraryGames.firstOrNull()?.id.orEmpty()
            lastPly = libraryGames.firstOrNull()?.currentPly ?: 0
        }
        _uiState.update { it.copy(storedGames = libraryGames.map { game -> game.summary() }) }
        val currentPgnId = _uiState.value.game?.let { game ->
            runCatching {
                storedGameIdForPgn(
                    PgnParser.toPgn(
                        PgnGame(game.headers, game.startPosition, game.moves, game.sans, game.result, game.clocks)
                    )
                )
            }.getOrNull()
        }
        if (currentPgnId == id) {
            suppressNextPersist = true
            unloadGame()
            suppressNextPersist = false
        }
        saveLibraryAsync()
    }

    private fun fetchStoredGameAvatars(record: StoredGame) {
        fetchChessComAvatars(
            ChessComGameSummary(
                pgn = record.pgn,
                whiteUsername = record.whiteUsername,
                blackUsername = record.blackUsername,
                whiteRating = null,
                blackRating = null,
                whiteResult = "",
                blackResult = "",
                timeClass = "",
                rated = false,
                endTimeSec = record.reviewedAtMs / 1000
            ),
            record.perspectiveUsername
        )
    }

    /**
     * Persists the currently loaded game (PGN + cached analysis so far)
     * into local storage and remembers it as the last session. Called on
     * import, during/after scans, on navigation and on move edits, so
     * leaving the app at any moment loses nothing. Never throws.
     */
    private fun persistSession(updateTimestamp: Boolean = false, writeNow: Boolean = true) {
        if (restoringSession || suppressNextPersist) return
        val state = _uiState.value
        val game = state.game
        if (game == null) {
            saveLibraryAsync()
            return
        }
        val pgnText = runCatching {
            PgnParser.toPgn(
                PgnGame(game.headers, game.startPosition, game.moves, game.sans, game.result, game.clocks)
            )
        }.getOrNull() ?: return
        val id = storedGameIdForPgn(pgnText)
        val existing = libraryGames.firstOrNull { it.id == id }
        val record = StoredGame(
            id = id,
            title = game.title,
            whiteUsername = game.headers["White"]?.trim().orEmpty(),
            blackUsername = game.headers["Black"]?.trim().orEmpty(),
            result = game.result,
            source = currentGameSource,
            perspectiveUsername = state.perspectiveUsername,
            flipped = state.flipped,
            currentPly = state.currentIndex,
            moveCount = game.moves.size,
            reviewedAtMs = if (!updateTimestamp && existing != null) {
                existing.reviewedAtMs
            } else {
                System.currentTimeMillis()
            },
            pgn = pgnText,
            analyses = positionAnalyses.toMap(),
            labels = moveLabels.toMap(),
            summaryText = state.summaryText
        )
        libraryGames.removeAll { it.id == id }
        libraryGames.add(0, record)
        while (libraryGames.size > MAX_STORED_GAMES) {
            libraryGames.removeAt(libraryGames.lastIndex)
        }
        lastGameId = id
        lastPly = record.currentPly
        _uiState.update { it.copy(storedGames = libraryGames.map { stored -> stored.summary() }) }
        saveLibraryAsync(writeNow = writeNow)
    }

    private fun saveLibraryAsync(writeNow: Boolean = true) {
        val linked = _uiState.value
        val snapshot = StoredLibrary(
            games = libraryGames.toList(),
            linkedUsername = linked.linkedChessComUsername,
            linkedAvatarUrl = linked.linkedAvatarUrl,
            linkedProfileUrl = linked.linkedProfileUrl,
            lastGameId = lastGameId,
            lastPly = lastPly
        )
        if (writeNow) {
            navSaveJob?.cancel()
            navSaveJob = null
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    saveMutex.withLock { reviewedStore.save(snapshot) }
                }
            }
        } else {
            // Navigation taps only move the saved ply: debounce the file
            // write briefly instead of rewriting the library per tap.
            navSaveJob?.cancel()
            navSaveJob = viewModelScope.launch {
                kotlinx.coroutines.delay(900)
                withContext(Dispatchers.IO) {
                    runCatching {
                        saveMutex.withLock { reviewedStore.save(snapshot) }
                    }
                }
            }
        }
    }

    /**
     * Links a Chess.com account by its public username. Chess.com's
     * public API needs no password (and none is ever asked for): the
     * profile is fetched and checked, the username/avatar are stored
     * locally, and the account's latest games are loaded right away and
     * again automatically on every later open.
     */
    fun linkChessComAccount(username: String) {
        val user = username.trim().trimStart('@')
        if (user.isBlank()) {
            _uiState.update { it.copy(chessComError = "Enter your Chess.com username.") }
            return
        }
        if (user.length > 30 || user.any { it.isWhitespace() }) {
            _uiState.update { it.copy(chessComError = "That does not look like a Chess.com username.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingChessCom = true, chessComError = "", chessComUsername = user)
            }
            try {
                val profile = withContext(Dispatchers.IO) { ChessComClient.fetchProfile(user) }
                _uiState.update {
                    it.copy(
                        linkedChessComUsername = profile.username,
                        linkedAvatarUrl = profile.avatarUrl,
                        linkedProfileUrl = profile.profileUrl,
                        chessComUsername = profile.username,
                        message = "Linked Chess.com account @${profile.username}."
                    )
                }
                saveLibraryAsync()
                fetchChessComGames(profile.username)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingChessCom = false,
                        chessComError = "Could not link @$user — check the username and your connection. (${e.message ?: "network error"})"
                    )
                }
            }
        }
    }

    /** Dialog submit: links when the name differs, otherwise just refetches. */
    fun submitChessComUsername(username: String) {
        val user = username.trim().trimStart('@')
        val linked = _uiState.value.linkedChessComUsername.trim()
        if (user.isBlank()) {
            _uiState.update { it.copy(chessComError = "Enter your Chess.com username.") }
        } else if (user.equals(linked, ignoreCase = true)) {
            fetchChessComGames(user)
        } else {
            linkChessComAccount(user)
        }
    }

    /** Unlinks the Chess.com account and forgets it from local storage. */
    fun unlinkChessComAccount() {
        _uiState.update {
            it.copy(
                linkedChessComUsername = "",
                linkedAvatarUrl = "",
                linkedProfileUrl = "",
                chessComGames = emptyList(),
                chessComError = "",
                message = "Chess.com account unlinked."
            )
        }
        saveLibraryAsync()
    }

    fun importText(
        text: String,
        source: String,
        perspectiveUsername: String = "",
        initialFlipped: Boolean? = null,
        headerOverrides: Map<String, String> = emptyMap()
    ) {
        try {
            currentGameSource = when {
                source.equals("file", ignoreCase = true) -> "Opened file"
                source.equals("sample game", ignoreCase = true) -> "Sample game"
                source.contains("chess.com", ignoreCase = true) -> source
                else -> "Pasted PGN"
            }
            parsedGames = PgnParser.parseGames(text)
            val message = if (parsedGames.size > 1) {
                "Loaded ${parsedGames.size} games from $source. Showing Game 1."
            } else {
                "Loaded game from $source."
            }
            selectParsedGame(
                index = 0,
                autoAnalyzeCurrent = true,
                message = message,
                perspectiveUsername = perspectiveUsername,
                initialFlipped = initialFlipped,
                headerOverrides = headerOverrides
            )
        } catch (e: Exception) {
            setMessage("Import failed: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    fun importUri(uri: Uri) {
        try {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: throw IllegalArgumentException("Could not open the selected file")
            importText(text, "file")
        } catch (e: Exception) {
            setMessage("Import failed: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    fun loadSample() {
        importText(PgnParser.SAMPLE_PGN, "sample game")
    }

    fun fetchChessComGames(username: String) {
        val user = username.trim()
        if (user.isBlank()) {
            _uiState.update { it.copy(chessComError = "Enter a Chess.com username.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingChessCom = true, chessComError = "", chessComUsername = user)
            }
            try {
                val games = withContext(Dispatchers.IO) { ChessComClient.fetchLatestGames(user) }
                _uiState.update {
                    it.copy(
                        isLoadingChessCom = false,
                        chessComGames = games,
                        chessComError = if (games.isEmpty()) "No games found for $user." else ""
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingChessCom = false,
                        chessComError = "Could not load games: ${e.message ?: "network error"}"
                    )
                }
            }
        }
    }

    fun importChessComGame(game: ChessComGameSummary) {
        val searchedUser = _uiState.value.chessComUsername.trim()
            .ifBlank { _uiState.value.linkedChessComUsername.trim() }
        // The picked Chess.com game opens from the searched player's side:
        // White at the bottom when they played White, Black at the bottom
        // when they played Black — detected independently for every picked
        // game from that game's summary usernames. Unidentifiable accounts
        // fall back to the PGN headers in selectParsedGame, then White POV.
        val initialFlipped = chessComPovFlipped(searchedUser, game.whiteUsername, game.blackUsername)
        // Guarantee both players' usernames (and ratings) are on the game
        // for the board player strips, even if the PGN omits a header.
        // Only missing/blank headers are filled; the PGN itself is untouched.
        val headerOverrides = mutableMapOf<String, String>()
        if (game.whiteUsername.isNotBlank()) headerOverrides["White"] = game.whiteUsername.trim()
        if (game.blackUsername.isNotBlank()) headerOverrides["Black"] = game.blackUsername.trim()
        game.whiteRating?.takeIf { it > 0 }?.let { headerOverrides["WhiteElo"] = it.toString() }
        game.blackRating?.takeIf { it > 0 }?.let { headerOverrides["BlackElo"] = it.toString() }
        _uiState.update { it.copy(chessComGames = emptyList(), chessComError = "") }
        importText(
            text = game.pgn,
            source = if (searchedUser.isNotBlank()) "chess.com (@$searchedUser)" else "chess.com",
            perspectiveUsername = searchedUser,
            initialFlipped = initialFlipped,
            headerOverrides = headerOverrides
        )
        fetchChessComAvatars(game, searchedUser)
    }

    /**
     * Fetches both players' Chess.com profile avatars in the background
     * and publishes them to the UI state. Applied only while the same
     * game is still loaded (generation guard), so a late response can
     * never paint another game's avatars onto the board.
     */
    private fun fetchChessComAvatars(game: ChessComGameSummary, searchedUser: String) {
        val loadedGeneration = generation
        viewModelScope.launch(Dispatchers.IO) {
            fun avatarFor(username: String): String =
                username.trim()
                    .takeIf { it.isNotBlank() }
                    ?.let { name -> runCatching { ChessComClient.fetchAvatarUrl(name) }.getOrNull() }
                    .orEmpty()
            val whiteAvatar = avatarFor(game.whiteUsername)
            val blackAvatar = avatarFor(game.blackUsername)
            if (whiteAvatar.isBlank() && blackAvatar.isBlank()) return@launch
            withContext(Dispatchers.Main) {
                if (generation != loadedGeneration) return@withContext
                val current = _uiState.value
                val currentGame = current.game ?: return@withContext
                val whiteMatches = currentGame.headers["White"]?.equals(game.whiteUsername.trim(), ignoreCase = true) == true
                val blackMatches = currentGame.headers["Black"]?.equals(game.blackUsername.trim(), ignoreCase = true) == true
                val samePerspective = current.perspectiveUsername.equals(searchedUser, ignoreCase = true)
                if ((whiteMatches && blackMatches) || samePerspective) {
                    _uiState.update {
                        it.copy(
                            whiteAvatarUrl = whiteAvatar,
                            blackAvatarUrl = blackAvatar
                        )
                    }
                }
            }
        }
    }

    fun clearChessComGames() {
        _uiState.update { it.copy(chessComGames = emptyList(), chessComError = "") }
    }

    fun selectGame(index: Int) {
        if (index !in parsedGames.indices) return
        selectParsedGame(index, autoAnalyzeCurrent = true, message = "Loaded ${parsedGames[index].title}.")
    }

    fun setPreset(preset: AnalysisPreset) {
        _uiState.update { it.copy(preset = preset) }
    }

    fun setAutoAnalyze(enabled: Boolean) {
        _uiState.update { it.copy(autoAnalyze = enabled) }
        if (enabled) analyzeCurrent()
    }

    fun setSoundEnabled(enabled: Boolean) {
        boardPrefs.edit().putBoolean("sound_enabled", enabled).apply()
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun setShowArrows(shown: Boolean) {
        boardPrefs.edit().putBoolean("show_arrows", shown).apply()
        _uiState.update { it.copy(showArrows = shown) }
    }

    fun setAnimateMoves(enabled: Boolean) {
        boardPrefs.edit().putBoolean("animate_moves", enabled).apply()
        _uiState.update { it.copy(animateMoves = enabled) }
    }

    fun toggleFlip() {
        val newFlipped = !_uiState.value.flipped
        // Manual POV switches are the remembered preference: persist them
        // so the choice survives reloads and applies to the next
        // paste/file/sample game. Chess.com auto-detection does not write
        // here — it only orients the current game.
        boardPrefs.edit().putBoolean("pov_flipped", newFlipped).apply()
        _uiState.update { it.copy(flipped = newFlipped, preferredFlipped = newFlipped) }
    }

    fun unloadGame() {
        // Leaving the review keeps the game (and how far the scan got) in
        // local storage, so it can be reopened from Recent reviews and is
        // still there after the app is closed.
        persistSession()
        scanJob?.cancel()
        currentJob?.cancel()
        _uiState.update { st ->
            ChessUiState(
                flipped = st.preferredFlipped,
                preferredFlipped = st.preferredFlipped,
                perspectiveUsername = "",
                preset = st.preset,
                autoAnalyze = st.autoAnalyze,
                soundEnabled = st.soundEnabled,
                showArrows = st.showArrows,
                animateMoves = st.animateMoves,
                chessComUsername = st.chessComUsername,
                chessComGames = st.chessComGames,
                storedGames = libraryGames.map { it.summary() },
                linkedChessComUsername = st.linkedChessComUsername,
                linkedAvatarUrl = st.linkedAvatarUrl,
                linkedProfileUrl = st.linkedProfileUrl,
                engineStatus = st.engineStatus
            )
        }
        currentGameSource = "Imported game"
    }

    fun goToStart() = goTo(0)

    fun goForward() = goTo(_uiState.value.currentIndex + 1)

    fun goTo(index: Int) {
        val state = _uiState.value
        val game = state.game ?: return
        val target = index.coerceIn(0, game.moves.size)
        val wasScanning = state.isScanning
        scanJob?.cancel()
        currentJob?.cancel()
        generation++
        _uiState.update {
            it.copy(
                currentIndex = target,
                scanPreviewIndex = null,
                isScanning = false,
                isSearching = false,
                scanProgressText = if (wasScanning) "Scan stopped" else it.scanProgressText,
                selectedSquare = -1,
                pendingReplaceUci = "",
                pendingReplaceSan = "",
                pendingReplaceCount = 0
            )
        }
        syncCurrentTexts(target)
        // Remember where the review was left, so reopening (here or after
        // a relaunch) lands on this ply again.
        persistSession(writeNow = false)
        if (_uiState.value.autoAnalyze && positionAnalyses[target] == null) {
            analyzeCurrent()
        }
    }

    fun selectSquare(square: Int) {
        val state = _uiState.value
        if (state.isScanning) return
        val game = state.game ?: return
        val index = state.currentIndex
        val position = game.positions[index]
        val selected = state.selectedSquare

        if (selected >= 0) {
            val candidates = position.legalMoves().filter { it.from == selected && it.to == square }
            if (candidates.isNotEmpty()) {
                val move = candidates.sortedBy { promotionPreference(it.promotion) }.first()
                when (
                    exploreMoveAction(
                        currentIndex = index,
                        totalMoves = game.moves.size,
                        playedUci = move.uci(),
                        recordedUci = game.moves.getOrNull(index)?.uci()
                    )
                ) {
                    // Replaying the recorded move just steps forward; the
                    // recorded continuation stays intact.
                    ExploreMoveAction.ADVANCE_RECORDED -> goTo(index + 1)
                    // Mid-game alternative: never silently discard the rest
                    // of the game — ask first (the UI shows the dialog).
                    ExploreMoveAction.CONFIRM_REPLACE -> _uiState.update {
                        it.copy(
                            selectedSquare = -1,
                            pendingReplaceUci = move.uci(),
                            pendingReplaceSan = position.toSan(move),
                            pendingReplaceCount = game.moves.size - index
                        )
                    }
                    ExploreMoveAction.PLAY -> makeMove(move)
                }
                return
            }
        }

        val piece = position.pieceAt(square)
        _uiState.update {
            it.copy(selectedSquare = if (piece?.color == position.turn) square else -1)
        }
    }

    /** User confirmed replacing the recorded continuation with the pending explored move. */
    fun confirmPendingReplace() {
        val uci = _uiState.value.pendingReplaceUci
        _uiState.update {
            it.copy(pendingReplaceUci = "", pendingReplaceSan = "", pendingReplaceCount = 0)
        }
        val move = Move.parseUci(uci) ?: return
        makeMove(move)
    }

    /** User declined the replacement; the recorded game is untouched. */
    fun cancelPendingReplace() {
        _uiState.update {
            it.copy(pendingReplaceUci = "", pendingReplaceSan = "", pendingReplaceCount = 0)
        }
    }

    fun analyzeCurrent() {
        val state = _uiState.value
        val game = state.game ?: return
        val index = state.currentIndex
        if (positionAnalyses.containsKey(index)) {
            syncCurrentTexts(index)
            setMessage("Showing cached Stockfish analysis.")
            return
        }
        scanJob?.cancel()
        currentJob?.cancel()
        val gen = ++generation
        val preset = state.preset
        currentJob = viewModelScope.launch {
            runSearchForPosition(game, index, preset, gen)
        }
    }

    fun analyzeGame() {
        val state = _uiState.value
        val game = state.game ?: return
        scanJob?.cancel()
        currentJob?.cancel()
        val gen = ++generation
        val preset = state.preset
        // The board stays on the ply the user is viewing for the whole scan,
        // exactly like Chess.com Game Review: the engine works through the
        // positions silently and only the progress strip moves.
        val anchoredIndex = state.currentIndex
        // Guarantee the full scan finishes in under a minute however long the
        // game is: split a 48s budget across all positions, never exceeding
        // the preset's own per-move cap. Positions that reach the preset
        // depth sooner simply finish sooner.
        val perPositionMs = minOf(
            preset.movetimeMs,
            maxOf(60L, 48_000L / game.positions.size)
        )
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    isSearching = true,
                    scanPreviewIndex = null,
                    scanProgressText = "Scanning 0/${game.positions.size} (${preset.label})",
                    scanCurrent = 0,
                    scanTotal = game.positions.size,
                    engineStatus = "Starting native Stockfish\u2026",
                    message = "Scanning with Stockfish ${preset.label}\u2026"
                )
            }
            val fenCache = HashMap<String, PositionAnalysis>()
            try {
                engine.ensureStarted()
                for (index in game.positions.indices) {
                    ensureActive()
                    if (gen != generation) return@launch
                    _uiState.update {
                        it.copy(
                            scanProgressText = "Scanning ${index + 1}/${game.positions.size} (${preset.label})",
                            scanCurrent = index + 1,
                            scanTotal = game.positions.size,
                            engineStatus = "Stockfish ready"
                        )
                    }
                    val fen = game.positions[index].toFen()
                    val existing = positionAnalyses[index]
                    val analysis = when {
                        fenCache.containsKey(fen) -> fenCache.getValue(fen)
                        existing != null && existing.depth >= preset.depth -> existing
                        else -> try {
                            searchPosition(game, index, preset, perPositionMs) { info ->
                                if (gen == generation) updateLiveInfo(index, game.positions[index], info)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // One bad position (e.g. an engine timeout) must
                            // not abort the whole scan; the next position
                            // restarts the engine if needed.
                            null
                        }
                    }
                    if (analysis != null) {
                        fenCache[fen] = analysis
                        positionAnalyses[index] = analysis
                        computeMoveLabels(game)
                        _uiState.update {
                            it.copy(
                                analyses = positionAnalyses.toMap(),
                                moveLabels = moveLabels.toMap(),
                                summaryText = buildSummary(game)
                            )
                        }
                        // Save scan progress as it grows, so closing the
                        // app mid-scan keeps everything analysed so far.
                        if (index % 5 == 4 || index == game.positions.lastIndex) persistSession()
                        if (index == anchoredIndex) syncCurrentTexts(index)
                    }
                }
                computeMoveLabels(game)
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        isSearching = false,
                        scanPreviewIndex = null,
                        scanProgressText = "Scan complete",
                        scanCurrent = game.positions.size,
                        scanTotal = game.positions.size,
                        analyses = positionAnalyses.toMap(),
                        moveLabels = moveLabels.toMap(),
                        summaryText = buildSummary(game),
                        message = "Game scanned with native Stockfish (${preset.label})."
                    )
                }
                persistSession()
                syncCurrentTexts(anchoredIndex)
            } catch (e: CancellationException) {
                if (gen == generation) {
                    computeMoveLabels(game)
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            isSearching = false,
                            scanPreviewIndex = null,
                            scanProgressText = "Scan stopped",
                            analyses = positionAnalyses.toMap(),
                            moveLabels = moveLabels.toMap(),
                            summaryText = buildSummary(game),
                            message = "Scan stopped."
                        )
                    }
                    persistSession()
                    syncCurrentTexts(anchoredIndex)
                }
                throw e
            } catch (e: Exception) {
                if (gen == generation) {
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            isSearching = false,
                            scanPreviewIndex = null,
                            engineStatus = "Stockfish unavailable",
                            message = e.message ?: "Stockfish failed: ${e.javaClass.simpleName}"
                        )
                    }
                    syncCurrentTexts(anchoredIndex)
                }
            }
        }
    }

    fun stopAnalysis() {
        persistSession()
        scanJob?.cancel()
        currentJob?.cancel()
        engine.stop()
        _uiState.update {
            it.copy(
                isScanning = false,
                isSearching = false,
                scanPreviewIndex = null,
                scanProgressText = "Scan stopped"
            )
        }
    }

    fun setMessage(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    override fun onCleared() {
        scanJob?.cancel()
        currentJob?.cancel()
        engine.shutdown()
        super.onCleared()
    }

    private suspend fun runSearchForPosition(
        game: LoadedGame,
        index: Int,
        preset: AnalysisPreset,
        gen: Int
    ) {
        _uiState.update {
            it.copy(
                isSearching = true,
                engineStatus = "Starting native Stockfish…",
                message = "Analyzing position…"
            )
        }
        try {
            engine.ensureStarted()
            if (gen != generation) return
            _uiState.update { it.copy(engineStatus = "Stockfish ready") }
            val analysis = searchPosition(game, index, preset) { info ->
                if (gen == generation) updateLiveInfo(index, game.positions[index], info)
            }
            if (gen != generation) return
            positionAnalyses[index] = analysis
            computeMoveLabels(game)
            _uiState.update {
                it.copy(
                    analyses = positionAnalyses.toMap(),
                    moveLabels = moveLabels.toMap(),
                    summaryText = buildSummary(game),
                    isSearching = false
                )
            }
            persistSession()
            syncCurrentTexts(index)
        } catch (e: CancellationException) {
            if (gen == generation) {
                _uiState.update { it.copy(isSearching = false) }
            }
            throw e
        } catch (e: Exception) {
            if (gen == generation) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        engineStatus = "Stockfish unavailable",
                        message = e.message ?: "Stockfish failed: ${e.javaClass.simpleName}"
                    )
                }
            }
        }
    }

    private suspend fun searchPosition(
        game: LoadedGame,
        index: Int,
        preset: AnalysisPreset,
        movetimeOverrideMs: Long? = null,
        onInfo: (EngineInfo) -> Unit = {}
    ): PositionAnalysis {
        val position = game.positions[index]
        when (position.status()) {
            GameStatus.CHECKMATE -> {
                val evalWhite = if (position.turn == Color.WHITE) -100_000 else 100_000
                val mateWhite = if (position.turn == Color.WHITE) -1 else 1
                return PositionAnalysis(
                    fen = position.toFen(),
                    evalWhiteCp = evalWhite,
                    mateWhite = mateWhite,
                    bestMove = null,
                    bestSan = null,
                    pvSan = emptyList(),
                    depth = 0,
                    nodes = null,
                    nps = null
                )
            }
            GameStatus.STALEMATE,
            GameStatus.DRAW -> {
                return PositionAnalysis(
                    fen = position.toFen(),
                    evalWhiteCp = 0,
                    mateWhite = null,
                    bestMove = null,
                    bestSan = null,
                    pvSan = emptyList(),
                    depth = 0,
                    nodes = null,
                    nps = null
                )
            }
            GameStatus.ONGOING -> Unit
        }

        // MultiPV 2 provides the runner-up line: objective proof behind
        // "Great" (only-move) classification. Runner-up info is captured
        // here and kept out of the live UI callback.
        var secondInfo: EngineInfo? = null
        val result = engine.search(
            SearchRequest(
                fen = position.toFen(),
                depth = preset.depth,
                movetimeMs = movetimeOverrideMs ?: preset.movetimeMs,
                multiPv = 2
            )
        ) { info ->
            if (info.multiPv == 2) {
                val current = secondInfo
                if (current == null || info.depth >= current.depth) {
                    secondInfo = info
                }
            } else {
                onInfo(info)
            }
        }
        val info = result.lastInfo
        val turnIsWhite = position.turn == Color.WHITE
        val pvSans = pvToSan(position, info?.pv?.takeIf { it.isNotEmpty() } ?: result.bestMove?.let { listOf(it) } ?: emptyList())
        return PositionAnalysis(
            fen = position.toFen(),
            evalWhiteCp = scoreToWhiteCp(info?.score, turnIsWhite),
            mateWhite = scoreToWhiteMate(info?.score, turnIsWhite),
            bestMove = result.bestMove,
            bestSan = result.bestMove?.let { bestSanFor(position, it) },
            pvSan = pvSans,
            depth = info?.depth ?: preset.depth,
            nodes = info?.nodes,
            nps = info?.nps,
            secondEvalWhiteCp = scoreToWhiteCp(secondInfo?.score, turnIsWhite),
            secondMateWhite = scoreToWhiteMate(secondInfo?.score, turnIsWhite),
            pvUci = info?.pv ?: emptyList()
        )
    }

    private fun updateLiveInfo(index: Int, position: Position, info: EngineInfo) {
        if (_uiState.value.displayIndex != index) return
        val turnIsWhite = position.turn == Color.WHITE
        val evalCp = scoreToWhiteCp(info.score, turnIsWhite)
        val mateWhite = scoreToWhiteMate(info.score, turnIsWhite)
        _uiState.update {
            it.copy(
                currentEvalText = formatEval(evalCp, mateWhite),
                currentPvText = pvToSan(position, info.pv).joinToString(" "),
                liveDepth = info.depth,
                liveNodes = info.nodes,
                liveNps = info.nps
            )
        }
    }

    private fun selectParsedGame(
        index: Int,
        autoAnalyzeCurrent: Boolean,
        message: String?,
        perspectiveUsername: String? = null,
        initialFlipped: Boolean? = null,
        headerOverrides: Map<String, String> = emptyMap()
    ) {
        val rawPgn = parsedGames.getOrNull(index) ?: return
        scanJob?.cancel()
        currentJob?.cancel()
        generation++
        positionAnalyses.clear()
        moveLabels.clear()
        val pgn = rawPgn.withMissingHeaders(headerOverrides)
        if (pgn !== rawPgn) {
            parsedGames = parsedGames.toMutableList().also { it[index] = pgn }
        }
        val loaded = LoadedGame.fromPgn(pgn)
        val effectivePerspective =
            (perspectiveUsername ?: _uiState.value.perspectiveUsername).trim()
        // POV precedence for this pick, detected independently per game:
        // 1) explicit Chess.com summary detection, 2) header detection for
        // the perspective account (unknown account -> White POV), 3) the
        // remembered manual POV for paste/file/sample games.
        val effectiveFlipped = when {
            initialFlipped != null -> initialFlipped
            effectivePerspective.isNotBlank() -> flippedForPerspective(pgn, effectivePerspective)
            else -> _uiState.value.preferredFlipped
        }
        _uiState.update {
            it.copy(
                game = loaded,
                gameLabels = parsedGames.mapIndexed { gameIndex, game -> "Game ${gameIndex + 1}: ${game.title}" },
                gameIndex = index,
                flipped = effectiveFlipped,
                perspectiveUsername = effectivePerspective,
                currentIndex = 0,
                scanPreviewIndex = null,
                whiteAvatarUrl = "",
                blackAvatarUrl = "",
                selectedSquare = -1,
                pendingReplaceUci = "",
                pendingReplaceSan = "",
                pendingReplaceCount = 0,
                isScanning = false,
                isSearching = false,
                scanProgressText = "",
                scanCurrent = 0,
                scanTotal = 0,
                analyses = emptyMap(),
                moveLabels = emptyMap(),
                summaryText = "",
                currentEvalText = "—",
                currentBestText = "—",
                currentPvText = "",
                liveDepth = 0,
                liveNodes = null,
                liveNps = null,
                engineStatus = if (engine.isBinaryPresent()) {
                    "Stockfish binary found"
                } else {
                    "Stockfish binary missing in this build"
                },
                message = message ?: "Loaded ${loaded.title}."
            )
        }
        // Keep the imported game in local storage right away (unless this
        // load is itself a restore, which manages persistence separately).
        persistSession(updateTimestamp = true)
        if (autoAnalyzeCurrent && _uiState.value.autoAnalyze && loaded.moves.isNotEmpty()) {
            // Loading a game scans the entire game once, in a single
            // pass; every position's result is cached from that pass,
            // so navigating afterwards never re-scans. Finishing the
            // scan opens the summary (handled by the UI effect).
            analyzeGame()
        } else if (autoAnalyzeCurrent && _uiState.value.autoAnalyze) {
            analyzeCurrent()
        }
    }

    /**
     * Board orientation for a freshly picked Chess.com game, matched
     * against the game's White/Black player names. An account that matches
     * neither side (or is blank) defaults to White POV.
     */
    private fun flippedForPerspective(game: PgnGame, perspectiveUsername: String): Boolean {
        val white = game.headers["White"]?.trim().orEmpty()
        val black = game.headers["Black"]?.trim().orEmpty()
        return chessComPovFlipped(perspectiveUsername, white, black) ?: false
    }

    /**
     * Copy of this game with any missing/blank headers filled from
     * [overrides] (Chess.com summary usernames/ratings). Existing PGN
     * headers always win; returns this instance when nothing was filled.
     */
    private fun PgnGame.withMissingHeaders(overrides: Map<String, String>): PgnGame {
        if (overrides.isEmpty()) return this
        val filled = headers.toMutableMap()
        var changed = false
        overrides.forEach { (key, value) ->
            if (value.isNotBlank() && filled[key].isNullOrBlank()) {
                filled[key] = value.trim()
                changed = true
            }
        }
        return if (changed) copy(headers = filled) else this
    }

    private fun makeMove(move: Move) {
        val state = _uiState.value
        val game = state.game ?: return
        val index = state.currentIndex
        val position = game.positions[index]
        val san = position.toSan(move)
        val newMoves = game.moves.take(index) + move
        val newSans = game.sans.take(index) + san
        val newPgn = PgnGame(game.headers, game.startPosition, newMoves, newSans, "*")
        val gameIndex = state.gameIndex
        if (gameIndex in parsedGames.indices) {
            parsedGames = parsedGames.toMutableList().also { it[gameIndex] = newPgn }
        }

        positionAnalyses.keys.filter { it > index }.toList().forEach { positionAnalyses.remove(it) }
        moveLabels.keys.filter { it >= index }.toList().forEach { moveLabels.remove(it) }

        val newGame = LoadedGame.fromPgn(newPgn)
        _uiState.update {
            it.copy(
                game = newGame,
                currentIndex = index + 1,
                selectedSquare = -1,
                analyses = positionAnalyses.toMap(),
                moveLabels = moveLabels.toMap(),
                summaryText = buildSummary(newGame),
                message = "Move played. Any future moves were replaced."
            )
        }
        syncCurrentTexts(index + 1)
        persistSession()
        if (_uiState.value.autoAnalyze) analyzeCurrent()
    }

    private fun syncCurrentTexts(index: Int) {
        val analysis = positionAnalyses[index]
        if (analysis == null) {
            _uiState.update {
                it.copy(
                    analyses = positionAnalyses.toMap(),
                    currentEvalText = "—",
                    currentBestText = "—",
                    currentPvText = "",
                    liveDepth = 0,
                    liveNodes = null,
                    liveNps = null
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                analyses = positionAnalyses.toMap(),
                currentEvalText = formatEval(analysis.evalWhiteCp, analysis.mateWhite),
                currentBestText = analysis.bestSan ?: analysis.bestMove ?: "—",
                currentPvText = analysis.pvSan.joinToString(" "),
                liveDepth = analysis.depth,
                liveNodes = analysis.nodes,
                liveNps = analysis.nps,
                engineStatus = "Stockfish ready"
            )
        }
    }

    private fun pieceValueCp(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 300
        PieceType.BISHOP -> 315
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 10000
    }

    private fun isCaptureMove(position: Position, move: Move): Boolean {
        val target = position.board.getOrNull(move.to)
        if (target != null) return target.color != position.turn
        val moving = position.board.getOrNull(move.from)
        return moving?.type == PieceType.PAWN && fileOf(move.from) != fileOf(move.to)
    }

    private fun capturedPiece(position: Position, move: Move): Piece? {
        val target = position.board.getOrNull(move.to)
        if (target != null) return target
        val moving = position.board.getOrNull(move.from)
        if (moving?.type == PieceType.PAWN && fileOf(move.from) != fileOf(move.to)) {
            val capSquare = squareAt(fileOf(move.to), rankOf(move.from))
            return position.board.getOrNull(capSquare)
        }
        return null
    }

    /**
     * Sacrifice detection ported from the web engine (tactics.ts): the move
     * offers a piece the opponent can capture on the target square, the
     * capture is unfavourable (moving piece worth more than what it takes),
     * and the engine PV either accepts the offer or the piece is worth a
     * rook or more. Instant material swing after the move is always zero
     * for sacrifices (the loss only happens on the recapture), so swing-based
     * detection can never fire.
     */
    private fun isSacrificeMove(position: Position, uci: String?, pvUci: List<String>): Boolean {
        if (uci.isNullOrBlank()) return false
        val move = position.findLegalByUci(uci) ?: return false
        val moving = position.board.getOrNull(move.from) ?: return false
        if (moving.type == PieceType.KING) return false
        val captured = capturedPiece(position, move)
        val after = position.apply(move)
        val opponentCaptures = after.legalMoves().any { reply ->
            reply.to == move.to && isCaptureMove(after, reply)
        }
        if (!opponentCaptures) return false
        val movingValue = pieceValueCp(moving.type)
        val unfavorable = if (captured != null) {
            movingValue >= pieceValueCp(captured.type) + 200
        } else {
            movingValue >= 300
        }
        if (!unfavorable) return false
        if (pvUci.size > 1) {
            val reply = Move.parseUci(pvUci[1])
            val accepted = reply != null && reply.to == move.to
            return accepted || movingValue >= 500
        }
        return true
    }

    private fun expectedWhite(cpWhite: Int): Double {
        val cp = cpWhite.coerceIn(-1800, 1800).toDouble()
        return 1.0 / (1.0 + 10.0.pow(-cp / 400.0))
    }

    private fun moverExpected(cpWhite: Int, mover: Color): Double {
        val white = expectedWhite(cpWhite)
        return if (mover == Color.WHITE) white else 1.0 - white
    }

    private fun ratingFactor(rating: Int?): Double = when {
        rating == null -> 1.0
        rating < 900 -> 1.22
        rating < 1300 -> 1.12
        rating < 1900 -> 1.0
        rating < 2300 -> 0.94
        else -> 0.9
    }

    private fun isTacticalMove(position: Position, uci: String?): Boolean {
        if (uci.isNullOrBlank()) return false
        val move = position.findLegalByUci(uci) ?: return false
        if (move.promotion != null) return true
        if (isCaptureMove(position, move)) return true
        val after = position.apply(move)
        return after.isInCheck(after.turn)
    }

    /**
     * A move that creates a concrete tactical problem for the opponent
     * (the published Tricky ingredients): a sound sacrifice, a check,
     * or a fork. Ordinary captures and development are not threats.
     */
    private fun isThreateningMove(position: Position, uci: String?): Boolean {
        if (uci.isNullOrBlank()) return false
        val move = position.findLegalByUci(uci) ?: return false
        if (isSacrificeMove(position, uci, emptyList())) return true
        val after = position.apply(move)
        if (after.isInCheck(after.turn)) return true
        val moving = position.pieceAt(move.from) ?: return false
        if (moving.type == PieceType.KING) return false
        val targets = pieceAttackSquares(after, move.to).mapNotNull { square ->
            after.pieceAt(square)?.takeIf { it.color != moving.color }
        }
        if (targets.size < 2) return false
        val nonKing = targets.filter { it.type != PieceType.KING }
        return moving.type == PieceType.PAWN ||
            targets.any { it.type == PieceType.KING } ||
            nonKing.count { pieceValueCp(it.type) >= 300 } >= 2
    }

    /** Capturing back on the square the opponent just captured on. */
    private fun isRecaptureMove(game: LoadedGame, index: Int, move: Move): Boolean {
        if (!isCaptureMove(game.positions[index], move)) return false
        val previous = game.moves.getOrNull(index - 1) ?: return false
        return previous.to == move.to && isCaptureMove(game.positions[index - 1], previous)
    }

    /** A non-capture step backwards (towards the mover's own home rank). */
    private fun isRetreatMove(position: Position, move: Move): Boolean {
        val piece = position.pieceAt(move.from) ?: return false
        if (piece.type == PieceType.PAWN || piece.type == PieceType.KING) return false
        if (isCaptureMove(position, move)) return false
        return if (piece.color == Color.WHITE) {
            rankOf(move.to) < rankOf(move.from)
        } else {
            rankOf(move.to) > rankOf(move.from)
        }
    }

    private fun computeMoveLabels(game: LoadedGame) {
        moveLabels.clear()
        for (index in game.moves.indices) {
            val before = positionAnalyses[index] ?: continue
            val after = positionAnalyses[index + 1] ?: continue
            val beforeCp = before.evalWhiteCp ?: continue
            val afterCp = after.evalWhiteCp ?: continue
            val mover = game.positions[index].turn
            val beforeMover = if (mover == Color.WHITE) beforeCp else -beforeCp
            val afterMover = if (mover == Color.WHITE) afterCp else -afterCp
            val cpLoss = (beforeMover - afterMover).coerceIn(0, 100_000)
            val playedUci = game.moves[index].uci()
            val playedSan = game.sans.getOrNull(index).orEmpty()
            // Brilliant is rare: the engine-best move must also be a real
            // sacrifice (net material given up) or deliver checkmate.
            // An ordinary best move is only Great, however clean it looks.
            val isSacrifice = isSacrificeMove(game.positions[index], playedUci, before.pvUci)
            val isTopMove = before.bestMove != null && playedUci == before.bestMove
            val beforeExpected = moverExpected(beforeCp, mover)
            val afterExpected = moverExpected(afterCp, mover)
            val expectedLoss = (beforeExpected - afterExpected).coerceAtLeast(0.0)
            val rating = (if (mover == Color.WHITE) game.headers["WhiteElo"]
            else game.headers["BlackElo"])?.toIntOrNull()
            val factor = ratingFactor(rating)
            // Classification V2 cutoffs (see expectedBandLabel), widened
            // by the rating factor. The special labels below follow
            // Chess.com's published definitions with our own heuristics:
            // Brilliant = best/near-best good sacrifice, not in a bad
            // position after, not already completely winning; Great =
            // only good move or the only move keeping the outcome band;
            // Tricky = a Good/Inaccuracy sacrifice or tactical threat
            // (fork/check) that is not a retreat or simple recapture and
            // is not what the engine itself would threaten with; Miss =
            // a winning/mating chance was there and went begging.
            val thExcellent = 0.02 * factor
            val thGood = 0.05 * factor
            val thInaccuracy = 0.10 * factor
            fun mateFor(mateWhite: Int?, forWhite: Boolean): Boolean =
                mateWhite != null && mateWhite != 0 && ((mateWhite > 0) == forWhite)
            val moverIsWhite = mover == Color.WHITE
            val missedMate = mateFor(before.mateWhite, moverIsWhite) &&
                !mateFor(after.mateWhite, moverIsWhite) &&
                !mateFor(after.mateWhite, !moverIsWhite)
            val missedTactic = !isTopMove && expectedLoss >= thGood &&
                beforeExpected >= 0.62 &&
                isTacticalMove(game.positions[index], before.bestMove)
            val missedWin = !isTopMove && expectedLoss >= thGood &&
                beforeExpected >= 0.65 && afterExpected in 0.40..<0.60
            val secondCp = before.secondEvalWhiteCp
            val secondExpected = secondCp?.let { moverExpected(it, mover) }
            val uniquenessGap =
                if (secondExpected != null) beforeExpected - secondExpected else 0.0
            val outcomeSwingGreat = isTopMove && secondExpected != null &&
                outcomeBand(secondExpected) < outcomeBand(beforeExpected) &&
                uniquenessGap >= 0.05
            val forced = game.positions[index].legalMoves().size == 1
            val playedThreat = isThreateningMove(game.positions[index], playedUci)
            val bestThreat = isThreateningMove(game.positions[index], before.bestMove)
            val tricky = expectedLoss > thExcellent && expectedLoss <= thInaccuracy &&
                playedThreat && !bestThreat &&
                !isRecaptureMove(game, index, game.moves[index]) &&
                !isRetreatMove(game.positions[index], game.moves[index])
            val label = when {
                OpeningBook.isBookMove(game.sans.take(index), playedSan) && expectedLoss <= 0.03 -> "Book"
                forced -> "Best"
                isTopMove && isSacrifice && expectedLoss <= thExcellent &&
                    afterExpected >= 0.45 && beforeExpected <= 0.90 -> "Brilliant"
                isTopMove && expectedLoss <= thExcellent && secondCp != null &&
                    (uniquenessGap >= 0.08 || outcomeSwingGreat) -> "Great"
                missedMate || missedTactic || missedWin -> "Miss"
                // The engine's own top move is never branded below Best: the
                // after-position is a separate search, and when the two
                // searches disagree on depth the raw expected-loss can make
                // the best move look like a Good/Inaccuracy/Blunder — the
                // single most "stupid engine" looking output there is.
                isTopMove -> "Best"
                tricky -> "Tricky"
                else -> expectedBandLabel(expectedLoss, factor)
            }
            moveLabels[index] = MoveLabel(label, cpLoss, before.bestMove, expectedLoss)
        }
    }

    private fun buildSummary(game: LoadedGame): String {
        if (moveLabels.isEmpty()) return ""
        val counts = moveLabels.values.groupingBy { it.label }.eachCount()
        val order = listOf("Brilliant", "Great", "Tricky", "Best", "Excellent", "Good", "Book", "Inaccuracy", "Mistake", "Miss", "Blunder")
        val countsText = order.filter { counts.containsKey(it) }
            .joinToString(" • ") { "$it ${counts[it]}" }

        fun averageLoss(color: Color): Int? {
            val losses = moveLabels.entries
                .filter { game.positions[it.key].turn == color }
                .map { minOf(it.value.cpLoss, 1000) }
            return losses.takeIf { it.isNotEmpty() }?.average()?.toInt()
        }

        val whiteLoss = averageLoss(Color.WHITE)
        val blackLoss = averageLoss(Color.BLACK)
        val lossText = buildString {
            if (whiteLoss != null) append("White avg loss $whiteLoss cp")
            if (whiteLoss != null && blackLoss != null) append(" • ")
            if (blackLoss != null) append("Black avg loss $blackLoss cp")
        }
        return listOf(countsText, lossText).filter { it.isNotBlank() }.joinToString("\n")
    }

    private fun formatEval(evalWhiteCp: Int?, mateWhite: Int?): String {
        if (mateWhite != null && mateWhite != 0) {
            return if (mateWhite > 0) {
                "White mates in $mateWhite"
            } else {
                "Black mates in ${-mateWhite}"
            }
        }
        if (evalWhiteCp == null) return "—"
        val pawns = evalWhiteCp / 100.0
        val signed = String.format(Locale.US, "%+.2f", pawns)
        return when {
            evalWhiteCp > 0 -> "$signed White"
            evalWhiteCp < 0 -> "$signed Black"
            else -> signed
        }
    }

    private fun bestSanFor(position: Position, bestMoveUci: String): String {
        val move = position.findLegalByUci(bestMoveUci) ?: return bestMoveUci
        return position.toSan(move)
    }

    private fun pvToSan(position: Position, pvUci: List<String>): List<String> {
        val sans = mutableListOf<String>()
        var current = position
        for (uci in pvUci) {
            val move = current.findLegalByUci(uci) ?: break
            sans += current.toSan(move)
            current = current.apply(move)
        }
        return sans
    }

    private fun promotionPreference(promotion: studio.chessreview.app.chess.PieceType?): Int =
        when (promotion) {
            studio.chessreview.app.chess.PieceType.QUEEN -> 0
            null -> 1
            studio.chessreview.app.chess.PieceType.KNIGHT -> 2
            studio.chessreview.app.chess.PieceType.BISHOP -> 3
            studio.chessreview.app.chess.PieceType.ROOK -> 4
            else -> 5
        }
}

private object ChessComClient {

    private fun getText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty(
                "User-Agent",
                "ChessReviewStudio/1.0 (Android; +https://github.com/laisa126/chess-review-studio)"
            )
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException(
                    when (code) {
                        404 -> "Chess.com user not found"
                        429 -> "Chess.com rate limit reached, try again in a minute"
                        else -> "Chess.com returned HTTP $code"
                    }
                )
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Public profile avatar URL for a Chess.com username (blank when the
     * player uses the default avatar). Runs on the caller's dispatcher;
     * [getText] is blocking IO, so call from Dispatchers.IO.
     */
    fun fetchAvatarUrl(username: String): String {
        val encoded = URLEncoder.encode(username.trim(), "UTF-8")
        val body = JSONObject(getText("https://api.chess.com/pub/player/$encoded"))
        return body.optString("avatar")
    }

    /**
     * Public Chess.com profile for [username] (canonical username,
     * avatar, profile URL). Throws on 404 so account linking can tell
     * the user the name does not exist. No password is ever involved:
     * Chess.com profiles and games are public via this API.
     */
    fun fetchProfile(username: String): ChessComProfile {
        val encoded = URLEncoder.encode(username.trim(), "UTF-8")
        val body = JSONObject(getText("https://api.chess.com/pub/player/$encoded"))
        return ChessComProfile(
            username = body.optString("username").ifBlank { username.trim() },
            avatarUrl = body.optString("avatar"),
            profileUrl = body.optString("url")
        )
    }

    fun fetchLatestGames(username: String): List<ChessComGameSummary> {
        val encoded = URLEncoder.encode(username, "UTF-8")
        val archivesBody = JSONObject(
            getText("https://api.chess.com/pub/player/$encoded/games/archives")
        )
        val archives = archivesBody.optJSONArray("archives") ?: return emptyList()
        if (archives.length() == 0) return emptyList()
        // The newest archive month can be nearly empty early in the
        // month, so merge the latest two archives and de-duplicate.
        val archiveUrls = (0 until archives.length())
            .map { archives.optString(it) }
            .filter { it.isNotBlank() }
            .takeLast(2)
        val result = mutableListOf<ChessComGameSummary>()
        for (archiveUrl in archiveUrls) {
            val gamesBody = JSONObject(getText(archiveUrl))
            val games = gamesBody.optJSONArray("games") ?: continue
            for (i in games.length() - 1 downTo 0) {
                val g = games.optJSONObject(i) ?: continue
                val pgn = g.optString("pgn")
                if (pgn.isBlank()) continue
                val white = g.optJSONObject("white")
                val black = g.optJSONObject("black")
                result += ChessComGameSummary(
                    pgn = pgn,
                    whiteUsername = white?.optString("username").orEmpty(),
                    blackUsername = black?.optString("username").orEmpty(),
                    whiteRating = white?.optInt("rating")?.takeIf { it > 0 },
                    blackRating = black?.optInt("rating")?.takeIf { it > 0 },
                    whiteResult = white?.optString("result").orEmpty(),
                    blackResult = black?.optString("result").orEmpty(),
                    timeClass = g.optString("time_class"),
                    rated = g.optBoolean("rated", false),
                    endTimeSec = g.optLong("end_time", 0L)
                )
            }
        }
        return mergeChessComGames(result)
    }
}

data class ChessComProfile(
    val username: String,
    val avatarUrl: String,
    val profileUrl: String
)

/** Most games kept in local storage; older ones drop off the recent list. */
internal const val MAX_STORED_GAMES = 30

/**
 * De-duplicates games fetched from overlapping Chess.com monthly
 * archives, newest first, capped for the landing-screen list.
 */
internal fun mergeChessComGames(games: List<ChessComGameSummary>): List<ChessComGameSummary> =
    games.distinctBy { game ->
        "${game.endTimeSec}|${game.whiteUsername.lowercase()}|" +
            "${game.blackUsername.lowercase()}|${game.pgn.hashCode()}"
    }.sortedByDescending { it.endTimeSec }.take(24)
