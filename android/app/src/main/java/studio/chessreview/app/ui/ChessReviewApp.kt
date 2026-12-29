package studio.chessreview.app.ui

import android.content.Intent
import android.graphics.BitmapFactory

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.chessreview.app.chess.GameStatus
import studio.chessreview.app.chess.Move
import studio.chessreview.app.chess.PgnGame
import studio.chessreview.app.chess.PgnParser
import studio.chessreview.app.chess.Piece
import studio.chessreview.app.chess.PieceType
import studio.chessreview.app.chess.Position
import studio.chessreview.app.chess.fileOf
import studio.chessreview.app.chess.rankOf
import studio.chessreview.app.chess.squareAt
import studio.chessreview.app.chess.squareName
import studio.chessreview.app.R
import java.util.Locale
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.runtime.key
import studio.chessreview.app.chess.Color as ChessColor

// Chess.com "Green" board colours (measured from the reference theme).
private val BoardLight = Color(0xFFEBECD0)
private val BoardDark = Color(0xFF739552)
private val SelectedGold = Color(0xFFFFD54F)
private val LastMoveTint = Color(0xFFFFF59D)
private val BestMoveGreen = Color(0xFF43A047)
private val AttackArrowOrange = Color(0xFFEF8F1F)

// Exact design tokens from n5za/chess-mate (popup.css :root variables and
// the content.js move-review card styles), wired into Compose.
private val CmBackground = Color(0xFF22211F)
private val CmSurface = Color(0xFF37332F)
private val CmBorder = Color(0xFF45413B)
private val CmText = Color(0xFFF1F1F1)
private val CmMuted = Color(0xFF969592)
private val CmAccent = Color(0xFF81B64C)
private val HeaderIconTint = Color(0xFFBCB7AF)
private val CmControlBorder = Color(0xFF45413B)
private val CmBubbleBorder = Color(0xFFEDEAE3)
private val CmBubbleStart = Color(0xFFFFFFFF)
private val CmBubbleEnd = Color(0xFFFFFFFF)
private val CmCardStart = Color(0xFF3A3733)
private val CmCardEnd = Color(0xFF343231)
private val CmMetricBg = Color(0xFF4C4847)
private val CmMetricBorder = Color(0xFF4C4847)
private val CmPillBorder = Color(0xFFF1F1EF)
private val CmPillText = Color(0xFF2B2723)
private val CmEyebrow = Color(0xFF969592)
private val CmTrack = Color(0xFF45413B)
private val CmButtonBg = Color(0xFF3E3B38)
private val CmButtonBorder = Color(0xFF4C4847)
private val CmBadgeBg = Color(0xFFD5A47D)
private val CmGreenStart = Color(0xFF85B950)
private val CmGreenEnd = Color(0xFF5E9947)
private val CmGreenBorder = Color(0xFF5D9948)
private val CmGreenShadow = Color(0xFF4C7A26)
private val CmBodyText = Color(0xFF312E2B)
private val CmMetaText = Color(0xFF969592)
private val CmBubbleText = Color(0xFFEDF4F8)
private val CmBubbleBrush = Brush.verticalGradient(listOf(CmBubbleStart, CmBubbleEnd))
private val CmStrengthBrush = Brush.verticalGradient(listOf(CmCardStart, CmCardEnd))
private val CmGreenBrush = Brush.verticalGradient(listOf(CmGreenStart, CmGreenEnd))
private val ScreenBackgroundBrush = Brush.verticalGradient(listOf(Color(0xFF22211F), Color(0xFF22211F)))

/** Coach bubble copy while a game scan runs, exactly as in the reference screenshots. */
internal const val SCAN_PASCAL_QUOTE = "Chess is the gymnasium of the mind. - Blaise Pascal"

/** Whole-percent scan progress for the scan panel (0% at start, 100% at the last position). */
internal fun scanPercentOf(current: Int, total: Int): Int {
    if (total <= 0) return 0
    return (current.coerceAtLeast(0) * 100 / total).coerceIn(0, 100)
}

/** Moves by one colour labelled Brilliant/Great — the Summary "Skills" row counts. */
internal fun skillMoveCount(
    game: LoadedGame,
    labels: Map<Int, MoveLabel>,
    isWhite: Boolean
): Int = labels.count { (index, label) ->
    label.label in setOf("Brilliant", "Great") &&
        game.positions.getOrNull(index)?.turn == if (isWhite) ChessColor.WHITE else ChessColor.BLACK
}

@Composable
fun ChessReviewApp(viewModel: ChessViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showPasteDialog by remember { mutableStateOf(false) }
    var showChessComDialog by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(AnalysisTab.MOVES) }
    var showSummary by remember { mutableStateOf(false) }
    var showMoveListSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var reviewTab by remember { mutableStateOf(ReviewTab.EXPLAIN) }
    var quizKind by remember { mutableStateOf(QuizKind.NONE) }
    var quizSelected by remember { mutableIntStateOf(-1) }
    var quizFeedback by remember { mutableStateOf<String?>(null) }
    var retrySolvedPly by remember { mutableIntStateOf(-1) }
    var skillIndex by remember { mutableIntStateOf(0) }
    var skillSolved by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var wasScanning by remember { mutableStateOf(false) }
    val reviewFocusRequester = remember { FocusRequester() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importUri(uri)
    }

    // Scanning pins the status strip on the review screen; finishing a
    // scan opens the Game Review summary, like a review flow.
    LaunchedEffect(state.isScanning) {
        if (state.isScanning) {
            reviewTab = ReviewTab.EXPLAIN
            showSummary = false
        }
        if (wasScanning && !state.isScanning && state.summaryText.isNotBlank()) {
            showSummary = true
        }
        wasScanning = state.isScanning
    }

    val copyGamePgn: () -> Unit = {
        val currentGame = state.game
        if (currentGame != null) {
            val pgn = PgnParser.toPgn(
                PgnGame(currentGame.headers, currentGame.startPosition, currentGame.moves, currentGame.sans, currentGame.result, currentGame.clocks)
            )
            clipboard.setText(AnnotatedString(pgn))
            viewModel.setMessage("PGN copied to clipboard.")
        }
    }

    val shareGamePgn: () -> Unit = {
        val currentGame = state.game
        if (currentGame != null) {
            val pgn = PgnParser.toPgn(
                PgnGame(currentGame.headers, currentGame.startPosition, currentGame.moves, currentGame.sans, currentGame.result, currentGame.clocks)
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, pgn)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share PGN"))
        }
    }

    val openFilePicker: () -> Unit = {
        fileLauncher.launch(arrayOf("text/plain", "text/x-pgn", "application/x-chess-pgn", "*/*"))
    }

    val game = state.game

    // Single exit path to the landing screen: clears the loaded game and
    // resets transient review state so nothing stale survives into the
    // next game. Used by every Home affordance (headers + system Back).
    // The game itself stays saved under Recent reviews on the landing screen.
    val goHome: () -> Unit = {
        showSummary = false
        quizKind = QuizKind.NONE
        quizSelected = -1
        quizFeedback = null
        retrySolvedPly = -1
        skillIndex = 0
        skillSolved = emptySet()
        viewModel.unloadGame()
    }

    // Android Back mirrors the on-screen navigation one level at a time:
    // open sheets close first, then Summary -> Home and Review -> Summary
    // (when one exists) -> Home. On the landing screen the handler is
    // disabled and Back exits the app as usual.
    BackHandler(enabled = game != null) {
        when {
            showSettingsSheet -> showSettingsSheet = false
            showMoveListSheet -> showMoveListSheet = false
            showSummary -> goHome()
            state.summaryText.isNotBlank() -> showSummary = true
            else -> goHome()
        }
    }

    AnimatedContent(
        targetState = showSummary && game != null,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 14 }) togetherWith
                (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 14 })
        },
        label = "summaryTransition"
    ) { showingSummary ->
    if (showingSummary && game != null) {
        SummaryScreen(
            state = state,
            onHome = goHome,
            onStartReview = {
                showSummary = false
                reviewTab = ReviewTab.EXPLAIN
                viewModel.goToStart()
            },
            onSelectPly = { ply ->
                showSummary = false
                reviewTab = ReviewTab.EXPLAIN
                viewModel.goTo(ply)
            },
            onSharePgn = shareGamePgn,
            onPaste = { showPasteDialog = true },
            onOpenFile = openFilePicker,
            onSample = { viewModel.loadSample() },
            onChessCom = { showChessComDialog = true },
            onFlip = { viewModel.toggleFlip() },
            onEngine = {
                showSummary = false
                showSettingsSheet = true
            }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ScreenBackgroundBrush).statusBarsPadding().navigationBarsPadding()) {
            val clocksVisible = game != null && hasClocks(game)
            if (game == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LandingHeader(onSettings = { showSettingsSheet = true })
                    LandingContent(
                        state = state,
                        onPreset = { viewModel.setPreset(it) },
                        onAutoAnalyze = { viewModel.setAutoAnalyze(it) },
                        onSound = { viewModel.setSoundEnabled(it) },
                        onArrows = { viewModel.setShowArrows(it) },
                        onAnimate = { viewModel.setAnimateMoves(it) },
                        onChessCom = { showChessComDialog = true },
                        onPaste = { showPasteDialog = true },
                        onOpenFile = openFilePicker,
                        onSample = { viewModel.loadSample() },
                        onOpenStoredGame = { viewModel.openStoredGame(it) },
                        onRemoveStoredGame = { viewModel.deleteStoredGame(it) },
                        onOpenChessComGame = { viewModel.importChessComGame(it) },
                        onUnlinkAccount = { viewModel.unlinkChessComAccount() },
                        onRefreshAccount = { viewModel.fetchChessComGames(state.linkedChessComUsername) }
                    )
                }
            } else {
                val displayIndex = state.displayIndex.coerceIn(0, game.moves.size)
                val position = game.positions[displayIndex]
                val analysis = state.analyses[displayIndex]
                val bestMove = analysis?.bestMove?.let { Move.parseUci(it) }
                val lastMove = if (displayIndex > 0) game.moves[displayIndex - 1] else null
                val lastLabel = if (displayIndex > 0) state.moveLabels[displayIndex - 1] else null
                val badgeLabel = lastLabel?.label
                // Compute the coach copy up front so the board can reserve
                // exactly the height the bubble stack will occupy. The bubble
                // flows in its own slot below the classification caption —
                // nothing is pulled up over the caption/eval bar any more.
                // Trainer derivations: Show/Retry/Skills take over the
                // board for the current ply (Retry) or a drill sequence
                // built from this game (Skills), as in the reference app.
                val userColor = if (state.flipped) ChessColor.BLACK else ChessColor.WHITE
                val badMoveLabels = setOf("Inaccuracy", "Mistake", "Miss", "Blunder")
                val isBadMove = displayIndex > 0 && (lastLabel?.label in badMoveLabels)
                val beforeAnalysis = if (displayIndex > 0) state.analyses[displayIndex - 1] else null
                val beforeBestMove = beforeAnalysis?.bestMove?.let { Move.parseUci(it) }
                val hintMove = when {
                    quizKind != QuizKind.NONE -> null
                    reviewTab == ReviewTab.SHOW ||
                        (reviewTab == ReviewTab.EXPLAIN && isBadMove) -> beforeBestMove
                    else -> null
                }
                val skillDrills = buildSkillDrills(game, state.analyses, state.moveLabels)
                val activeDrill = if (quizKind == QuizKind.SKILL) skillDrills.getOrNull(skillIndex) else null
                val quizPly = when (quizKind) {
                    QuizKind.RETRY -> displayIndex
                    QuizKind.SKILL -> activeDrill?.ply ?: -1
                    QuizKind.NONE -> -1
                }
                val quizActive = quizKind != QuizKind.NONE && quizPly > 0 && quizPly <= game.moves.size
                val quizSolvedNow = quizActive && quizFeedback == "correct"
                val quizAnswerUci = when (quizKind) {
                    QuizKind.RETRY -> beforeAnalysis?.bestMove.orEmpty()
                    QuizKind.SKILL -> activeDrill?.answerUci.orEmpty()
                    QuizKind.NONE -> ""
                }
                fun quizTap(square: Int) {
                    if (!quizActive || quizPly <= 0) return
                    val before = game.positions[quizPly - 1]
                    if (quizSelected >= 0) {
                        val candidates = before.legalMoves().filter {
                            it.from == quizSelected && it.to == square
                        }
                        if (candidates.isNotEmpty()) {
                            val move = candidates.firstOrNull { it.promotion == PieceType.QUEEN }
                                ?: candidates.first()
                            if (move.uci() == quizAnswerUci) {
                                quizFeedback = "correct"
                                quizSelected = -1
                                if (quizKind == QuizKind.SKILL) {
                                    skillSolved = skillSolved + skillIndex
                                }
                                if (quizKind == QuizKind.RETRY) {
                                    retrySolvedPly = quizPly
                                    quizKind = QuizKind.NONE
                                    reviewTab = ReviewTab.EXPLAIN
                                }
                            } else {
                                quizFeedback = "wrong"
                                quizSelected = -1
                            }
                            return
                        }
                    }
                    val piece = before.pieceAt(square)
                    quizSelected = if (piece?.color == before.turn) square else -1
                }
                val boardPosition = when {
                    quizActive && !quizSolvedNow -> game.positions[quizPly - 1]
                    quizActive -> game.positions[quizPly]
                    else -> position
                }
                val boardLastMove = when {
                    quizActive && !quizSolvedNow ->
                        if (quizPly >= 2) game.moves[quizPly - 2] else null
                    quizActive -> game.moves.getOrNull(quizPly - 1)
                    else -> lastMove
                }
                val boardAttackTargets = if (
                    !quizActive && reviewTab == ReviewTab.EXPLAIN && !isBadMove && displayIndex > 0
                ) {
                    attackTargetsFor(game, displayIndex)
                } else {
                    emptyList()
                }
                val retrySolvedHere = retrySolvedPly == displayIndex && displayIndex > 0
                val coachHeadlineText = when {
                    state.isScanning -> SCAN_PASCAL_QUOTE
                    reviewTab == ReviewTab.BEST -> bestHeadline(state, displayIndex)
                    reviewTab == ReviewTab.SHOW && displayIndex > 0 ->
                        bestHeadline(state, displayIndex - 1)
                    retrySolvedHere && quizKind == QuizKind.NONE -> "That's the move!"
                    quizKind == QuizKind.RETRY -> "Find the best move"
                    quizKind == QuizKind.SKILL && activeDrill != null -> activeDrill.category
                    else -> coachHeadline(game, state, displayIndex)
                }
                val coachBodyText = when {
                    state.isScanning -> ""
                    reviewTab == ReviewTab.BEST -> bestBody(state, displayIndex)
                    reviewTab == ReviewTab.SHOW && displayIndex > 0 ->
                        bestBody(state, displayIndex - 1)
                    retrySolvedHere && quizKind == QuizKind.NONE ->
                        "You found ${beforeAnalysis?.bestSan?.takeIf { it.isNotBlank() } ?: "it"} — " +
                            "exactly what Stockfish wanted instead of ${game.sans.getOrNull(displayIndex - 1).orEmpty()}."
                    quizKind == QuizKind.RETRY ->
                        if (quizFeedback == "wrong") {
                            "Not quite — try another move, or tap Show for a hint."
                        } else {
                            "This was ${lastLabel?.label?.lowercase() ?: "a tricky moment"} — " +
                                "can you find the move Stockfish preferred? Tap a piece, then its square."
                        }
                    quizKind == QuizKind.SKILL && activeDrill != null ->
                        skillPromptText(activeDrill.category, quizFeedback, activeDrill.bestSan)
                    else -> coachBody(game, state, displayIndex, userColor)
                }
                val coachEvalText = if (quizKind != QuizKind.NONE || state.isScanning) "" else evalChipText(analysis)
                // Layout (researched from public Compose chessboards —
                // ChessAndCocoa/Amethyst/chessground): the board is sized
                // by the WINDOW WIDTH only (fillMaxWidth + aspectRatio),
                // so coaching text can never shrink or move it. The middle
                // section (caption/bubble/strips/board) scrolls if a small
                // screen needs it, while header, move strip, tabs and Next
                // stay fixed. (Previously the board was sized by
                // maxHeight minus a long chrome reserve, which made it
                // shrink to two-thirds width on ordinary phones.)
                // Shared navigation used by the move strip and keyboard
                // shortcuts: any manual jump leaves trainer modes.
                fun navTo(ply: Int) {
                    quizKind = QuizKind.NONE
                    quizSelected = -1
                    quizFeedback = null
                    retrySolvedPly = -1
                    viewModel.goTo(ply)
                }
                LaunchedEffect(Unit) { reviewFocusRequester.requestFocus() }

                Column(
                    modifier = Modifier.fillMaxSize()
                        .focusRequester(reviewFocusRequester)
                        .focusable()
                        .onPreviewKeyEvent { event ->
                            if (showSummary || event.type != KeyEventType.KeyDown) {
                                false
                            } else when (event.key) {
                                Key.DirectionRight -> { navTo(displayIndex + 1); true }
                                Key.DirectionLeft -> { navTo(displayIndex - 1); true }
                                Key.Home -> { navTo(0); true }
                                Key.MoveEnd -> { navTo(game.moves.size); true }
                                else -> false
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (state.summaryText.isNotBlank()) {
                                    showSummary = true
                                } else {
                                    showSummary = false
                                    viewModel.unloadGame()
                                }
                            }
                        ) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = HeaderIconTint, modifier = Modifier.size(28.dp))
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Wordmark()
                        }
                        IconButton(onClick = goHome) {
                            HomeGlyph(
                                color = HeaderIconTint,
                                modifier = Modifier.size(24.dp).semantics { contentDescription = "Home" }
                            )
                        }
                        IconButton(onClick = { showSettingsSheet = true }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = HeaderIconTint, modifier = Modifier.size(26.dp))
                        }
                    }

                    if (state.gameLabels.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            itemsIndexed(state.gameLabels) { index, label ->
                                val selected = index == state.gameIndex
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .then(if (selected) Modifier.background(CmGreenBrush) else Modifier.background(CmButtonBg))
                                        .border(1.dp, if (selected) Color.Transparent else CmButtonBorder, RoundedCornerShape(999.dp))
                                        .clickable { viewModel.selectGame(index) }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else CmText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable middle section: caption, coach bubble,
                    // player strips and the full-width board. The duplicated
                    // top move ticker and the review-screen eval strip are
                    // gone (the single move strip lives under the board with
                    // the tabs, as in the reference; the eval graph lives in
                    // the Summary).
                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        ) {

                    // Fixed-height caption slot: the classification line
                    // ("12. Nxc7# Brilliant", "1. d4 Book Move", ...) always
                    // gets its own row and is never drawn under the bubble.
                    if (displayIndex > 0) {
                        MoveCaption(
                            game = game,
                            state = state,
                            ply = displayIndex,
                            modifier = Modifier.fillMaxWidth().height(26.dp).padding(start = 17.dp)
                        )
                    } else {
                        Spacer(Modifier.height(26.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 9.dp, end = 9.dp, top = 8.dp)
                    ) {
                        CoachBubble(
                            headline = coachHeadlineText,
                            body = coachBodyText,
                            headlineLabel = when {
                                state.isScanning -> null
                                reviewTab == ReviewTab.BEST -> "Best"
                                retrySolvedHere && quizKind == QuizKind.NONE -> "Best"
                                quizKind == QuizKind.RETRY -> "Mistake"
                                quizKind == QuizKind.SKILL ->
                                    if (activeDrill?.category == "Opening Moves") "Book" else "Best"
                                else -> badgeLabel
                            },
                            evalText = coachEvalText,
                            evalWhiteFavourable = evalPillWhiteFavourable(analysis)
                        )
                    }

                    // Player strips follow the POV: the top strip is the
                    // opponent of the side at the bottom (White POV -> Black
                    // on top; Black POV -> White on top).
                    PlayerStrip(
                        game = game,
                        isWhite = state.flipped,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        avatarUrl = if (state.flipped) state.whiteAvatarUrl else state.blackAvatarUrl
                    )

                    Box(
                        modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                            Board(
                                position = boardPosition,
                                flipped = state.flipped,
                                selectedSquare = if (quizActive && !quizSolvedNow) quizSelected else state.selectedSquare,
                                lastMove = boardLastMove,
                                bestMove = if (reviewTab == ReviewTab.BEST && !quizActive) bestMove else null,
                                hintMove = hintMove,
                                attackFrom = if (quizActive) -1 else (lastMove?.to ?: -1),
                                attackTargets = boardAttackTargets,
                                badgeLabel = if (quizActive) null else badgeLabel,
                                lastMoveSan = if (quizActive) null else if (displayIndex > 0) game.sans[displayIndex - 1] else null,
                                soundEnabled = state.soundEnabled && !state.isScanning && state.scanPreviewIndex == null && !quizActive,
                                showArrows = state.showArrows,
                                animateMoves = state.animateMoves && !state.isScanning && state.scanPreviewIndex == null && !quizActive,
                                onSquare = { square ->
                                    if (quizActive && !quizSolvedNow) {
                                        quizTap(square)
                                    } else {
                                        viewModel.selectSquare(square)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (state.isScanning || state.isSearching) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(8.dp)
                                ) {
                                    AnalysisStatusStrip(
                                        state = state,
                                        displayIndex = displayIndex,
                                        totalMoves = game.moves.size,
                                        turnText = if (position.turn == ChessColor.WHITE) "White" else "Black",
                                        statusText = statusText(position),
                                        onStop = { viewModel.stopAnalysis() }
                                    )
                                }
                            }
                            if (state.selectedSquare >= 0 && !quizActive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xE022211F))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "Selected ${squareName(state.selectedSquare)} — tap a highlighted square to move.",
                                        fontSize = 12.sp,
                                        color = CmAccent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    PlayerStrip(
                        game = game,
                        isWhite = !state.flipped,
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
                        avatarUrl = if (state.flipped) state.blackAvatarUrl else state.whiteAvatarUrl
                    ) {
                        IconButton(
                            onClick = { viewModel.toggleFlip() },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = "Flip board POV",
                                tint = HeaderIconTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (state.isScanning) {
                        ScanProgressPanel(
                            state = state,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                .padding(top = 8.dp, bottom = 2.dp)
                        )
                    }

                    if (quizKind == QuizKind.SKILL && activeDrill != null) {
                        val solvedCount = skillSolved.size +
                            if (quizFeedback == "correct" && skillIndex !in skillSolved) 1 else 0
                        SkillCard(
                            category = activeDrill.category,
                            solved = solvedCount.coerceAtMost(skillDrills.size),
                            total = skillDrills.size,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 4.dp)
                        )
                    }

                    if (clocksVisible) {
                        ClocksRow(game = game, state = state, displayIndex = displayIndex)
                    }

                        }
                    }

                    Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                        MoveStrip(
                            game = game,
                            state = state,
                            onSelect = { ply -> navTo(ply) }
                        )
                    }

                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 6.dp)) {
                        GreenCtaButton(
                            text = "Next",
                            onClick = {
                                if (quizKind == QuizKind.SKILL) {
                                    if (skillIndex < skillDrills.lastIndex) {
                                        skillIndex++
                                        quizSelected = -1
                                        quizFeedback = null
                                    } else {
                                        quizKind = QuizKind.NONE
                                        quizSelected = -1
                                        quizFeedback = null
                                        reviewTab = ReviewTab.EXPLAIN
                                    }
                                } else {
                                    quizKind = QuizKind.NONE
                                    quizSelected = -1
                                    quizFeedback = null
                                    retrySolvedPly = -1
                                    viewModel.goForward()
                                }
                            },
                            enabled = quizKind == QuizKind.SKILL || displayIndex < game.moves.size,
                            fontSizeSp = 20f,
                            letterSpacingSp = 1.2f,
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        )
                    }

                    ReviewTabBar(
                        tab = reviewTab,
                        isBadMove = isBadMove,
                        retryEnabled = displayIndex > 0 && !beforeAnalysis?.bestMove.isNullOrBlank(),
                        skillsEnabled = skillDrills.isNotEmpty(),
                        onOptions = { showSettingsSheet = true },
                        onMoves = { showMoveListSheet = true },
                        onExplain = {
                            quizKind = QuizKind.NONE
                            quizSelected = -1
                            quizFeedback = null
                            reviewTab = ReviewTab.EXPLAIN
                        },
                        onBest = {
                            quizKind = QuizKind.NONE
                            quizSelected = -1
                            quizFeedback = null
                            reviewTab = ReviewTab.BEST
                            if (state.analyses[displayIndex]?.bestMove == null && !state.isSearching) {
                                viewModel.analyzeCurrent()
                            }
                        },
                        onShow = {
                            quizKind = QuizKind.NONE
                            quizSelected = -1
                            quizFeedback = null
                            reviewTab = ReviewTab.SHOW
                        },
                        onRetry = {
                            if (displayIndex > 0 && !beforeAnalysis?.bestMove.isNullOrBlank()) {
                                quizKind = QuizKind.RETRY
                                quizSelected = -1
                                quizFeedback = null
                                retrySolvedPly = -1
                                reviewTab = ReviewTab.RETRY
                            }
                        },
                        onSkills = {
                            if (skillDrills.isNotEmpty()) {
                                quizKind = QuizKind.SKILL
                                skillIndex = 0
                                skillSolved = emptySet()
                                quizSelected = -1
                                quizFeedback = null
                                retrySolvedPly = -1
                                reviewTab = ReviewTab.SKILLS
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(top = 4.dp, bottom = 6.dp)
                    )
                }
            }
        }
    }
    }

    if (showMoveListSheet && game != null) {
        val sheetGame = game
        ChessDialogShell(
            title = "Moves",
            onDismiss = { showMoveListSheet = false },
            confirmText = null,
            onConfirm = null,
            dismissText = "Close"
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(440.dp)) {
                MoveList(
                    game = sheetGame,
                    state = state,
                    onSelect = { ply ->
                        viewModel.goTo(ply)
                        showMoveListSheet = false
                    }
                )
            }
        }
    }

    if (showSettingsSheet) {
        ChessDialogShell(
            title = "Settings",
            onDismiss = { showSettingsSheet = false },
            confirmText = null,
            onConfirm = null,
            dismissText = "Close"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF3E3B38),
                    modifier = Modifier.fillMaxWidth()
                ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Board POV: ${if (state.flipped) "Black" else "White"}",
                        fontSize = 15.sp,
                        color = CmText
                    )
                    OutlinedButton(
                        onClick = { viewModel.toggleFlip() },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CmButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CmButtonBg,
                            contentColor = CmText
                        )
                    ) { Text(if (state.flipped) "White POV" else "Black POV") }
                }
                }
                EngineTabContent(
                    state = state,
                    onPreset = { viewModel.setPreset(it) },
                    onAutoAnalyze = { viewModel.setAutoAnalyze(it) },
                    onSoundChange = { viewModel.setSoundEnabled(it) },
                    onArrowsChange = { viewModel.setShowArrows(it) },
                    onAnimateChange = { viewModel.setAnimateMoves(it) },
                    onAnalyzeGame = { viewModel.analyzeGame() },
                    onAnalyzeCurrent = { viewModel.analyzeCurrent() },
                    onStop = { viewModel.stopAnalysis() }
                )
                if (game != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = copyGamePgn,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CmButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CmButtonBg,
                                contentColor = CmText
                            )
                        ) { Text("Copy PGN") }
                        OutlinedButton(
                            onClick = shareGamePgn,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CmButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CmButtonBg,
                                contentColor = CmText
                            )
                        ) { Text("Share PGN") }
                    }
                }
                Text(
                    text = "Built by Laiser with love © 2026",
                    color = CmMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
        }
    }

    if (state.pendingReplaceUci.isNotBlank()) {
        ChessDialogShell(
            title = "Replace the rest of this game?",
            onDismiss = { viewModel.cancelPendingReplace() },
            confirmText = "Replace moves",
            onConfirm = { viewModel.confirmPendingReplace() },
            dismissText = "Keep game"
        ) {
            Text(
                text = "Playing ${state.pendingReplaceSan} from here replaces the next " +
                    "${state.pendingReplaceCount} move(s) already recorded in this game. " +
                    "The recorded continuation will be discarded and this cannot be undone.",
                color = CmMuted,
                fontSize = 15.sp, lineHeight = 21.sp
            )
        }
    }

    if (showChessComDialog && state.chessComGames.isEmpty()) {
        var chessComUsername by remember {
            mutableStateOf(state.chessComUsername.ifBlank { state.linkedChessComUsername })
        }
        val linkedUsername = state.linkedChessComUsername.trim()
        ChessDialogShell(
            title = if (linkedUsername.isBlank()) "Link your Chess.com account" else "Chess.com account",
            onDismiss = { showChessComDialog = false },
            confirmText = if (linkedUsername.isBlank()) "Link & fetch games" else "Fetch games",
            onConfirm = { viewModel.submitChessComUsername(chessComUsername) },
            confirmEnabled = !state.isLoadingChessCom && chessComUsername.isNotBlank()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (linkedUsername.isBlank()) {
                        "Enter your Chess.com username to link it. Your latest games will then be listed on the home screen every time you open the app. No password is ever needed or stored."
                    } else {
                        "Linked as @$linkedUsername — your latest games load automatically on open. Enter a different username to switch accounts."
                    },
                    color = CmMuted,
                    fontSize = 15.sp, lineHeight = 21.sp
                )
                if (linkedUsername.isNotBlank()) {
                    TextButton(
                        onClick = {
                            viewModel.unlinkChessComAccount()
                            chessComUsername = ""
                        }
                    ) {
                        Text("Unlink @$linkedUsername", color = Color(0xFFFF7769), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
                ChessDialogTextField(
                    value = chessComUsername,
                    onValueChange = { chessComUsername = it },
                    placeholder = "Chess.com username",
                    singleLine = true
                )
                if (state.isLoadingChessCom) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CmAccent,
                            strokeWidth = 2.5.dp,
                            trackColor = CmTrack,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Loading games…", color = CmText)
                    }
                }
                if (state.chessComError.isNotBlank()) {
                    Text(
                        text = state.chessComError,
                        color = Color(0xFFFF7769),
                        fontSize = 13.sp, lineHeight = 17.sp
                    )
                }
            }
        }
    }

    if (showChessComDialog && state.chessComGames.isNotEmpty()) {
        ChessDialogShell(
            title = "Games by ${state.chessComUsername}",
            onDismiss = {
                showChessComDialog = false
                viewModel.clearChessComGames()
            },
            confirmText = null,
            onConfirm = null,
            dismissText = "Close"
        ) {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                itemsIndexed(state.chessComGames) { index, chessGame ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showChessComDialog = false
                                viewModel.importChessComGame(chessGame)
                            }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = "${chessGame.whiteUsername} vs ${chessGame.blackUsername}",
                            color = CmText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${chessGame.whiteRating ?: "—"} vs ${chessGame.blackRating ?: "—"} • ${chessGame.resultText} • ${chessGame.timeClass}" + if (chessGame.rated) " • rated" else "",
                            fontSize = 13.sp, lineHeight = 17.sp,
                            color = CmMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (index < state.chessComGames.lastIndex) {
                        HorizontalDivider(color = CmBorder)
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        ChessDialogShell(
            title = "Paste PGN",
            onDismiss = { showPasteDialog = false },
            confirmText = "Load game",
            onConfirm = {
                viewModel.importText(pasteText, "pasted PGN")
                pasteText = ""
                showPasteDialog = false
            },
            confirmEnabled = pasteText.isNotBlank()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a PGN from Chess.com, Lichess, or a file.",
                    color = CmMuted,
                    fontSize = 15.sp, lineHeight = 21.sp
                )
                ChessDialogTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    placeholder = "1. e4 e5 2. Nf3 …",
                    minLines = 6
                )
            }
        }
    }
}

@Composable
private fun LandingHeader(onSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CmSurface)
                .border(1.dp, CmBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.piece_wn),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(28.dp)
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Wordmark()
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = HeaderIconTint, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun FeatureCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .height(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CmStrengthBrush)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon()
        Spacer(Modifier.height(3.dp))
        Text(text = title, color = CmText, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = CmMuted,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        color = CmText,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 10.dp)
    )
}

@Composable
private fun SampleGameCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .height(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CmStrengthBrush)
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(84.dp).fillMaxHeight()) {
            CheckerThumb(modifier = Modifier.fillMaxSize())
            Image(
                painter = painterResource(R.drawable.piece_wn),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.align(Alignment.Center).size(44.dp)
            )
        }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(text = "Opera Game", color = CmText, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Morphy vs Duke Karl • Paris 1858",
                color = CmMuted,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .padding(end = 12.dp)
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CmGreenBrush)
                .border(1.dp, CmGreenBorder, RoundedCornerShape(12.dp))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = "Load sample game", tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun PresetCardView(
    preset: AnalysisPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CmStrengthBrush)
            .then(if (selected) Modifier.border(2.dp, CmAccent, RoundedCornerShape(14.dp)) else Modifier)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (preset) {
            AnalysisPreset.QUICK -> BoltGlyph(modifier = Modifier.size(40.dp))
            AnalysisPreset.BALANCED -> StopwatchGlyph(modifier = Modifier.size(40.dp))
            AnalysisPreset.DEEP -> RocketGlyph(modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(text = preset.label, color = CmText, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(text = "depth ${preset.depth}", color = CmMuted, fontSize = 12.sp, maxLines = 1)
    }
}

private fun epochDayLabel(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val format = java.text.SimpleDateFormat("d MMM yyyy", Locale.US)
    return format.format(java.util.Date(epochMs * if (epochMs < 10_000_000_000L) 1000L else 1L))
}

/**
 * Landing-screen account card. Unlinked: a single green "Link your
 * Chess.com account" button. Linked: the real Chess.com avatar (loaded
 * from Chess.com's API, like player avatars), the username, and
 * Refresh/Unlink actions; the account's games list below loads
 * automatically on every open.
 */
@Composable
private fun LinkedAccountCard(
    state: ChessUiState,
    onLink: () -> Unit,
    onUnlink: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val linked = state.linkedChessComUsername.trim()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CmStrengthBrush)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (linked.isBlank()) {
            Text(
                text = "Link your Chess.com account",
                color = CmText,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = "Your latest Chess.com games will be listed here every time you open the app — just tap one to review it. No password needed, only your public username.",
                color = CmMuted,
                fontSize = 13.sp,
                lineHeight = 17.sp
            )
            GreenCtaButton(
                text = "Link Chess.com account",
                onClick = onLink,
                fontSizeSp = 16f,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CmButtonBg)
                        .border(1.dp, CmBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = linked.take(1).uppercase(),
                        color = CmText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (state.linkedAvatarUrl.isNotBlank()) {
                        RemoteAvatarImage(url = state.linkedAvatarUrl, modifier = Modifier.fillMaxSize())
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "@$linked",
                        color = CmText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.isLoadingChessCom) {
                            "Loading your games…"
                        } else {
                            "Linked — your latest games load automatically"
                        },
                        color = CmMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRefresh, enabled = !state.isLoadingChessCom) {
                    Text("Refresh games", color = CmAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onUnlink) {
                    Text("Unlink", color = Color(0xFFFF7769), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** One of the linked account's Chess.com games on the landing screen. */
@Composable
private fun ChessComGameRow(
    chessGame: ChessComGameSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CmStrengthBrush)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = "${chessGame.whiteUsername} vs ${chessGame.blackUsername}",
            color = CmText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(
                "${chessGame.whiteRating ?: "—"} vs ${chessGame.blackRating ?: "—"}",
                chessGame.resultText.takeIf { it.isNotBlank() },
                chessGame.timeClass.takeIf { it.isNotBlank() },
                "rated".takeIf { chessGame.rated },
                epochDayLabel(chessGame.endTimeSec).takeIf { it.isNotBlank() }
            ).joinToString(" • "),
            color = CmMuted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** One locally stored reviewed game in "Recent reviews". */
@Composable
private fun StoredGameRow(
    stored: StoredGameSummary,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CmStrengthBrush)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (stored.whiteUsername.isNotBlank() && stored.blackUsername.isNotBlank()) {
                    "${stored.whiteUsername} vs ${stored.blackUsername}"
                } else {
                    stored.title
                },
                color = CmText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    stored.result.takeIf { it.isNotBlank() && it != "*" },
                    "${stored.moveCount} moves",
                    "analysed".takeIf { stored.hasAnalyses },
                    stored.source.takeIf { it.isNotBlank() },
                    epochDayLabel(stored.reviewedAtMs).takeIf { it.isNotBlank() }
                ).joinToString(" • "),
                color = CmMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onRemove) {
            Text("Remove", color = Color(0xFFFF7769), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LandingContent(
    state: ChessUiState,
    onPreset: (AnalysisPreset) -> Unit,
    onAutoAnalyze: (Boolean) -> Unit,
    onSound: (Boolean) -> Unit,
    onArrows: (Boolean) -> Unit,
    onAnimate: (Boolean) -> Unit,
    onChessCom: () -> Unit,
    onPaste: () -> Unit,
    onOpenFile: () -> Unit,
    onSample: () -> Unit,
    onOpenStoredGame: (String) -> Unit,
    onRemoveStoredGame: (String) -> Unit,
    onOpenChessComGame: (ChessComGameSummary) -> Unit,
    onUnlinkAccount: () -> Unit,
    onRefreshAccount: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LinkedAccountCard(
                state = state,
                onLink = onChessCom,
                onUnlink = onUnlinkAccount,
                onRefresh = onRefreshAccount,
                modifier = Modifier.padding(horizontal = 12.dp).padding(top = 6.dp)
            )
        }
        if (state.linkedChessComUsername.isNotBlank() && state.chessComGames.isNotEmpty()) {
            item { SectionHeader("Your Chess.com games") }
            items(state.chessComGames) { chessGame ->
                ChessComGameRow(
                    chessGame = chessGame,
                    onClick = { onOpenChessComGame(chessGame) },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
        if (state.storedGames.isNotEmpty()) {
            item { SectionHeader("Recent reviews") }
            items(state.storedGames, key = { it.id }) { stored ->
                StoredGameRow(
                    stored = stored,
                    onClick = { onOpenStoredGame(stored.id) },
                    onRemove = { onRemoveStoredGame(stored.id) },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
        item {
            LazyRow(
                modifier = Modifier.padding(top = 6.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FeatureCard(title = "Import Chess.com", subtitle = "Fetch recent games", onClick = onChessCom) {
                        BoardPlusGlyph(modifier = Modifier.size(34.dp))
                    }
                }
                item {
                    FeatureCard(title = "Paste PGN", subtitle = "Paste any PGN text", onClick = onPaste) {
                        DocGlyph(modifier = Modifier.size(34.dp))
                    }
                }
                item {
                    FeatureCard(title = "Open file", subtitle = "From your device", onClick = onOpenFile) {
                        FolderGlyph(modifier = Modifier.size(34.dp))
                    }
                }
                item {
                    FeatureCard(title = "Sample game", subtitle = "Opera Game, 1858", onClick = onSample) {
                        Image(
                            painter = painterResource(R.drawable.piece_wn),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
        item { SectionHeader("Sample game") }
        item { SampleGameCard(onClick = onSample) }
        item { SectionHeader("Review options") }
        item {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalysisPreset.entries.forEach { preset ->
                    PresetCardView(
                        preset = preset,
                        selected = preset == state.preset,
                        onClick = { onPreset(preset) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CmStrengthBrush)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BoardOptionRow("Auto-analyze on import", state.autoAnalyze, onAutoAnalyze)
                    BoardOptionRow("Move sounds", state.soundEnabled, onSound)
                    BoardOptionRow("Best-move arrow", state.showArrows, onArrows)
                    BoardOptionRow("Piece animation", state.animateMoves, onAnimate)
                }
            }
        }
        item {
            Box(modifier = Modifier.padding(horizontal = 12.dp).padding(top = 40.dp)) {
                GreenCtaButton(
                    text = "Import a game",
                    onClick = onOpenFile,
                    fontSizeSp = 20f,
                    modifier = Modifier.fillMaxWidth().height(58.dp)
                )
            }
        }
        item {
            Text(
                text = "Built by Laiser with love © 2026",
                color = CmMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )
        }
    }
}

/**
 * Chess.com-style dialog shell: flat dark panel, heavy left-aligned title,
 * and a button row (flat dark dismiss + green lip CTA confirm) instead of
 * Material text buttons.
 */
@Composable
private fun ChessDialogShell(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String?,
    onConfirm: (() -> Unit)?,
    confirmEnabled: Boolean = true,
    dismissText: String = "Cancel",
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CmSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = title,
                    color = CmText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                content()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CmButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CmButtonBg,
                            contentColor = CmText
                        )
                    ) {
                        Text(dismissText, fontWeight = FontWeight.Bold)
                    }
                    if (confirmText != null) {
                        GreenCtaButton(
                            text = confirmText,
                            onClick = { onConfirm?.invoke() },
                            enabled = confirmEnabled,
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Inset dark text field in the Chess.com style: no floating label, just a
 * grey placeholder on a sunken panel.
 */
@Composable
private fun ChessDialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = false,
    minLines: Int = 1
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF211E1B))
            .border(1.dp, CmBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = if (singleLine) 1 else 12,
            textStyle = TextStyle(color = CmText, fontSize = 15.sp),
            cursorBrush = SolidColor(CmAccent),
            decorationBox = { innerTextField ->
                if (value.isEmpty()) {
                    Text(placeholder, color = CmMuted, fontSize = 15.sp)
                }
                innerTextField()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StatusCard(engineStatus: String, message: String, scanProgress: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CmSurface,
        contentColor = CmText,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(engineStatus, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (scanProgress.isNotBlank()) {
                Text(scanProgress, fontSize = 15.sp, lineHeight = 21.sp)
            }
            if (message.isNotBlank()) {
                Text(message, fontSize = 15.sp, lineHeight = 21.sp, color = CmMuted)
            }
        }
    }
}

private enum class ReviewTab {
    EXPLAIN,
    BEST,
    SHOW,
    RETRY,
    SKILLS
}

/** Interactive trainer modes that take over board taps. */
private enum class QuizKind {
    NONE,
    RETRY,
    SKILL
}

internal data class SkillDrill(
    val category: String,
    val ply: Int,
    val answerUci: String,
    val bestSan: String
)

private fun skillPieceValue(type: PieceType): Int = when (type) {
    PieceType.PAWN -> 100
    PieceType.KNIGHT -> 300
    PieceType.BISHOP -> 300
    PieceType.ROOK -> 500
    PieceType.QUEEN -> 900
    PieceType.KING -> 10_000
}

/** Squares the piece on [square] attacks in [position] (pseudo-attacks). */
internal fun pieceAttackSquares(position: Position, square: Int): List<Int> {
    val piece = position.pieceAt(square) ?: return emptyList()
    val file = fileOf(square)
    val rank = rankOf(square)
    fun inside(f: Int, r: Int): Boolean = f in 0..7 && r in 0..7
    val result = mutableListOf<Int>()
    when (piece.type) {
        PieceType.PAWN -> {
            val dr = if (piece.color == ChessColor.WHITE) 1 else -1
            for (df in intArrayOf(-1, 1)) {
                if (inside(file + df, rank + dr)) result.add(squareAt(file + df, rank + dr))
            }
        }
        PieceType.KNIGHT -> {
            for ((df, dr) in KNIGHT_JUMP_OFFSETS) {
                if (inside(file + df, rank + dr)) result.add(squareAt(file + df, rank + dr))
            }
        }
        PieceType.KING -> {
            for (df in -1..1) {
                for (dr in -1..1) {
                    if (df != 0 || dr != 0) {
                        if (inside(file + df, rank + dr)) result.add(squareAt(file + df, rank + dr))
                    }
                }
            }
        }
        PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN -> {
            val directions = mutableListOf<Pair<Int, Int>>()
            if (piece.type != PieceType.ROOK) {
                directions += listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
            }
            if (piece.type != PieceType.BISHOP) {
                directions += listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
            }
            for ((df, dr) in directions) {
                var f = file + df
                var r = rank + dr
                while (inside(f, r)) {
                    val target = squareAt(f, r)
                    result.add(target)
                    if (position.pieceAt(target) != null) break
                    f += df
                    r += dr
                }
            }
        }
    }
    return result
}

private val KNIGHT_JUMP_OFFSETS = listOf(
    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
    1 to -2, 1 to 2, 2 to -1, 2 to 1
)

/**
 * Centre squares controlled by the piece that just moved at [ply] —
 * the orange "idea" arrows in the reference review (Nc6 defending e5
 * and eyeing d4, c3 covering b4/d4, Bc5 aiming into the centre). At
 * most two targets: enemy-occupied first, then defended own pieces,
 * then empty centre squares, closest to the centre first.
 */
internal fun attackTargetsFor(game: LoadedGame, ply: Int): List<Int> {
    if (ply <= 0) return emptyList()
    val after = game.positions.getOrNull(ply) ?: return emptyList()
    val move = game.moves.getOrNull(ply - 1) ?: return emptyList()
    val moverPiece = after.pieceAt(move.to) ?: return emptyList()
    val controlled = pieceAttackSquares(after, move.to).filter { square ->
        fileOf(square) in 1..5 && rankOf(square) in 3..4
    }
    val centreSquares = listOf(
        squareAt(3, 3), squareAt(4, 3), squareAt(3, 4), squareAt(4, 4)
    )
    fun centrality(square: Int): Int = centreSquares.minOf { centre ->
        abs(fileOf(square) - fileOf(centre)) + abs(rankOf(square) - rankOf(centre))
    }
    fun occupancyRank(square: Int): Int {
        val occupant = after.pieceAt(square) ?: return 2
        return if (occupant.color == moverPiece.color) 1 else 0
    }
    return controlled
        .sortedWith(compareBy<Int> { square -> occupancyRank(square) }.thenBy { square -> centrality(square) })
        .take(2)
}

/**
 * Skills drills built from this game's own analysis, in the reference
 * app's order of preference: Equal Trades (the engine's best move is a
 * capture trading equal-valued pieces), then Find the Best Move (the
 * missed-best moments), then Opening Moves (the book moves that were
 * played). Capped at ten drills.
 */
internal fun buildSkillDrills(
    game: LoadedGame,
    analyses: Map<Int, PositionAnalysis>,
    moveLabels: Map<Int, MoveLabel>
): List<SkillDrill> {
    val equalTrades = mutableListOf<SkillDrill>()
    for (ply in 1..game.moves.size) {
        val before = game.positions.getOrNull(ply - 1) ?: continue
        val analysis = analyses[ply - 1] ?: continue
        val uci = analysis.bestMove?.takeIf { it.isNotBlank() } ?: continue
        val move = before.findLegalByUci(uci) ?: continue
        val captured = before.pieceAt(move.to) ?: continue
        val moverPiece = before.pieceAt(move.from) ?: continue
        if (skillPieceValue(captured.type) == skillPieceValue(moverPiece.type)) {
            equalTrades += SkillDrill(
                category = "Equal Trades",
                ply = ply,
                answerUci = uci,
                bestSan = analysis.bestSan?.takeIf { it.isNotBlank() }
                    ?: runCatching { before.toSan(move) }.getOrNull().orEmpty()
            )
        }
    }
    if (equalTrades.isNotEmpty()) return equalTrades.take(10)

    val bestMoves = moveLabels.entries
        .filter { it.value.label in setOf("Mistake", "Blunder", "Miss") }
        .sortedBy { it.key }
        .mapNotNull { (index, _) ->
            val analysis = analyses[index] ?: return@mapNotNull null
            val uci = analysis.bestMove?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            SkillDrill(
                category = "Find the Best Move",
                ply = index + 1,
                answerUci = uci,
                bestSan = analysis.bestSan?.takeIf { it.isNotBlank() }
                    ?: runCatching {
                        game.positions[index].findLegalByUci(uci)
                            ?.let { game.positions[index].toSan(it) }
                    }.getOrNull().orEmpty()
            )
        }
    if (bestMoves.isNotEmpty()) return bestMoves.take(10)

    val opening = moveLabels.entries
        .filter { it.value.label == "Book" }
        .sortedBy { it.key }
        .mapNotNull { (index, _) ->
            val move = game.moves.getOrNull(index) ?: return@mapNotNull null
            SkillDrill(
                category = "Opening Moves",
                ply = index + 1,
                answerUci = move.uci(),
                bestSan = game.sans.getOrNull(index).orEmpty()
            )
        }
    return opening.take(10)
}

private enum class AnalysisTab(val label: String) {
    MOVES("Moves"),
    ENGINE("Engine"),
    GAME("Game")
}

@Composable
private fun ImportMenu(
    onPaste: () -> Unit,
    onOpenFile: () -> Unit,
    onSample: () -> Unit,
    onChessCom: () -> Unit,
    modifier: Modifier = Modifier,
    buttonLabel: String = "Import \u25be",
    actionStyle: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        if (actionStyle) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CmButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CmButtonBg,
                    contentColor = CmText
                )
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(buttonLabel, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedButton(onClick = { expanded = true }, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, CmButtonBorder), colors = ButtonDefaults.outlinedButtonColors(containerColor = CmButtonBg, contentColor = CmText), contentPadding = PaddingValues(horizontal = 16.dp)) { Text(buttonLabel) }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Paste PGN", color = CmText) }, onClick = { expanded = false; onPaste() })
            DropdownMenuItem(text = { Text("Import from Chess.com", color = CmText) }, onClick = { expanded = false; onChessCom() })
            DropdownMenuItem(text = { Text("Open file", color = CmText) }, onClick = { expanded = false; onOpenFile() })
            DropdownMenuItem(text = { Text("Load sample game", color = CmText) }, onClick = { expanded = false; onSample() })
        }
    }
}
private fun engineMetaText(state: ChessUiState): String = buildString {
    if (state.liveDepth > 0) append("depth ${state.liveDepth}")
    state.liveNodes?.let {
        if (isNotEmpty()) append(" • ")
        append("nodes $it")
    }
    state.liveNps?.let {
        if (isNotEmpty()) append(" • ")
        append("$it nps")
    }
}

/**
 * Scan progress panel shown under the board while a game scan runs:
 * centred whole-percent readout over a progress bar, as in the
 * reference Game Review screens (0% → 100%, then the summary opens).
 */
@Composable
private fun ScanProgressPanel(
    state: ChessUiState,
    modifier: Modifier = Modifier
) {
    val percent = scanPercentOf(state.scanCurrent, state.scanTotal)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CmSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$percent%",
            color = CmText,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(CmTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percent / 100f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFF1F1F1))
            )
        }
    }
}

@Composable
private fun AnalysisStatusStrip(
    state: ChessUiState,
    displayIndex: Int,
    totalMoves: Int,
    turnText: String,
    statusText: String,
    onStop: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CmSurface,
        contentColor = CmText,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Move $displayIndex/$totalMoves \u2022 $turnText to move \u2022 $statusText" +
                        (if (state.isScanning) " \u2022 " + state.scanProgressText.ifBlank { "Scanning\u2026" } else ""),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val meta = engineMetaText(state)
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        fontSize = 11.sp,
                        color = CmMuted,
                        maxLines = 1
                    )
                }
                if (state.isScanning || state.isSearching) {
                    OutlinedButton(
                        onClick = onStop,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CmButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CmButtonBg,
                            contentColor = CmText
                        ),
                    ) { Text("Stop") }
                }
            }
            if (state.isScanning) {
                val fraction = if (state.scanTotal > 0) {
                    state.scanCurrent.toFloat() / state.scanTotal.toFloat()
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = CmAccent,
                    trackColor = CmTrack,
                    strokeCap = StrokeCap.Round
                )
            } else if (state.isSearching) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CmAccent, trackColor = CmTrack, strokeCap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun ChessPresetChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(if (selected) Modifier.background(CmGreenBrush) else Modifier.background(CmButtonBg))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else CmText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun GreenCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    large: Boolean = false,
    fontSizeSp: Float = 0f,
    letterSpacingSp: Float = 0f
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "ctaPress"
    )
    Box(
        modifier = modifier
            .shadow(if (pressed) 2.dp else 4.dp, RoundedCornerShape(12.dp), clip = false, ambientColor = Color(0x66000000), spotColor = Color(0x80000000))
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .background(CmGreenBrush, RoundedCornerShape(12.dp))
            .border(1.dp, CmGreenBorder, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = null) { onClick() }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 5f else 0f
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = if (fontSizeSp > 0f) fontSizeSp.sp else if (large) 22.sp else 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = letterSpacingSp.sp,
            maxLines = 1
        )
    }
}
@Composable
private fun PawnGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color, radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.21f))
        drawRect(color, Offset(w * 0.24f, h * 0.42f), Size(w * 0.52f, h * 0.10f))
        val body = Path().apply {
            moveTo(w * 0.31f, h * 0.57f)
            lineTo(w * 0.69f, h * 0.57f)
            cubicTo(w * 0.73f, h * 0.73f, w * 0.79f, h * 0.84f, w * 0.88f, h * 0.90f)
            lineTo(w * 0.12f, h * 0.90f)
            cubicTo(w * 0.21f, h * 0.84f, w * 0.27f, h * 0.73f, w * 0.31f, h * 0.57f)
            close()
        }
        drawPath(body, color)
        drawRect(color, Offset(w * 0.13f, h * 0.905f), Size(w * 0.74f, h * 0.09f))
    }
}

@Composable
private fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PawnGlyph(color = CmAccent, modifier = Modifier.size(width = 24.dp, height = 29.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Chess Review Studio",
            color = CmText,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
            maxLines = 1
        )
    }
}

@Composable
private fun OptionsGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = listOf(0.27f, 0.5f, 0.73f)
        val knobs = listOf(0.75f, 0.38f, 0.67f)
        cy.forEachIndexed { i, y ->
            drawLine(color, Offset(w * 0.12f, h * y), Offset(w * 0.88f, h * y), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
            drawCircle(CmBackground, radius = w * 0.11f, center = Offset(w * knobs[i], h * y))
            drawCircle(color, radius = w * 0.11f, center = Offset(w * knobs[i], h * y), style = Stroke(width = w * 0.09f))
        }
    }
}

@Composable
private fun MinusCircleGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color, radius = w * 0.36f, center = Offset(w / 2, h / 2), style = Stroke(width = w * 0.095f))
        drawLine(color, Offset(w * 0.33f, h * 0.5f), Offset(w * 0.67f, h * 0.5f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
    }
}

@Composable
private fun BoltGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.06f)
            lineTo(w * 0.21f, h * 0.58f)
            lineTo(w * 0.44f, h * 0.58f)
            lineTo(w * 0.38f, h * 0.94f)
            lineTo(w * 0.79f, h * 0.42f)
            lineTo(w * 0.54f, h * 0.42f)
            close()
        }
        drawPath(bolt, Color(0xFFF7C631))
    }
}

@Composable
private fun HomeGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val house = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.92f, h * 0.45f)
            lineTo(w * 0.80f, h * 0.45f)
            lineTo(w * 0.80f, h * 0.92f)
            lineTo(w * 0.62f, h * 0.92f)
            lineTo(w * 0.62f, h * 0.66f)
            lineTo(w * 0.38f, h * 0.66f)
            lineTo(w * 0.38f, h * 0.92f)
            lineTo(w * 0.20f, h * 0.92f)
            lineTo(w * 0.20f, h * 0.45f)
            lineTo(w * 0.08f, h * 0.45f)
            close()
        }
        drawPath(house, color)
    }
}

@Composable
private fun StopwatchGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFFB9B9B9), Offset(w * 0.40f, h * 0.06f), Size(w * 0.20f, h * 0.11f))
        drawLine(Color(0xFFB9B9B9), Offset(w * 0.5f, h * 0.17f), Offset(w * 0.5f, h * 0.27f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawCircle(CmAccent, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.59f), style = Stroke(width = w * 0.09f))
        drawLine(Color(0xFFF1F1F1), Offset(w * 0.5f, h * 0.59f), Offset(w * 0.5f, h * 0.40f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
        drawLine(Color(0xFFF1F1F1), Offset(w * 0.5f, h * 0.59f), Offset(w * 0.65f, h * 0.68f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    }
}

@Composable
private fun RocketGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            cubicTo(w * 0.64f, h * 0.18f, w * 0.71f, h * 0.34f, w * 0.71f, h * 0.52f)
            lineTo(w * 0.5f, h * 0.65f)
            lineTo(w * 0.29f, h * 0.52f)
            cubicTo(w * 0.29f, h * 0.34f, w * 0.36f, h * 0.18f, w * 0.5f, h * 0.06f)
            close()
        }
        drawPath(body, Color(0xFFB9B9B9))
        drawCircle(Color(0xFF22211F), radius = w * 0.095f, center = Offset(w * 0.5f, h * 0.33f))
        val finL = Path().apply {
            moveTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.17f, h * 0.77f)
            lineTo(w * 0.35f, h * 0.70f)
            close()
        }
        val finR = Path().apply {
            moveTo(w * 0.70f, h * 0.52f)
            lineTo(w * 0.83f, h * 0.77f)
            lineTo(w * 0.65f, h * 0.70f)
            close()
        }
        drawPath(finL, Color(0xFF8E959B))
        drawPath(finR, Color(0xFF8E959B))
        val flame = Path().apply {
            moveTo(w * 0.43f, h * 0.63f)
            lineTo(w * 0.57f, h * 0.63f)
            lineTo(w * 0.5f, h * 0.88f)
            close()
        }
        drawPath(flame, Color(0xFFE8B93B))
    }
}

@Composable
private fun BoardPlusGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bx = w * 0.08f
        val by = h * 0.17f
        val cell = w * 0.34f
        drawRect(Color(0xFF739552), Offset(bx, by), Size(cell, cell))
        drawRect(Color(0xFFEBECD0), Offset(bx + cell, by), Size(cell, cell))
        drawRect(Color(0xFFEBECD0), Offset(bx, by + cell), Size(cell, cell))
        drawRect(Color(0xFF739552), Offset(bx + cell, by + cell), Size(cell, cell))
        val cx = w * 0.78f
        val cy = h * 0.79f
        val r = w * 0.205f
        drawCircle(CmAccent, radius = r, center = Offset(cx, cy))
        drawLine(Color.White, Offset(cx, cy - r * 0.55f), Offset(cx, cy + r * 0.55f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx - r * 0.55f, cy), Offset(cx + r * 0.55f, cy), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    }
}

@Composable
private fun DocGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val page = Path().apply {
            moveTo(w * 0.29f, h * 0.08f)
            lineTo(w * 0.60f, h * 0.08f)
            lineTo(w * 0.81f, h * 0.29f)
            lineTo(w * 0.81f, h * 0.92f)
            lineTo(w * 0.29f, h * 0.92f)
            close()
        }
        drawPath(page, Color(0xFFD5A47D))
        val fold = Path().apply {
            moveTo(w * 0.60f, h * 0.08f)
            lineTo(w * 0.60f, h * 0.29f)
            lineTo(w * 0.81f, h * 0.29f)
            close()
        }
        drawPath(fold, Color(0xFFB98A5F))
        listOf(0.46f, 0.58f, 0.70f).forEachIndexed { i, y ->
            val endX = if (i == 2) 0.65f else 0.71f
            drawLine(Color(0xFF5B4632), Offset(w * 0.40f, h * y), Offset(w * endX, h * y), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun FolderGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val folder = Path().apply {
            moveTo(w * 0.12f, h * 0.31f)
            cubicTo(w * 0.12f, h * 0.25f, w * 0.17f, h * 0.21f, w * 0.23f, h * 0.21f)
            lineTo(w * 0.44f, h * 0.21f)
            lineTo(w * 0.54f, h * 0.35f)
            lineTo(w * 0.86f, h * 0.35f)
            cubicTo(w * 0.92f, h * 0.35f, w * 0.96f, h * 0.39f, w * 0.96f, h * 0.45f)
            lineTo(w * 0.96f, h * 0.79f)
            cubicTo(w * 0.96f, h * 0.85f, w * 0.92f, h * 0.89f, w * 0.86f, h * 0.89f)
            lineTo(w * 0.23f, h * 0.89f)
            cubicTo(w * 0.17f, h * 0.89f, w * 0.12f, h * 0.85f, w * 0.12f, h * 0.79f)
            close()
        }
        drawPath(folder, Color(0xFF749BBF))
    }
}

@Composable
private fun CheckerThumb(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = size.width / 4f
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                val c = if ((row + col) % 2 == 0) Color(0xFFEBECD0) else Color(0xFF739552)
                drawRect(c, Offset(col * cell, row * cell), Size(cell, cell))
            }
        }
    }
}

/** Piece a SAN token belongs to (pawn moves start with a file letter). */
private fun sanPieceType(san: String): PieceType? {
    if (san.isEmpty() || san.startsWith("O-O")) return null
    return when (san[0]) {
        'K' -> PieceType.KING
        'Q' -> PieceType.QUEEN
        'R' -> PieceType.ROOK
        'B' -> PieceType.BISHOP
        'N' -> PieceType.KNIGHT
        in 'a'..'h' -> PieceType.PAWN
        else -> null
    }
}

/**
 * SAN shown with the real PNG piece image instead of a unicode chess
 * glyph (e.g. the white knight image followed by "f3").
 */
@Composable
private fun FigurineSan(
    san: String,
    isWhite: Boolean,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    val pieceType = sanPieceType(san)
    val shownSan = if (pieceType != null && pieceType != PieceType.PAWN) san.substring(1) else san
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (pieceType != null) {
            Image(
                painter = painterResource(
                    pieceDrawableRes(Piece(pieceType, if (isWhite) ChessColor.WHITE else ChessColor.BLACK))
                ),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((fontSize.value * 1.15f).dp)
            )
        }
        Text(
            text = shownSan,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1
        )
    }
}

private fun clockSeconds(raw: String?): Int? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.trim().split(":")
    if (parts.size !in 2..3) return null
    val nums = parts.map { it.toDoubleOrNull() ?: return null }
    val total = if (nums.size == 3) nums[0] * 3600 + nums[1] * 60 + nums[2] else nums[0] * 60 + nums[1]
    return total.roundToInt()
}

private fun initialClockSeconds(game: LoadedGame): Int? {
    val tc = game.headers["TimeControl"]?.trim().orEmpty()
    val match = Regex("^\\d+(\\+\\d+)?$").matchEntire(tc) ?: return null
    return match.value.substringBefore('+').toIntOrNull()
}

private fun hasClocks(game: LoadedGame): Boolean {
    if (game.moves.isEmpty()) return false
    val series = game.clocks.size == game.moves.size && game.clocks.any { clockSeconds(it) != null }
    return series || initialClockSeconds(game) != null
}

private fun clockRemainingAt(game: LoadedGame, displayIndex: Int, isWhite: Boolean): Int? {
    val upto = minOf(displayIndex, game.moves.size)
    for (i in (upto - 1) downTo 0) {
        val moverWhite = game.positions[i].turn == ChessColor.WHITE
        if (moverWhite == isWhite) {
            clockSeconds(game.clocks.getOrNull(i))?.let { return it }
        }
    }
    initialClockSeconds(game)?.let { return it }
    for (i in game.moves.indices) {
        val moverWhite = game.positions[i].turn == ChessColor.WHITE
        if (moverWhite == isWhite) clockSeconds(game.clocks.getOrNull(i))?.let { return it }
    }
    return null
}

private fun formatClock(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    return if (s >= 3600) {
        String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
    } else {
        String.format(Locale.US, "%d:%02d", s / 60, s % 60)
    }
}

@Composable
private fun BulbGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            cubicTo(w * 0.71f, h * 0.06f, w * 0.83f, h * 0.26f, w * 0.81f, h * 0.45f)
            cubicTo(w * 0.79f, h * 0.59f, w * 0.69f, h * 0.65f, w * 0.65f, h * 0.74f)
            lineTo(w * 0.35f, h * 0.74f)
            cubicTo(w * 0.31f, h * 0.65f, w * 0.21f, h * 0.59f, w * 0.19f, h * 0.45f)
            cubicTo(w * 0.17f, h * 0.26f, w * 0.29f, h * 0.06f, w * 0.5f, h * 0.06f)
            close()
        }
        drawPath(path, color)
        drawRect(color, Offset(w * 0.42f, h * 0.79f), Size(w * 0.16f, h * 0.07f))
    }
}

@Composable
private fun SearchStarGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.42f, h * 0.42f)
        val radius = w * 0.30f
        drawCircle(color, radius, center, style = Stroke(width = w * 0.11f))
        drawLine(
            color,
            Offset(w * 0.64f, h * 0.64f),
            Offset(w * 0.89f, h * 0.89f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round
        )
        val star = Path().apply {
            val outer = radius * 0.58f
            val inner = radius * 0.26f
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val angle = Math.toRadians(-90.0 + i * 36.0)
                val x = center.x + (r * kotlin.math.cos(angle)).toFloat()
                val y = center.y + (r * kotlin.math.sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(star, color)
    }
}

@Composable
private fun BookGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.24f)
            cubicTo(w * 0.36f, h * 0.11f, w * 0.20f, h * 0.09f, w * 0.06f, h * 0.15f)
            lineTo(w * 0.06f, h * 0.81f)
            cubicTo(w * 0.20f, h * 0.75f, w * 0.36f, h * 0.77f, w * 0.5f, h * 0.89f)
            cubicTo(w * 0.64f, h * 0.77f, w * 0.80f, h * 0.75f, w * 0.94f, h * 0.81f)
            lineTo(w * 0.94f, h * 0.15f)
            cubicTo(w * 0.80f, h * 0.09f, w * 0.64f, h * 0.11f, w * 0.5f, h * 0.24f)
            close()
        }
        drawPath(path, color)
        val spineColor = Color(0xFFC49A6B)
        drawPath(
            path = Path().apply {
                moveTo(w * 0.5f, h * 0.26f)
                lineTo(w * 0.5f, h * 0.87f)
            },
            color = spineColor,
            style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Punctuation glyphs for the classification badges. Best (star),
 * Excellent (thumbs-up), Good (check), Book (open book), Forced
 * (arrow) and Miss (X) are drawn as vector shapes in
 * [ClassificationIcon] instead of text.
 */
internal fun classificationPunctuation(label: String?): String? = when (label) {
    "Brilliant" -> "!!"
    "Great" -> "!"
    "Tricky" -> "!?"
    "Inaccuracy" -> "?!"
    "Mistake" -> "?"
    "Blunder" -> "??"
    else -> null
}

/**
 * The official-style classification badge: a glossy coloured disc with
 * a white glyph and the same soft drop shadow the reference icons use
 * (lighter top-left crescent, diagonal sheen, shaded bottom rim).
 * The glyphs and colours are Chess.com's published classification set
 * (Brilliant !!, Great !, Best star, Excellent thumbs-up, Good check,
 * Book open book, Forced arrow, Inaccuracy ?!, Mistake ?, Miss X,
 * Blunder ??, Tricky !?), drawn natively as vectors so they stay
 * sharp at every size the UI uses instead of shipping image files.
 */
@Composable
private fun ClassificationIcon(label: String?, modifier: Modifier = Modifier) {
    if (label == null) {
        Box(modifier = modifier)
        return
    }
    val color = classificationBadgeColor(label)
    val shadowColor = Color.Black.copy(alpha = 0.20f)
    BoxWithConstraints(modifier = modifier.clip(CircleShape), contentAlignment = Alignment.Center) {
        val diameter = minOf(maxWidth, maxHeight)
        // Glossy disc: base colour, vertical gloss gradient, diagonal
        // sheen clipped to the circle, top-left crescent, bottom rim.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameterPx = minOf(size.width, size.height)
            val radius = diameterPx / 2f
            drawCircle(color, radius = radius, center = center)
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.10f)
                    ),
                    startY = 0f,
                    endY = size.height
                ),
                radius = radius,
                center = center
            )
            clipPath(Path().apply { addOval(Rect(center - Offset(radius, radius), Size(size.width, size.height))) }) {
                withTransform({ rotate(-28f, center) }) {
                    drawRect(
                        Color.White.copy(alpha = 0.09f),
                        topLeft = Offset(center.x - radius * 0.10f, center.y - radius * 2.2f),
                        size = Size(radius * 0.85f, radius * 4.4f)
                    )
                    drawRect(
                        Color.White.copy(alpha = 0.05f),
                        topLeft = Offset(center.x + radius * 0.85f, center.y - radius * 2.2f),
                        size = Size(radius * 0.40f, radius * 4.4f)
                    )
                }
            }
            drawArc(
                color = Color.White.copy(alpha = 0.28f),
                startAngle = 165f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(diameterPx, diameterPx),
                style = Stroke(width = radius * 0.07f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.Black.copy(alpha = 0.16f),
                startAngle = 30f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(diameterPx, diameterPx),
                style = Stroke(width = radius * 0.07f, cap = StrokeCap.Round)
            )
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (label) {
                "Best" -> Canvas(modifier = Modifier.size(diameter * 0.64f)) {
                    withTransform({ translate(left = size.width * 0.04f, top = size.height * 0.05f) }) {
                        drawPath(starBadgePath(), shadowColor, style = Stroke(width = size.width * 0.05f, join = StrokeJoin.Round))
                        drawPath(starBadgePath(), shadowColor)
                    }
                    drawPath(starBadgePath(), Color.White, style = Stroke(width = size.width * 0.05f, join = StrokeJoin.Round))
                    drawPath(starBadgePath(), Color.White)
                }
                "Excellent" -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        Icons.Filled.ThumbUp,
                        contentDescription = null,
                        tint = shadowColor,
                        modifier = Modifier.size(diameter * 0.60f)
                            .offset(x = diameter * 0.04f, y = diameter * 0.05f)
                    )
                    Icon(
                        Icons.Filled.ThumbUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(diameter * 0.60f)
                    )
                }
                "Good" -> Canvas(modifier = Modifier.size(diameter * 0.60f)) {
                    fun checkPath() = Path().apply {
                        moveTo(size.width * 0.12f, size.height * 0.52f)
                        lineTo(size.width * 0.24f, size.height * 0.40f)
                        lineTo(size.width * 0.42f, size.height * 0.58f)
                        lineTo(size.width * 0.73f, size.height * 0.27f)
                        lineTo(size.width * 0.85f, size.height * 0.39f)
                        lineTo(size.width * 0.43f, size.height * 0.81f)
                        close()
                    }
                    withTransform({ translate(left = size.width * 0.04f, top = size.height * 0.05f) }) {
                        drawPath(checkPath(), shadowColor)
                    }
                    drawPath(checkPath(), Color.White)
                }
                "Book" -> BookGlyph(color = Color.White, modifier = Modifier.size(diameter * 0.56f))
                "Forced" -> Canvas(modifier = Modifier.size(diameter * 0.60f)) {
                    fun arrowPath() = Path().apply {
                        moveTo(size.width * 0.14f, size.height * 0.38f)
                        lineTo(size.width * 0.56f, size.height * 0.38f)
                        lineTo(size.width * 0.56f, size.height * 0.20f)
                        lineTo(size.width * 0.88f, size.height * 0.50f)
                        lineTo(size.width * 0.56f, size.height * 0.80f)
                        lineTo(size.width * 0.56f, size.height * 0.62f)
                        lineTo(size.width * 0.14f, size.height * 0.62f)
                        close()
                    }
                    withTransform({ translate(left = size.width * 0.04f, top = size.height * 0.05f) }) {
                        drawPath(arrowPath(), shadowColor)
                    }
                    drawPath(arrowPath(), Color.White)
                }
                "Miss" -> Canvas(modifier = Modifier.size(diameter * 0.56f)) {
                    val strokeWidth = size.width * 0.23f
                    withTransform({ translate(left = size.width * 0.04f, top = size.height * 0.05f) }) {
                        drawLine(shadowColor, Offset(size.width * 0.25f, size.height * 0.25f), Offset(size.width * 0.75f, size.height * 0.75f), strokeWidth = strokeWidth, cap = StrokeCap.Butt)
                        drawLine(shadowColor, Offset(size.width * 0.75f, size.height * 0.25f), Offset(size.width * 0.25f, size.height * 0.75f), strokeWidth = strokeWidth, cap = StrokeCap.Butt)
                    }
                    drawLine(Color.White, Offset(size.width * 0.25f, size.height * 0.25f), Offset(size.width * 0.75f, size.height * 0.75f), strokeWidth = strokeWidth, cap = StrokeCap.Butt)
                    drawLine(Color.White, Offset(size.width * 0.75f, size.height * 0.25f), Offset(size.width * 0.25f, size.height * 0.75f), strokeWidth = strokeWidth, cap = StrokeCap.Butt)
                }
                else -> {
                    val glyph = classificationPunctuation(label) ?: "\u2022"
                    val fontSize = with(LocalDensity.current) { (diameter * 0.52f).toPx().toSp() }
                    Text(
                        text = glyph,
                        color = shadowColor,
                        fontSize = fontSize,
                        lineHeight = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.offset(x = diameter * 0.035f, y = diameter * 0.045f)
                    )
                    Text(
                        text = glyph,
                        color = Color.White,
                        fontSize = fontSize,
                        lineHeight = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.starBadgePath(): Path {
    val center = Offset(size.width * 0.5f, size.height * 0.52f)
    val outer = size.width * 0.36f
    val inner = size.width * 0.175f
    return Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outer else inner
            val angle = Math.toRadians(-90.0 + i * 36.0)
            val x = center.x + (r * kotlin.math.cos(angle)).toFloat()
            val y = center.y + (r * kotlin.math.sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

@Composable
private fun MoveCaption(game: LoadedGame, state: ChessUiState, ply: Int, modifier: Modifier = Modifier) {
    val san = game.sans.getOrNull(ply - 1).orEmpty()
    val isWhite = game.positions[ply - 1].turn == ChessColor.WHITE
    val label = state.moveLabels[ply - 1]?.label
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = moveNumberLabel(game, ply - 1),
            color = CmMuted,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Spacer(Modifier.width(5.dp))
        FigurineSan(
            san = san,
            isWhite = isWhite,
            color = CmText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        if (label != null) {
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (label == "Book") "Book Move" else label,
                color = labelColor(label, false),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private fun playerName(game: LoadedGame, isWhite: Boolean): String {
    val key = if (isWhite) "White" else "Black"
    return game.headers[key]?.trim()?.takeIf { it.isNotBlank() } ?: key
}

private fun playerRating(game: LoadedGame, isWhite: Boolean): String? {
    val key = if (isWhite) "WhiteElo" else "BlackElo"
    return game.headers[key]?.trim()?.takeIf { it.isNotBlank() }
}

/**
 * Slim name bar above/below the board for one colour, as in Chess.com's
 * POV layout. The name/rating come from the game's White/Black headers
 * (Chess.com summary usernames fill any gaps at import). Display only —
 * flipping POV never touches the position or PGN behind the board.
 */
@Composable
private fun PlayerStrip(
    game: LoadedGame,
    isWhite: Boolean,
    modifier: Modifier = Modifier,
    avatarUrl: String = "",
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier.height(22.dp).padding(horizontal = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Colour disc, replaced by the Chess.com profile photo (20dp)
        // once the avatar for this side has loaded.
        Box(
            Modifier
                .size(if (avatarUrl.isNotBlank()) 20.dp else 12.dp)
                .clip(CircleShape)
                .background(if (isWhite) Color(0xFFF1F1F1) else Color(0xFF161513))
                .border(1.dp, CmBorder, CircleShape)
        ) {
            if (avatarUrl.isNotBlank()) {
                RemoteAvatarImage(url = avatarUrl, modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = playerName(game, isWhite),
            color = CmText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        playerRating(game, isWhite)?.let { rating ->
            Text(
                text = rating,
                color = CmMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(Modifier.width(4.dp))
        }
        trailing()
    }
}

@Composable
private fun ClockPill(text: String, active: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(33.dp)
            .width(82.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) Color.White else Color(0xFF161513)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (active) {
            MinusCircleGlyph(
                color = Color(0xFF191919),
                modifier = Modifier.padding(start = 10.dp).size(18.dp)
            )
        }
        Text(
            text = text,
            color = if (active) Color(0xFF191919) else CmMuted,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(11.dp))
    }
}

@Composable
private fun ClocksRow(game: LoadedGame, state: ChessUiState, displayIndex: Int) {
    val whiteSecs = clockRemainingAt(game, displayIndex, isWhite = true)
    val blackSecs = clockRemainingAt(game, displayIndex, isWhite = false)
    val whiteToMove = game.positions[displayIndex].turn == ChessColor.WHITE
    // Left pill belongs to the player at the bottom (the POV side), right
    // pill to the player on top — so the clocks rotate with the board.
    val leftIsWhite = !state.flipped
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClockPill(
            text = (if (leftIsWhite) whiteSecs else blackSecs)?.let { formatClock(it) } ?: "—",
            active = if (leftIsWhite) whiteToMove else !whiteToMove
        )
        ClockPill(
            text = (if (leftIsWhite) blackSecs else whiteSecs)?.let { formatClock(it) } ?: "—",
            active = if (leftIsWhite) !whiteToMove else whiteToMove
        )
    }
}

@Composable
private fun ReviewTabBar(
    tab: ReviewTab,
    isBadMove: Boolean,
    retryEnabled: Boolean = true,
    skillsEnabled: Boolean = true,
    onOptions: () -> Unit,
    onMoves: () -> Unit,
    onExplain: () -> Unit,
    onBest: () -> Unit,
    onShow: () -> Unit,
    onRetry: () -> Unit,
    onSkills: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Contextual tabs like the reference review: good moves offer
    // Explain/Best/Skills; suboptimal moves swap in Show/Retry training.
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (isBadMove) {
            ReviewActionTab(label = "Show", selected = tab == ReviewTab.SHOW, onClick = onShow, modifier = Modifier.weight(1f)) { color ->
                Icon(Icons.Filled.PlayArrow, contentDescription = "Show best move", tint = color, modifier = Modifier.size(24.dp))
            }
        } else {
            ReviewActionTab(label = "Options", selected = false, onClick = onOptions, modifier = Modifier.weight(1f)) { color ->
                OptionsGlyph(color = color, modifier = Modifier.size(24.dp))
            }
        }
        ReviewActionTab(label = "Moves", selected = false, onClick = onMoves, modifier = Modifier.weight(1f)) { color ->
            Icon(Icons.Filled.List, contentDescription = "Moves", tint = color, modifier = Modifier.size(24.dp))
        }
        if (isBadMove) {
            ReviewActionTab(label = "Best", selected = tab == ReviewTab.BEST, onClick = onBest, modifier = Modifier.weight(1f)) { color ->
                SearchStarGlyph(color = color, modifier = Modifier.size(24.dp))
            }
            ReviewActionTab(label = "Retry", selected = tab == ReviewTab.RETRY, onClick = onRetry, enabled = retryEnabled, modifier = Modifier.weight(1f)) { color ->
                Icon(Icons.Filled.Refresh, contentDescription = "Retry the move", tint = color, modifier = Modifier.size(24.dp))
            }
        } else {
            ReviewActionTab(label = "Explain", selected = tab == ReviewTab.EXPLAIN, onClick = onExplain, modifier = Modifier.weight(1f)) { color ->
                BulbGlyph(color = color, modifier = Modifier.size(24.dp))
            }
            ReviewActionTab(label = "Best", selected = tab == ReviewTab.BEST, onClick = onBest, modifier = Modifier.weight(1f)) { color ->
                SearchStarGlyph(color = color, modifier = Modifier.size(24.dp))
            }
            ReviewActionTab(label = "Skills", selected = tab == ReviewTab.SKILLS, onClick = onSkills, enabled = skillsEnabled, modifier = Modifier.weight(1f)) { color ->
                Icon(Icons.Filled.Star, contentDescription = "Skills drills", tint = color, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/** Prompt/feedback copy for the active skills drill. */
private fun skillPromptText(category: String, feedback: String?, bestSan: String): String = when {
    feedback == "correct" -> "That's right — $bestSan is the move."
    feedback == "wrong" -> when (category) {
        "Equal Trades" -> "Not quite — look for a capture that swaps pieces of equal value."
        "Find the Best Move" -> "Not quite — look for the move Stockfish ranked first."
        else -> "Not quite — play the main-line book move."
    }
    else -> when (category) {
        "Equal Trades" -> "Find a capture that trades pieces of equal value."
        "Find the Best Move" -> "Find the best move in this position."
        else -> "Play the book move for this opening."
    }
}

/** Skills progress card (the "Equal Trades 5/10" panel in the reference). */
@Composable
private fun SkillCard(
    category: String,
    solved: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val fraction = if (total > 0) solved.toFloat() / total.toFloat() else 0f
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CmSurface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CmAccent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.piece_wn),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(2.dp))
                Image(
                    painter = painterResource(R.drawable.piece_bn),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category,
                color = CmText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(CmTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(CmAccent)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "$solved/$total",
            color = CmText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ReviewActionTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val contentColor by animateColorAsState(
        if (selected) CmText else if (enabled) Color(0xFF8F8C88) else Color(0xFF5A564F),
        tween(180),
        label = "reviewActionTab"
    )
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(contentColor)
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun EngineTabContent(
    state: ChessUiState,
    onPreset: (AnalysisPreset) -> Unit,
    onAutoAnalyze: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onArrowsChange: (Boolean) -> Unit,
    onAnimateChange: (Boolean) -> Unit,
    onAnalyzeGame: () -> Unit,
    onAnalyzeCurrent: () -> Unit,
    onStop: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatusCard(
            engineStatus = state.engineStatus,
            message = state.message,
            scanProgress = state.scanProgressText
        )
        Text("Scan preset", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisPreset.entries.forEach { preset ->
                val selected = preset == state.preset
                ChessPresetChip(preset.label, selected, { onPreset(preset) }, Modifier.weight(1f))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto-analyze position", fontSize = 15.sp, color = CmText)
            Switch(
                checked = state.autoAnalyze,
                onCheckedChange = onAutoAnalyze,
                colors = SwitchDefaults.colors(
                checkedTrackColor = CmAccent,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF45413B),
                uncheckedThumbColor = Color(0xFFB8B2A7),
                uncheckedBorderColor = Color.Transparent,
                checkedBorderColor = Color.Transparent
            )
            )
        }
        Text("Board", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        BoardOptionRow("Move sounds", state.soundEnabled, onSoundChange)
        BoardOptionRow("Best-move arrow", state.showArrows, onArrowsChange)
        BoardOptionRow("Piece animation", state.animateMoves, onAnimateChange)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GreenCtaButton(text = if (state.isScanning) "Scanning…" else "Analyze game", onClick = onAnalyzeGame, enabled = !state.isScanning, modifier = Modifier.weight(1.25f).height(48.dp))
            OutlinedButton(
                onClick = onAnalyzeCurrent,
                enabled = !state.isScanning,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CmButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CmButtonBg,
                    contentColor = CmText,
                    disabledContainerColor = CmButtonBg,
                    disabledContentColor = CmMuted
                ),
            ) { Text("This position") }
            OutlinedButton(
                onClick = onStop,
                enabled = state.isScanning || state.isSearching,
                modifier = Modifier.weight(0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CmButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CmButtonBg,
                    contentColor = CmText,
                    disabledContainerColor = CmButtonBg,
                    disabledContentColor = CmMuted
                ),
            ) { Text("Stop") }
        }
        AnalysisPanel(state = state)
        Text(
            text = "Tip: while a scan runs, the board, evaluation, best move, move counter, navigation and Stop stay pinned above. The Moves tab follows the scan automatically.",
            fontSize = 13.sp, lineHeight = 17.sp,
            color = CmMuted
        )
    }
}

@Composable
private fun GameTabContent(
    state: ChessUiState,
    onShowSummary: () -> Unit,
    onPaste: () -> Unit,
    onOpenFile: () -> Unit,
    onSample: () -> Unit,
    onChessCom: () -> Unit,
    onCopyPgn: () -> Unit
) {
    val game = state.game ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            GreenCtaButton(
                text = "Review summary",
                onClick = onShowSummary,
                enabled = state.summaryText.isNotBlank(),
                modifier = Modifier.weight(1f).height(48.dp)
            )
            ImportMenu(onPaste = onPaste, onOpenFile = onOpenFile, onSample = onSample, onChessCom = onChessCom)
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CmSurface,
            contentColor = CmText,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Review summary", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
                if (state.summaryText.isNotBlank()) {
                    Text(state.summaryText, fontSize = 15.sp, lineHeight = 21.sp)
                } else {
                    Text(
                        text = "No scan summary yet. Open Explain and tap \u201cAnalyze game\u201d to classify every move with native Stockfish.",
                        fontSize = 15.sp, lineHeight = 21.sp,
                        color = CmMuted
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CmSurface,
            contentColor = CmText,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Game", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
                Text(game.title, fontSize = 15.sp, lineHeight = 21.sp)
                Text("Result ${game.result} • ${game.moves.size} moves", fontSize = 15.sp, lineHeight = 21.sp)
                Text("Move ${state.displayIndex}/${game.moves.size}", fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
        OutlinedButton(onClick = onCopyPgn, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, CmButtonBorder), colors = ButtonDefaults.outlinedButtonColors(containerColor = CmButtonBg, contentColor = CmText)) {
            Text("Copy PGN")
        }
        Text(
            text = "Native Kotlin app · Stockfish sf_18 runs on-device. Move labels appear in the Moves tab after a scan.",
            fontSize = 13.sp, lineHeight = 17.sp,
            color = CmMuted
        )
    }
}

private fun evalChipText(analysis: PositionAnalysis?): String = when {
    analysis == null -> ""
    analysis.mateWhite != null && analysis.mateWhite != 0 ->
        if (analysis.mateWhite > 0) "M${analysis.mateWhite}" else "-M${-analysis.mateWhite}"
    analysis.evalWhiteCp != null -> String.format(Locale.US, "%+.2f", analysis.evalWhiteCp / 100.0)
    else -> ""
}

/**
 * Sign of the coach-bubble eval pill, matching the reference screens:
 * White-favourable evaluations (positive cp, or a mate for White) sit on
 * a light pill with dark text; Black-favourable ones on a dark pill with
 * white text. Null when there is no evaluation to show.
 */
internal fun evalPillWhiteFavourable(analysis: PositionAnalysis?): Boolean? = when {
    analysis == null -> null
    analysis.mateWhite != null && analysis.mateWhite != 0 -> analysis.mateWhite > 0
    analysis.evalWhiteCp != null -> analysis.evalWhiteCp >= 0
    else -> null
}

/**
 * Human-readable cp loss for coach/summary text. Mate swings encode as
 * ~100000 cp internally (see mateToCp), which reads absurdly as a literal
 * number, so those collapse to "mate swing"; ordinary losses cap at 1000.
 */
private fun cpLossText(cpLoss: Int): String =
    if (cpLoss >= 10_000) "mate swing" else "${cpLoss.coerceAtMost(1000)} cp lost"

private fun bestHeadline(state: ChessUiState, ply: Int): String {
    val analysis = state.analyses[ply] ?: return "Best move"
    val san = analysis.bestSan?.takeIf { it.isNotBlank() } ?: return "Best move"
    return "Best move is $san"
}

private fun bestBody(state: ChessUiState, ply: Int): String {
    val analysis = state.analyses[ply]
        ?: return "Analysing this position with Stockfish\u2026"
    val continuation = analysis.pvSan.drop(1).take(4).joinToString(" ")
    val san = analysis.bestSan?.takeIf { it.isNotBlank() }
    val line = analysis.pvSan.take(5).joinToString(" ")
    return when {
        san != null && continuation.isNotBlank() ->
            "After $san, the engine continues $continuation."
        line.isNotBlank() ->
            "A main line is $line."
        else ->
            "Evaluation ${evalChipText(analysis)}."
    }
}

private fun coachHeadline(game: LoadedGame, state: ChessUiState, ply: Int): String =
    CoachText.headline(game, state.analyses, state.moveLabels, ply)
private fun coachBody(game: LoadedGame, state: ChessUiState, ply: Int, userColor: ChessColor?): String =
    CoachText.body(game, state.analyses, state.moveLabels, ply, userColor)

@Composable
private fun CoachAvatar(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.coach),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun CoachBubble(
    headline: String,
    body: String,
    headlineLabel: String? = null,
    evalText: String = "",
    evalWhiteFavourable: Boolean? = null
) {
    // Single bubble flowing at its natural height in the scrolling
    // section above the board: no negative offsets, so it can never drift
    // over the caption or spill onto the board, and it never resizes the
    // board (which is width-sized, per the public chessboard pattern).
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(modifier = Modifier.width(76.dp).height(104.dp)) {
            CoachAvatar(
                modifier = Modifier
                    .width(54.dp)
                    .height(79.dp)
                    .align(Alignment.TopStart)
                    .offset(x = 21.dp, y = 20.dp)
            )
        }
        // One surface for headline + body, like the reference bubble:
        // headline row (icon/eval pill) over the body text, one tail.
        Box(modifier = Modifier.weight(1f)) {
            CoachBubbleSurface(
                text = headline,
                bodyText = body,
                badgeLabel = headlineLabel,
                evalText = evalText,
                evalWhiteFavourable = evalWhiteFavourable
            )
            CoachBubbleTailBox(true)
        }
    }
}

@Composable
private fun CoachBubbleSurface(
    text: String,
    bodyText: String = "",
    badgeLabel: String? = null,
    evalText: String = "",
    evalWhiteFavourable: Boolean? = null
) {
    val showChrome = badgeLabel != null || evalText.isNotBlank()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFFFFFF),
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
    ) {
        Box(
            // fillMaxWidth (NOT fillMaxSize): in the bounded-height review
            // column a fillMaxSize box stretches the bubble over the whole
            // remaining screen height, hiding the board. The surface wraps
            // its content height instead (min 54dp above).
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.CenterStart
        ) {
          Column {
            AnimatedContent(
                targetState = text,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "coachText"
            ) { coachText ->
                if (showChrome) {
                    // Reference headline row: classification icon, headline,
                    // then the sign-coloured eval pill on the right.
                    val lightPill = evalWhiteFavourable == true
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (badgeLabel != null) {
                            ClassificationIcon(label = badgeLabel, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = coachText,
                            color = Color(0xFF191919),
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (evalText.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (lightPill) Color(0xFFF1F1F1) else Color(0xFF37332F))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = evalText,
                                    color = if (lightPill) Color(0xFF191919) else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = coachText,
                        color = Color(0xFF191919),
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (bodyText.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                AnimatedContent(
                    targetState = bodyText,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "coachBody"
                ) { coachBody ->
                    Text(
                        text = coachBody,
                        color = Color(0xFF191919),
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
          }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.CoachBubbleTailBox(tailAtTop: Boolean) {
    Box(
        modifier = if (tailAtTop) {
            Modifier
                .align(Alignment.TopStart)
                .offset(x = (-15).dp, y = 11.dp)
        } else {
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-15).dp, y = (-11).dp)
        }
    ) { CoachBubbleTail() }
}

@Composable
private fun CoachBubbleTail() {
    Canvas(modifier = Modifier.size(26.dp)) {
        val s = size.width / 24f
        val tail = Path().apply {
            moveTo(24f * s, 0f)
            cubicTo(16f * s, 1f * s, 8f * s, 7f * s, 0f, 14.5f * s)
            cubicTo(0.5f * s, 16.5f * s, 4f * s, 20f * s, 24f * s, 24f * s)
            close()
        }
        drawPath(tail, Color(0xFFFFFFFF))
    }
}

@Composable
private fun MoveStrip(game: LoadedGame, state: ChessUiState, onSelect: (Int) -> Unit) {
    val listState = rememberLazyListState()
    val centreShiftPx = with(LocalDensity.current) { 5.dp.toPx() }
    val currentItem = (state.displayIndex - 1).coerceIn(0, maxOf(0, game.moves.size - 1))

    var stripPrimed by remember { mutableStateOf(false) }
    LaunchedEffect(state.displayIndex, game.moves.size) {
        if (game.moves.isNotEmpty()) {
            val animate = !state.isScanning && stripPrimed
            if (animate) listState.animateScrollToItem(currentItem) else listState.scrollToItem(currentItem)
            stripPrimed = true
            // Centre the selected item exactly. scrollToItem's scrollOffset
            // counts pixels past the item start (positive scrolls the item
            // offscreen), so centreing = size/2 + shift - viewportCentre.
            // The offset clamps at the list ends, as in the reference.
            val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == currentItem }
            if (info != null) {
                val offset = (info.size / 2) + centreShiftPx.toInt() - (listState.layoutInfo.viewportSize.width / 2)
                if (offset != 0) {
                    if (animate) listState.animateScrollToItem(currentItem, offset)
                    else listState.scrollToItem(currentItem, offset)
                }
            }
        }
    }

    // Reference strip: opponent book moves carry a small tan book badge,
    // the current move sits in a dark chip, distant moves fade out.
    val userIsBlack = state.flipped
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StripChevron(left = true, double = true, widthDp = 34, enabled = state.displayIndex > 0, description = "First move") { onSelect(0) }
        StripChevron(left = true, enabled = state.displayIndex > 0, description = "Previous move") { onSelect(state.displayIndex - 1) }
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(27.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                itemsIndexed(game.moves, key = { index, _ -> index }) { index, _ ->
                    val ply = index + 1
                    val selected = state.displayIndex == ply
                    val label = state.moveLabels[index]?.label
                    val isWhiteMove = game.positions[index].turn == ChessColor.WHITE
                    val number = game.startPosition.fullmoveNumber +
                        (index + if (game.startPosition.turn == ChessColor.WHITE) 0 else 1) / 2
                    val prefix = when {
                        isWhiteMove -> "$number. "
                        index == 0 -> "$number… "
                        else -> ""
                    }
                    val opponentMove = isWhiteMove != userIsBlack
                    val showBook = label == "Book" && opponentMove && !selected
                    val distance = kotlin.math.abs(ply - state.displayIndex)
                    val sanAlpha = if (selected || distance <= 1) 1f else 0.2f
                        var chipWidthPx by remember { mutableIntStateOf(0) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (prefix.isNotBlank()) {
                            Text(
                                text = prefix.trim(),
                                color = CmMuted,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(3.dp))
                        }
                        if (showBook) {
                            ClassificationIcon(
                                label = "Book",
                                modifier = Modifier.offset(x = 1.5.dp).size(14.dp)
                            )
                        }
                        val chipColor by animateColorAsState(
                            if (selected) Color(0xFF3A3633) else Color.Transparent,
                            label = "moveStripChip"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.offset(x = if (showBook) 1.dp else 0.dp)
                        ) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = chipColor,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSelect(ply) }
                                        .onSizeChanged { chipWidthPx = it.width }
                                ) {
                                    Text(
                                        text = game.sans[index],
                                        color = Color.White.copy(alpha = sanAlpha),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(start = 2.dp, end = 4.5.dp, top = 3.dp, bottom = 3.dp)
                                    )
                                }
                                if (selected) {
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 1.dp)
                                            .width(with(LocalDensity.current) { (chipWidthPx * 0.84f).toDp() })
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFFC9C4BC))
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(26.dp)
                    .background(Brush.horizontalGradient(listOf(CmBackground, Color.Transparent)))
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(56.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CmBackground.copy(alpha = 0.45f), CmBackground)))
            )
        }
        StripChevron(left = false, enabled = state.displayIndex < game.moves.size, description = "Next move") { onSelect(state.displayIndex + 1) }
        StripChevron(left = false, double = true, widthDp = 34, enabled = state.displayIndex < game.moves.size, description = "Last move") { onSelect(game.moves.size) }
    }
}

@Composable
private fun ChevronGlyph(left: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            if (left) {
                moveTo(w * 0.63f, h * 0.13f)
                lineTo(w * 0.25f, h * 0.5f)
                lineTo(w * 0.63f, h * 0.87f)
            } else {
                moveTo(w * 0.37f, h * 0.13f)
                lineTo(w * 0.75f, h * 0.5f)
                lineTo(w * 0.37f, h * 0.87f)
            }
        }
        drawPath(p, color, style = Stroke(width = w * 0.133f, cap = StrokeCap.Round))
    }
}

@Composable
private fun StripChevron(
    left: Boolean,
    enabled: Boolean,
    description: String,
    double: Boolean = false,
    widthDp: Int = 44,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = widthDp.dp, height = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { contentDescription = description }
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        val glyphColor = CmMuted.copy(alpha = if (enabled) 1f else 0.35f)
        if (double) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChevronGlyph(left = left, color = glyphColor, modifier = Modifier.size(17.dp))
                ChevronGlyph(
                    left = left,
                    color = glyphColor,
                    modifier = Modifier.size(17.dp).offset(x = (-6).dp)
                )
            }
        } else {
            ChevronGlyph(
                left = left,
                color = glyphColor,
                modifier = Modifier.size(25.dp).offset(x = if (left) (-8).dp else 8.dp)
            )
        }
    }
}

private fun classificationCounts(game: LoadedGame, state: ChessUiState): Map<String, Pair<Int, Int>> {
    val counts = mutableMapOf<String, Pair<Int, Int>>()
    state.moveLabels.forEach { (index, label) ->
        val isWhite = game.positions[index].turn == ChessColor.WHITE
        val (white, black) = counts[label.label] ?: (0 to 0)
        counts[label.label] = if (isWhite) (white + 1) to black else white to (black + 1)
    }
    return counts
}

private fun averageCpLoss(game: LoadedGame, state: ChessUiState, isWhite: Boolean): Int? {
    // Mate swings convert to ~100000cp; cap each move at 1000cp so one
    // mate distance does not poison the average.
    val losses = state.moveLabels.entries
        .filter { (game.positions[it.key].turn == ChessColor.WHITE) == isWhite }
        .map { minOf(it.value.cpLoss, 1000) }
    return losses.takeIf { it.isNotEmpty() }?.average()?.toInt()
}

private fun accuracyValueForColor(game: LoadedGame, state: ChessUiState, isWhite: Boolean): Double? {
    // Win%-based accuracy (parity with web report.ts): mean of per-move
    // scores 100 * exp(-8.5 * expectedLoss); book moves score 100.
    val scores = state.moveLabels.entries
        .filter { (game.positions[it.key].turn == ChessColor.WHITE) == isWhite }
        .map { (_, label) ->
            if (label.label == "Book") 100.0 else 100.0 * exp(-8.5 * label.expectedLoss)
        }
    return scores.takeIf { it.isNotEmpty() }?.average()
}

private fun accuracyForColor(game: LoadedGame, state: ChessUiState, isWhite: Boolean): String {
    val accuracy = accuracyValueForColor(game, state, isWhite) ?: return "\u2014"
    return String.format(Locale.US, "%.1f", accuracy)
}

private fun gameRatingForColor(game: LoadedGame, state: ChessUiState, isWhite: Boolean): String {
    val accuracy = accuracyValueForColor(game, state, isWhite) ?: return "\u2014"
    // Studio estimate (parity with web report.ts): anchored to the
    // player's PGN rating (opponent's rating, else 1200), adjusted for
    // accuracy and the game result, clamped to 400..3000.
    val ownRating = (if (isWhite) game.headers["WhiteElo"] else game.headers["BlackElo"])?.toIntOrNull()
    val opponentRating = (if (isWhite) game.headers["BlackElo"] else game.headers["WhiteElo"])?.toIntOrNull()
    val anchor = (ownRating ?: opponentRating ?: 1200).toDouble()
    val whiteScore = when (game.result) {
        "1-0" -> 1.0
        "0-1" -> 0.0
        else -> 0.5
    }
    val scoreAdjustment = (((if (isWhite) whiteScore else 1.0 - whiteScore)) - 0.5) * 100.0
    val estimate = (anchor + (accuracy - 75.0) * 10.0 + scoreAdjustment).coerceIn(400.0, 3000.0)
    return estimate.roundToInt().toString()
}

private fun coachSummarySentence(state: ChessUiState): String {
    val labels = state.moveLabels.values
    val good = labels.count { it.label == "Brilliant" || it.label == "Great" || it.label == "Best" || it.label == "Excellent" || it.label == "Good" || it.label == "Book" }
    val bad = labels.count { it.label == "Mistake" || it.label == "Miss" || it.label == "Blunder" }
    return when {
        labels.isEmpty() -> "Press Start Review, or run Analyze game in Explain to see your results."
        bad >= 2 -> "There are a few tough moments to review in this game. Let's take a look!"
        good > 0 && bad == 0 -> "Plenty of great moves to review in a clean game. Let's take a look!"
        good > 0 -> "There are some great moves to review in this game. Let's take a look!"
        else -> "Here's your full game review. Let's take a look!"
    }
}

private fun moveNumberLabel(game: LoadedGame, moveIndex: Int): String {
    val isWhite = game.positions[moveIndex].turn == ChessColor.WHITE
    val number = game.startPosition.fullmoveNumber +
        (moveIndex + if (game.startPosition.turn == ChessColor.WHITE) 0 else 1) / 2
    return if (isWhite) "$number." else "$number…"
}

private val avatarBitmapCache = mutableMapOf<String, ImageBitmap?>()

/**
 * Chess.com profile photo by URL, decoded once and cached for the
 * session. Renders nothing until the bitmap arrives (callers draw their
 * placeholder underneath), and nothing at all for blank URLs.
 */
@Composable
private fun RemoteAvatarImage(url: String, modifier: Modifier = Modifier) {
    if (url.isBlank()) return
    var bitmap by remember(url) { mutableStateOf(avatarBitmapCache[url]) }
    LaunchedEffect(url) {
        if (bitmap == null && !avatarBitmapCache.containsKey(url)) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 15_000
                        setRequestProperty("User-Agent", "ChessReviewStudio/1.0 (Android)")
                    }
                    try {
                        conn.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
            avatarBitmapCache[url] = loaded
            bitmap = loaded
        }
    }
    bitmap?.let { loaded ->
        Image(
            bitmap = loaded,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun PlayerColumn(
    name: String,
    isWhite: Boolean,
    modifier: Modifier = Modifier,
    rating: String? = null,
    avatarUrl: String = ""
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = name,
            color = CmText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (!rating.isNullOrBlank()) {
            Text(
                text = rating,
                color = CmMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isWhite) Color(0xFFF1F1F1) else CmButtonBg)
                .border(1.dp, CmBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(1).uppercase(),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isWhite) Color(0xFF191919) else Color.White
            )
            if (avatarUrl.isNotBlank()) {
                RemoteAvatarImage(url = avatarUrl, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun AccuracyBox(text: String, isWhite: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isWhite) Color(0xFFF1F1F1) else Color(0xFF4C4847))
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isWhite) Color(0xFF191919) else Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun SummaryClassRow(
    displayName: String,
    internalLabel: String,
    whiteCount: Int,
    blackCount: Int,
    onClick: (() -> Unit)? = null
) {
    val color = labelColor(internalLabel, false)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayName,
            color = CmText,
            modifier = Modifier.width(148.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = "$whiteCount",
            modifier = Modifier.width(92.dp),
            textAlign = TextAlign.Center,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            maxLines = 1
        )
        Box(modifier = Modifier.width(46.dp), contentAlignment = Alignment.Center) {
            ClassificationIcon(label = internalLabel, modifier = Modifier.size(27.dp))
        }
        Text(
            text = "$blackCount",
            modifier = Modifier.width(92.dp),
            textAlign = TextAlign.Center,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun EvalGraph(
    game: LoadedGame,
    analyses: Map<Int, PositionAnalysis>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    moveLabels: Map<Int, MoveLabel> = emptyMap()
) {
    val points = remember(analyses, game.moves.size) {
        (0..game.moves.size).mapNotNull { i ->
            val analysis = analyses[i] ?: return@mapNotNull null
            val cp = when {
                analysis.mateWhite != null && analysis.mateWhite != 0 ->
                    if (analysis.mateWhite > 0) 1000 else -1000
                analysis.evalWhiteCp != null -> analysis.evalWhiteCp
                else -> return@mapNotNull null
            }
            i to cp.coerceIn(-1000, 1000)
        }
    }
    val lineColor = Color(0xFF312E2B)
    Canvas(
        modifier = modifier.pointerInput(game.moves.size) {
            detectTapGestures { offset ->
                val ply = (offset.x / size.width * game.moves.size).roundToInt()
                    .coerceIn(0, game.moves.size)
                onSelect(ply)
            }
        }
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        drawLine(Color(0xFFD8D3C8), Offset(0f, midY), Offset(w, midY), strokeWidth = 1.5f)
        if (points.size < 2) {
            drawCircle(Color(0xFF312E2B), radius = 4f, center = Offset(w / 2f, midY))
            return@Canvas
        }
        fun xFor(index: Int): Float = if (game.moves.size == 0) w / 2f else index.toFloat() / game.moves.size * w
        fun yFor(cp: Int): Float = midY - kotlin.math.tanh(cp / 500f) * (h / 2f * 0.9f)
        for (k in 0 until points.size - 1) {
            val (i1, c1) = points[k]
            val (i2, c2) = points[k + 1]
            drawLine(lineColor, Offset(xFor(i1), yFor(c1)), Offset(xFor(i2), yFor(c2)), strokeWidth = 3f)
        }
        points.forEach { (i, cp) ->
            // Dots are coloured by the classification of the move that
            // produced this position, as on the reference summary chart.
            val dotColor = if (i >= 1) {
                moveLabels[i - 1]?.label?.let { labelColor(it, false) } ?: lineColor
            } else {
                lineColor
            }
            drawCircle(dotColor, radius = 4f, center = Offset(xFor(i), yFor(cp)))
        }
        val current = points.firstOrNull { it.first == currentIndex }
            ?: points.minByOrNull { kotlin.math.abs(it.first - currentIndex) }
        current?.let { (i, cp) ->
            val center = Offset(xFor(i), yFor(cp))
            drawCircle(Color.White, radius = 8f, center = center)
            drawCircle(lineColor, radius = 5f, center = center)
        }
    }
}

@Composable
private fun SummaryScreen(
    state: ChessUiState,
    onHome: () -> Unit,
    onStartReview: () -> Unit,
    onSelectPly: (Int) -> Unit,
    onSharePgn: () -> Unit,
    onPaste: () -> Unit,
    onOpenFile: () -> Unit,
    onSample: () -> Unit,
    onChessCom: () -> Unit,
    onFlip: () -> Unit,
    onEngine: () -> Unit
) {
    val game = state.game ?: return
    var expanded by remember { mutableStateOf(false) }
    val avgCpChevronRot by animateFloatAsState(if (expanded) 180f else 0f, tween(220), label = "avgCpChevron")
    val whiteName = game.headers["White"]?.takeIf { it.isNotBlank() } ?: "White"
    val blackName = game.headers["Black"]?.takeIf { it.isNotBlank() } ?: "Black"
    val counts = classificationCounts(game, state)
    val classRows = listOf(
        "Brilliant", "Great", "Tricky", "Best", "Excellent", "Good", "Book",
        "Inaccuracy", "Mistake", "Miss", "Blunder"
    )
    val worstMoves = state.moveLabels.entries.sortedByDescending { it.value.expectedLoss }.take(3)
    var openStat by remember { mutableStateOf<String?>(null) }
    var showAllStats by remember { mutableStateOf(false) }
    val statsChevronRot by animateFloatAsState(if (showAllStats) 180f else 0f, tween(220), label = "statsChevron")
    val bookMoves = counts["Book"] ?: (0 to 0)
    val lastBookText = state.moveLabels.entries
        .filter { it.value.label == "Book" }
        .maxByOrNull { it.key }
        ?.let { "${moveNumberLabel(game, it.key)} ${game.sans[it.key]}" }
    val tacticMoment = worstMoves.firstOrNull {
        it.value.label == "Blunder" || it.value.label == "Mistake"
    }?.let { (index, label) ->
        "${moveNumberLabel(game, index)} ${game.sans[index]} \u2022 ${label.label} (${cpLossText(label.cpLoss)})"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onHome,
                
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Home", tint = HeaderIconTint, modifier = Modifier.size(32.dp))
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Wordmark()
            }
            IconButton(
                onClick = onFlip,
                
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Flip board", tint = HeaderIconTint, modifier = Modifier.size(26.dp))
            }
            IconButton(
                onClick = onEngine,
                
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "Engine settings", tint = HeaderIconTint, modifier = Modifier.size(26.dp))
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(top = 29.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.width(76.dp).height(74.dp)) {
                    CoachAvatar(
                        modifier = Modifier
                            .width(84.dp)
                            .height(92.dp)
                            .offset(x = 2.dp, y = (-8).dp)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFFFFF))
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        Text(
                            text = coachSummarySentence(state),
                            color = Color(0xFF191919),
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = (-8).dp)
                            .size(17.dp)
                            .rotate(25f)
                            .clip(RoundedCornerShape(bottomStart = 6.dp))
                            .background(Color(0xFFFFFFFF))
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF1F1F1))
            ) {
                EvalGraph(
                    game = game,
                    analyses = state.analyses,
                    currentIndex = state.displayIndex,
                    onSelect = onSelectPly,
                    modifier = Modifier.fillMaxWidth().height(73.dp),
                    moveLabels = state.moveLabels
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Players",
                    modifier = Modifier.width(148.dp),
                    color = CmText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                PlayerColumn(
                    name = whiteName,
                    isWhite = true,
                    modifier = Modifier.width(92.dp),
                    rating = playerRating(game, isWhite = true),
                    avatarUrl = state.whiteAvatarUrl
                )
                PlayerColumn(
                    name = blackName,
                    isWhite = false,
                    modifier = Modifier.padding(start = 46.dp).width(92.dp),
                    rating = playerRating(game, isWhite = false),
                    avatarUrl = state.blackAvatarUrl
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = "Accuracy",
                    modifier = Modifier.width(148.dp),
                    color = CmText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                AccuracyBox(
                    text = accuracyForColor(game, state, isWhite = true),
                    isWhite = true,
                    modifier = Modifier.padding(start = 46.dp).width(92.dp)
                )
                AccuracyBox(
                    text = accuracyForColor(game, state, isWhite = false),
                    isWhite = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(CmBorder))

            // Skills row, as in the reference summary: blue star badge in
            // the centre column, each player's skill-move count (Brilliant
            // + Great) as "+N" in their column.
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = "Skills",
                    modifier = Modifier.width(148.dp),
                    color = CmText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                val whiteSkills = skillMoveCount(game, state.moveLabels, isWhite = true)
                val blackSkills = skillMoveCount(game, state.moveLabels, isWhite = false)
                Text(
                    text = if (whiteSkills > 0) "+$whiteSkills" else "",
                    modifier = Modifier.width(92.dp),
                    textAlign = TextAlign.Center,
                    color = Color(0xFF2D9CDB),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    maxLines = 1
                )
                Box(modifier = Modifier.width(46.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(27.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2D9CDB)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = if (blackSkills > 0) "+$blackSkills" else "",
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF2D9CDB),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Collapsed rows match the reference summary (Great / Best /
                // Excellent / Mistake / Miss / Blunder); expanding the
                // chevron reveals every classification.
                val visibleClassRows = if (expanded) classRows else classRows.filter {
                    it in setOf("Great", "Best", "Excellent", "Mistake", "Miss", "Blunder")
                }
                visibleClassRows.forEach { internalLabel ->
                    val (whiteCount, blackCount) = counts[internalLabel] ?: (0 to 0)
                    val firstPly = state.moveLabels.entries
                        .filter { it.value.label == internalLabel }
                        .minByOrNull { it.key }
                        ?.let { it.key + 1 }
                    SummaryClassRow(
                        displayName = internalLabel,
                        internalLabel = internalLabel,
                        whiteCount = whiteCount,
                        blackCount = blackCount,
                        onClick = firstPly?.let { { onSelectPly(it) } }
                    )
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    ChevronGlyph(
                        left = false,
                        color = CmMuted,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = 90f + avgCpChevronRot }
                    )
                }
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Avg cp loss",
                            modifier = Modifier.width(148.dp),
                            color = CmText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = averageCpLoss(game, state, isWhite = true)?.toString() ?: "—",
                            modifier = Modifier.width(92.dp),
                            textAlign = TextAlign.Center,
                            color = CmText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(46.dp))
                        Text(
                            text = averageCpLoss(game, state, isWhite = false)?.toString() ?: "—",
                            modifier = Modifier.width(92.dp),
                            textAlign = TextAlign.Center,
                            color = CmText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = "Game Rating",
                    modifier = Modifier.width(148.dp),
                    color = CmText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                AccuracyBox(
                    text = gameRatingForColor(game, state, isWhite = true),
                    isWhite = true,
                    modifier = Modifier.width(92.dp)
                )
                AccuracyBox(
                    text = gameRatingForColor(game, state, isWhite = false),
                    isWhite = false,
                    modifier = Modifier.padding(start = 46.dp).width(92.dp)
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Advanced Stats",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 8.dp),
                    color = CmText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                listOf(
                    "Opening" to Icons.Filled.ThumbUp,
                    "Tactics" to Icons.Filled.Check,
                    "Strategy" to Icons.Filled.Check
                ).forEach { (label, icon) ->
                    val detail = when (label) {
                        "Opening" -> "Book moves \u2014 White ${bookMoves.first} \u2022 Black ${bookMoves.second}" +
                            (lastBookText?.let { " \u2022 Book until $it" } ?: "")
                        "Tactics" -> tacticMoment ?: "No mistakes or blunders found"
                        else -> "Avg cp loss \u2014 White ${averageCpLoss(game, state, isWhite = true)?.toString() ?: "\u2014"} \u2022 Black ${averageCpLoss(game, state, isWhite = false)?.toString() ?: "\u2014"}"
                    }
                    val detailOpen = showAllStats || openStat == label
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clickable { openStat = if (openStat == label) null else label },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.width(148.dp),
                                color = CmText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(23.dp))
                            Box(
                                modifier = Modifier
                                    .width(46.dp).height(25.dp)
                                    .clip(CircleShape)
                                    .background(CmAccent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Box(
                                modifier = Modifier.width(92.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = CmMuted,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = detailOpen,
                            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                        ) {
                            Text(
                                text = detail,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 80.dp, end = 8.dp, bottom = 6.dp),
                                color = CmMuted,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clickable { showAllStats = !showAllStats },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(Modifier.width(3.dp).height(6.dp).clip(RoundedCornerShape(1.dp)).background(CmMuted))
                        Box(Modifier.width(3.dp).height(10.dp).clip(RoundedCornerShape(1.dp)).background(CmMuted))
                        Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(1.dp)).background(CmMuted))
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "View All Stats",
                        color = CmMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "\u2304",
                        modifier = Modifier.graphicsLayer { rotationZ = statsChevronRot },
                        color = CmMuted,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onSharePgn,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CmButtonBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CmButtonBg,
                        contentColor = CmBubbleText
                    )
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                ImportMenu(
                    onPaste = onPaste,
                    onOpenFile = onOpenFile,
                    onSample = onSample,
                    onChessCom = onChessCom,
                    modifier = Modifier.weight(1f),
                    buttonLabel = "New Game",
                    actionStyle = true
                )
            }

            if (worstMoves.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Key moments",
                        color = CmText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    worstMoves.forEach { (index, label) ->
                        val ply = index + 1
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CmSurface,
                            contentColor = CmText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectPly(ply) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClassificationIcon(label = label.label, modifier = Modifier.size(34.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${moveNumberLabel(game, index)} ${game.sans[index]} • ${label.label}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cpLossText(label.cpLoss),
                                        fontSize = 13.sp, lineHeight = 17.sp,
                                        color = CmMuted,
                                        maxLines = 1
                                    )
                                }
                                Text("›", fontSize = 22.sp, color = CmMuted)
                            }
                        }
                    }
                }
            }
        }

        GreenCtaButton(
            text = "Start Review",
            onClick = onStartReview,
            fontSizeSp = 20f,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).height(57.dp)
        )
        TextButton(
            onClick = onHome,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp)
        ) {
            Text("Back to home", color = CmMuted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
private data class PieceSlide(
    val from: Int,
    val to: Int,
    val duringPiece: Piece,
    val arrivedPiece: Piece,
    val knight: Boolean,
    val promotion: Boolean,
    val durationMs: Int
)

private data class PieceMotion(
    val slides: Map<Int, PieceSlide> = emptyMap(),
    val capturedSquare: Int = -1,
    val capturedPiece: Piece? = null,
    val soundDelayMs: Int = 0
) {
    val isEmpty: Boolean
        get() = slides.isEmpty() && capturedPiece == null
}

/**
 * True when [current] is exactly [previous] after applying [move]
 * (promotions included). Jumps, undos and restores fail this check, so
 * they are drawn still instead of synthesizing slides for many pieces.
 */
private fun isForwardMove(
    previous: Map<Int, Piece>,
    current: Map<Int, Piece>,
    move: Move
): Boolean {
    val moving = previous[move.from] ?: return false
    val arrived = current[move.to] ?: return false
    val expected = if (move.promotion != null) {
        Piece(move.promotion, moving.color)
    } else {
        moving
    }
    if (arrived != expected) return false
    if (current[move.from] == moving) return false
    return true
}

private fun capturedByMove(
    previous: Map<Int, Piece>,
    move: Move
): Pair<Int, Piece>? {
    val moving = previous[move.from] ?: return null
    val onDestination = previous[move.to]
    if (onDestination != null && onDestination.color != moving.color) {
        return move.to to onDestination
    }
    if (moving.type == PieceType.PAWN && onDestination == null &&
        fileOf(move.from) != fileOf(move.to)
    ) {
        val victimSquare = squareAt(fileOf(move.to), rankOf(move.from))
        val victim = previous[victimSquare]
        if (victim?.type == PieceType.PAWN && victim.color != moving.color) {
            return victimSquare to victim
        }
    }
    return null
}

private fun slideDurationMs(from: Int, to: Int, knight: Boolean): Int {
    if (knight) return 235
    val distance = maxOf(
        abs(fileOf(to) - fileOf(from)),
        abs(rankOf(to) - rankOf(from))
    )
    return (165 + 28 * distance).coerceIn(175, 300)
}

/**
 * Plan one forward ply for the board-level overlay: the moved piece
 * glides above the squares (a promoting pawn glides as a pawn and morphs
 * on landing), the rook glides too when castling, and a captured piece
 * fades in place until the capturer lands.
 */
private fun computePieceMotion(
    previous: Map<Int, Piece>,
    current: Map<Int, Piece>,
    move: Move?
): PieceMotion {
    if (move == null || previous.isEmpty() || previous == current) return PieceMotion()
    if (!isForwardMove(previous, current, move)) return PieceMotion()
    val moving = previous[move.from] ?: return PieceMotion()
    val arrived = current[move.to] ?: return PieceMotion()
    val slides = mutableMapOf<Int, PieceSlide>()
    slides[move.to] = PieceSlide(
        from = move.from,
        to = move.to,
        duringPiece = moving,
        arrivedPiece = arrived,
        knight = moving.type == PieceType.KNIGHT,
        promotion = move.promotion != null,
        durationMs = slideDurationMs(move.from, move.to, moving.type == PieceType.KNIGHT)
    )
    var soundDelayMs = slides[move.to]?.durationMs ?: 0
    val isCastle = moving.type == PieceType.KING &&
        abs(fileOf(move.to) - fileOf(move.from)) == 2
    if (isCastle) {
        val rookFrom = when (move.to) {
            squareAt(6, 0) -> squareAt(7, 0)
            squareAt(2, 0) -> squareAt(0, 0)
            squareAt(6, 7) -> squareAt(7, 7)
            squareAt(2, 7) -> squareAt(0, 7)
            else -> -1
        }
        val rookTo = when (move.to) {
            squareAt(6, 0) -> squareAt(5, 0)
            squareAt(2, 0) -> squareAt(3, 0)
            squareAt(6, 7) -> squareAt(5, 7)
            squareAt(2, 7) -> squareAt(3, 7)
            else -> -1
        }
        val rook = if (rookFrom >= 0) previous[rookFrom] else null
        if (rook?.type == PieceType.ROOK && rookTo >= 0 && current[rookTo] == rook) {
            slides[rookTo] = PieceSlide(
                from = rookFrom,
                to = rookTo,
                duringPiece = rook,
                arrivedPiece = rook,
                knight = false,
                promotion = false,
                durationMs = slideDurationMs(rookFrom, rookTo, knight = false)
            )
            // The dedicated castle recording already contains both knocks.
            soundDelayMs = 120
        }
    }
    val captured = capturedByMove(previous, move)
    return PieceMotion(
        slides = slides,
        capturedSquare = captured?.first ?: -1,
        capturedPiece = captured?.second,
        soundDelayMs = soundDelayMs
    )
}

@Composable
private fun BoardOptionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp, color = CmText)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
            checkedTrackColor = CmAccent,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF45413B),
                uncheckedThumbColor = Color(0xFFB8B2A7),
                uncheckedBorderColor = Color.Transparent,
                checkedBorderColor = Color.Transparent
            )
        )
    }
}

/**
 * Tip point of a straight board arrow from [from] to [to]: on long
 * arrows the tip stops at 88% of the way so the arrowhead rests at the
 * destination piece instead of sliding underneath its centre; short
 * (adjacent-square) arrows point right at the centre. All arrows —
 * knight moves included — are straight lines, per the chessground
 * convention (L-shaped knight routes were proposed and rejected
 * upstream: knights don't move in an L shape across the board).
 */
internal fun arrowTip(from: Offset, to: Offset, squareSize: Float): Offset {
    val delta = to - from
    val distance = delta.getDistance()
    if (distance <= squareSize * 1.5f || distance == 0f) return to
    return Offset(from.x + delta.x * 0.88f, from.y + delta.y * 0.88f)
}

@Composable
private fun Board(
    position: Position,
    flipped: Boolean,
    selectedSquare: Int,
    lastMove: Move?,
    bestMove: Move?,
    hintMove: Move? = null,
    attackFrom: Int = -1,
    attackTargets: List<Int> = emptyList(),
    badgeLabel: String? = null,
    lastMoveSan: String? = null,
    soundEnabled: Boolean = true,
    showArrows: Boolean = true,
    animateMoves: Boolean = true,
    onSquare: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalFromSelected = remember(position, selectedSquare) {
        if (selectedSquare >= 0) {
            position.legalMoves().filter { it.from == selectedSquare }
        } else {
            emptyList()
        }
    }
    val targetSquares = remember(legalFromSelected) { legalFromSelected.map { it.to }.toSet() }
    val kingInCheckSquare = remember(position) {
        if (position.isInCheck(position.turn)) {
            position.board.indexOfFirst { it?.type == PieceType.KING && it.color == position.turn }
        } else {
            -1
        }
    }

    val boardContext = LocalContext.current
    val soundPlayer = remember { BoardSoundPlayer(boardContext) }
    DisposableEffect(Unit) { onDispose { soundPlayer.release() } }
    LaunchedEffect(soundEnabled) { soundPlayer.enabled = soundEnabled }

    // Board motion is planned from the previous displayed occupancy. Only a
    // single forward ply animates/sounds; jumps, undos and scan previews are
    // drawn still (the caller also disables both while scanning).
    val currentPieces = remember(position) {
        position.board.mapIndexedNotNull { square, piece -> piece?.let { square to it } }.toMap()
    }
    var previousPieces by remember { mutableStateOf<Map<Int, Piece>>(emptyMap()) }
    val pieceMotion = remember(position, lastMove, animateMoves) {
        if (animateMoves) {
            computePieceMotion(previousPieces, currentPieces, lastMove)
        } else {
            PieceMotion()
        }
    }
    val pieceSlides = pieceMotion.slides

    // The sound kind is decided during composition (while previousPieces
    // still holds the prior position), then played when the sliding piece
    // lands instead of at slide-start.
    val forwardSoundKind = remember(position, lastMove, lastMoveSan) {
        val move = lastMove
        if (move == null || !isForwardMove(previousPieces, currentPieces, move)) {
            null
        } else {
            val san = lastMoveSan.orEmpty()
            val moving = previousPieces[move.from]
            val isCastle = moving?.type == PieceType.KING &&
                abs(fileOf(move.to) - fileOf(move.from)) == 2
            val isCapture = capturedByMove(previousPieces, move) != null || san.contains("x")
            val givesCheck = position.isInCheck(position.turn)
            when {
                move.promotion != null || san.contains("=") -> BoardSoundPlayer.Kind.PROMOTE
                givesCheck -> BoardSoundPlayer.Kind.CHECK
                isCastle || san.startsWith("O-O") -> BoardSoundPlayer.Kind.CASTLE
                isCapture -> BoardSoundPlayer.Kind.CAPTURE
                else -> BoardSoundPlayer.Kind.MOVE
            }
        }
    }
    var lastSoundedMove by remember { mutableStateOf<Move?>(null) }
    LaunchedEffect(lastMove, position, forwardSoundKind) {
        val move = lastMove
        val kind = forwardSoundKind
        if (move != null && kind != null && move != lastSoundedMove && soundEnabled) {
            lastSoundedMove = move
            if (animateMoves && !pieceMotion.isEmpty) {
                delay(pieceMotion.soundDelayMs.toLong())
            }
            soundPlayer.play(kind)
        }
    }
    LaunchedEffect(position) { previousPieces = currentPieces }

    BoxWithConstraints(
        modifier = modifier
            .background(BoardDark)
    ) {
        val squareDp = maxWidth / 8
        val density = LocalDensity.current
        val coordinateFontSize = with(density) { (squareDp.toPx() * 0.18f).toSp() }

        Column(Modifier.fillMaxSize()) {
            for (displayRow in 0..7) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    for (displayCol in 0..7) {
                        val square = displaySquare(displayRow, displayCol, flipped)
                        val file = fileOf(square)
                        val rank = rankOf(square)
                        val isLight = (file + rank) % 2 == 1
                        val piece = position.pieceAt(square)
                        val background = if (isLight) BoardLight else BoardDark

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(background)
                                .clickable {
                                    val tappedPiece = position.pieceAt(square)
                                    when {
                                        square in targetSquares -> Unit
                                        tappedPiece != null && tappedPiece.color == position.turn ->
                                            soundPlayer.play(BoardSoundPlayer.Kind.SELECT)
                                        selectedSquare >= 0 ->
                                            soundPlayer.play(BoardSoundPlayer.Kind.ILLEGAL)
                                    }
                                    onSquare(square)
                                }
                        ) {
                            if (square == kingInCheckSquare) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Color(0x55FF0000))
                                )
                            }
                            if (square == selectedSquare) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFFF7F883))
                                )
                            } else if (lastMove != null && (square == lastMove.from || square == lastMove.to)) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFFBBCB46))
                                )
                            }
                            if (displayCol == 0) {
                                Text(
                                    text = "${rank + 1}",
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 4.dp, top = 3.dp),
                                    fontSize = coordinateFontSize,
                                    color = if (isLight) BoardDark else BoardLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (displayRow == 7) {
                                Text(
                                    text = "${'a' + file}",
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 4.dp, bottom = 3.dp),
                                    fontSize = coordinateFontSize,
                                    color = if (isLight) BoardDark else BoardLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (square in targetSquares) {
                                if (piece == null) {
                                    Box(
                                        Modifier
                                            .align(Alignment.Center)
                                            .size(squareDp * 0.28f)
                                            .clip(CircleShape)
                                            .background(Color(0x33000000))
                                    )
                                } else {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .padding(2.dp)
                                            .border(squareDp * 0.055f, Color(0x66000000), RoundedCornerShape(percent = 50))
                                    )
                                }
                            }
                            if (piece != null && pieceSlides[square] == null) {
                                Image(
                                    painter = painterResource(pieceDrawableRes(piece)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(squareDp * 0.045f)
                                        .fillMaxSize()
                                )
                            }

                        }
                    }
                }
            }
        }

        // Moving/captured pieces live in a board-level overlay above the
        // squares, so a glide is never painted over by later-drawn squares
        // and a captured piece can fade in place until the capturer lands.
        val capturedPiece = pieceMotion.capturedPiece
        if (pieceMotion.capturedSquare >= 0 && capturedPiece != null) {
            key("captured-${pieceMotion.capturedSquare}-${lastMove?.uci()}") {
                val fade = remember(pieceMotion.capturedSquare, lastMove) { Animatable(0f) }
                LaunchedEffect(pieceMotion.capturedSquare, lastMove) {
                    fade.snapTo(0f)
                    fade.animateTo(
                        1f,
                        tween(
                            if (pieceMotion.soundDelayMs > 0) pieceMotion.soundDelayMs else 170,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
                if (fade.value < 1f) {
                    val row = rowForSquare(pieceMotion.capturedSquare, flipped)
                    val col = colForSquare(pieceMotion.capturedSquare, flipped)
                    Box(
                        modifier = Modifier
                            .offset(x = squareDp * col.toFloat(), y = squareDp * row.toFloat())
                            .size(squareDp)
                            .padding(squareDp * 0.045f)
                            .graphicsLayer {
                                alpha = 1f - 0.85f * fade.value
                                scaleX = 1f - 0.18f * fade.value
                                scaleY = 1f - 0.18f * fade.value
                            }
                    ) {
                        Image(
                            painter = painterResource(pieceDrawableRes(capturedPiece)),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        pieceSlides.forEach { (destination, slide) ->
            key(destination, slide.from, slide.to) {
                val progress = remember(destination, slide.from, slide.to, lastMove) { Animatable(0f) }
                LaunchedEffect(destination, slide.from, slide.to, lastMove) {
                    progress.snapTo(0f)
                    progress.animateTo(1f, tween(slide.durationMs, easing = FastOutSlowInEasing))
                }
                val remaining = 1f - progress.value
                val fromRow = rowForSquare(slide.from, flipped)
                val fromCol = colForSquare(slide.from, flipped)
                val toRow = rowForSquare(destination, flipped)
                val toCol = colForSquare(destination, flipped)
                val offsetX = toCol + (fromCol - toCol) * remaining
                val offsetY = toRow + (fromRow - toRow) * remaining
                val drawnPiece = if (slide.promotion && progress.value < 0.98f) {
                    slide.duringPiece
                } else {
                    slide.arrivedPiece
                }
                Box(
                    modifier = Modifier
                        .offset(x = squareDp * offsetX, y = squareDp * offsetY)
                        .size(squareDp)
                        .padding(squareDp * 0.045f)
                ) {
                    Image(
                        painter = painterResource(pieceDrawableRes(drawnPiece)),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Arrow layers, matching the reference review screens: the green
        // best-move arrow (Best tab), the green hint arrow showing the
        // missed engine move on suboptimal plays, and orange attack
        // arrows from the moved piece to the enemy pieces it now hits.
        val arrowSpecs = buildList {
            if (bestMove != null && showArrows) {
                add(Triple(bestMove.from, bestMove.to, BestMoveGreen.copy(alpha = 0.88f)))
            }
            if (hintMove != null && showArrows) {
                add(Triple(hintMove.from, hintMove.to, BestMoveGreen.copy(alpha = 0.88f)))
            }
            if (showArrows && attackFrom >= 0) {
                attackTargets.forEach { target ->
                    add(Triple(attackFrom, target, AttackArrowOrange.copy(alpha = 0.9f)))
                }
            }
        }
        if (arrowSpecs.isNotEmpty()) {
            val arrowProgress = remember(arrowSpecs, flipped) { Animatable(0f) }
            LaunchedEffect(arrowSpecs, flipped) {
                arrowProgress.snapTo(0f)
                arrowProgress.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            }
            Canvas(Modifier.fillMaxSize()) {
                val squareSize = size.width / 8f
                fun center(square: Int): Offset {
                    val row = rowForSquare(square, flipped)
                    val col = colForSquare(square, flipped)
                    return Offset((col + 0.5f) * squareSize, (row + 0.5f) * squareSize)
                }
                fun drawRoute(fromSquare: Int, toSquare: Int, arrowColor: Color) {
                val from = center(fromSquare)
                val to = center(toSquare)
                // Straight centre-to-centre route for every piece,
                // knights included (see arrowTip). Best, hint and attack
                // arrows all share this drawing, differing only in colour.
                val route = listOf(from, arrowTip(from, to, squareSize))
                val segmentLengths = route.zipWithNext { a, b -> (b - a).getDistance() }
                val totalLength = segmentLengths.sum()
                if (totalLength > 0f) {
                    val progress = arrowProgress.value.coerceIn(0f, 1f)
                    // Walk the route drawing up to progress * totalLength,
                    // tracking the tip and the direction of its segment so
                    // the animation and arrowhead follow the elbow.
                    var remaining = totalLength * progress
                    var tip = from
                    var unit = route[1] - route[0]
                    val firstLength = unit.getDistance()
                    unit = if (firstLength > 0f) Offset(unit.x / firstLength, unit.y / firstLength) else Offset.Zero
                    for (i in 0 until route.size - 1) {
                        val a = route[i]
                        val b = route[i + 1]
                        val segDelta = b - a
                        val segLength = segmentLengths[i]
                        val segUnit = if (segLength > 0f) {
                            Offset(segDelta.x / segLength, segDelta.y / segLength)
                        } else {
                            Offset.Zero
                        }
                        if (remaining >= segLength) {
                            drawLine(
                                color = arrowColor,
                                start = a,
                                end = b,
                                strokeWidth = squareSize * 0.15f,
                                cap = StrokeCap.Round
                            )
                            remaining -= segLength
                            tip = b
                            unit = segUnit
                        } else {
                            tip = Offset(a.x + segUnit.x * remaining, a.y + segUnit.y * remaining)
                            if (remaining > 0f) {
                                drawLine(
                                    color = arrowColor,
                                    start = a,
                                    end = Offset(tip.x - segUnit.x * squareSize * 0.2f, tip.y - segUnit.y * squareSize * 0.2f),
                                    strokeWidth = squareSize * 0.15f,
                                    cap = StrokeCap.Round
                                )
                            }
                            unit = segUnit
                            remaining = 0f
                            break
                        }
                    }
                    if (unit != Offset.Zero) {
                        val perp = Offset(-unit.y, unit.x)
                        val headScale = progress.coerceAtLeast(0.15f)
                        val headLength = squareSize * 0.44f * headScale
                        val headWidth = squareSize * 0.36f * headScale
                        val headBase = Offset(tip.x - unit.x * headLength, tip.y - unit.y * headLength)
                        val head = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(
                                headBase.x + perp.x * headWidth / 2f,
                                headBase.y + perp.y * headWidth / 2f
                            )
                            lineTo(
                                headBase.x - perp.x * headWidth / 2f,
                                headBase.y - perp.y * headWidth / 2f
                            )
                            close()
                        }
                        drawPath(head, arrowColor)
                    }
                }
                }
                arrowSpecs.forEach { (fromSquare, toSquare, color) -> drawRoute(fromSquare, toSquare, color) }
            }
        }
        // Classification badge as a board-level overlay: inside a square
        // cell it was clipped by later-painted sibling squares.
        if (badgeLabel != null && lastMove != null) {
            val badgeRow = rowForSquare(lastMove.to, flipped)
            val badgeCol = colForSquare(lastMove.to, flipped)
            val badgeSize = squareDp * 0.55f
            val badgeScale = remember(lastMove.to, badgeLabel) { Animatable(1f) }
            LaunchedEffect(badgeLabel, lastMove) {
                badgeScale.snapTo(0.35f)
                badgeScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
            }
            // Clamp the badge inside the board so edge-file/rank moves
            // (a5, h3, a8=Q…) keep the whole badge on screen instead of
            // spilling past the board edge like the reference bug.
            val badgeX = (squareDp * (badgeCol + 1) - squareDp * 0.17f)
                .coerceIn(0.dp, (maxWidth - badgeSize).coerceAtLeast(0.dp))
            val badgeY = (squareDp * badgeRow - squareDp * 0.22f)
                .coerceIn(0.dp, (maxHeight - badgeSize).coerceAtLeast(0.dp))
            Box(
                Modifier
                    .offset(x = badgeX, y = badgeY)
                    .size(badgeSize)
                    .graphicsLayer { scaleX = badgeScale.value; scaleY = badgeScale.value },
                contentAlignment = Alignment.Center
            ) {
                ClassificationIcon(label = badgeLabel, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun AnalysisPanel(state: ChessUiState) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CmSurface,
        contentColor = CmText,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Stockfish", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
            Text(
                text = state.currentEvalText,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CmText
            )
            Text("Best: ${state.currentBestText}", fontSize = 15.sp, lineHeight = 21.sp)
            if (state.currentPvText.isNotBlank()) {
                Text(state.currentPvText, fontSize = 15.sp, lineHeight = 21.sp)
            }
            val engineMeta = engineMetaText(state)
            if (engineMeta.isNotBlank()) {
                Text(engineMeta, fontSize = 13.sp, lineHeight = 17.sp, color = CmMuted)
            }
        }
    }
}

private data class MoveRow(val number: Int, val whitePly: Int?, val blackPly: Int?)

private fun buildMoveRows(game: LoadedGame): List<MoveRow> {
    val rows = mutableListOf<MoveRow>()
    var number = game.startPosition.fullmoveNumber
    var ply = 1
    if (game.startPosition.turn != ChessColor.WHITE && game.moves.isNotEmpty()) {
        rows += MoveRow(number, null, ply)
        ply = 2
        number++
    }
    while (ply <= game.moves.size) {
        val whitePly = ply
        val blackPly = (ply + 1).takeIf { it <= game.moves.size }
        rows += MoveRow(number, whitePly, blackPly)
        ply += 2
        number++
    }
    return rows
}

private fun moveItemIndexForPly(rows: List<MoveRow>, displayIndex: Int): Int {
    if (displayIndex <= 0) return 0
    rows.forEachIndexed { index, row ->
        if (row.whitePly == displayIndex || row.blackPly == displayIndex) return index + 1
    }
    return rows.size
}

@Composable
private fun MoveList(game: LoadedGame, state: ChessUiState, onSelect: (Int) -> Unit) {
    val rows = remember(game) { buildMoveRows(game) }
    val listState = rememberLazyListState()
    val currentItemIndex = remember(rows, state.displayIndex) { moveItemIndexForPly(rows, state.displayIndex) }

    LaunchedEffect(state.displayIndex) {
        if (!listState.isScrollInProgress) {
            if (state.isScanning) {
                listState.scrollToItem(currentItemIndex, -72)
            } else {
                listState.animateScrollToItem(currentItemIndex, -72)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item(key = "start") {
            MovePlyCell(
                san = "Start position",
                moveLabel = null,
                evalText = null,
                selected = state.displayIndex == 0,
                onClick = { onSelect(0) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        itemsIndexed(rows, key = { _, row -> row.number }) { _, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${row.number}.",
                    modifier = Modifier.width(30.dp),
                    fontSize = 12.sp,
                    color = CmMuted,
                    maxLines = 1
                )
                MoveCellForPly(
                    game = game,
                    state = state,
                    ply = row.whitePly,
                    onSelect = onSelect,
                    modifier = Modifier.weight(1f)
                )
                MoveCellForPly(
                    game = game,
                    state = state,
                    ply = row.blackPly,
                    onSelect = onSelect,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MoveCellForPly(
    game: LoadedGame,
    state: ChessUiState,
    ply: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (ply == null) {
        Box(modifier = modifier.height(36.dp))
    } else {
        // The eval shown next to a move is the engine's score for the
        // position AFTER that move — Chess.com's move list convention.
        val afterAnalysis = state.analyses[ply]
        MovePlyCell(
            san = game.sans[ply - 1],
            moveLabel = state.moveLabels[ply - 1],
            evalText = evalChipText(afterAnalysis),
            selected = state.displayIndex == ply,
            onClick = { onSelect(ply) },
            modifier = modifier
        )
    }
}

@Composable
private fun MovePlyCell(
    san: String,
    moveLabel: MoveLabel?,
    evalText: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Chess.com-style neutral cells: dark row, coloured classification dot,
    // white move text; the current move sits on a raised grey cell. The
    // post-move engine eval sits right-aligned in muted ink.
    val animatedColor by animateColorAsState(
        if (selected) Color(0xFF3A3633) else Color(0xFF2B2825),
        tween(200),
        label = "moveCellBg"
    )
    val cellScale by animateFloatAsState(
        if (selected) 1.04f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "moveCellScale"
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = animatedColor,
        modifier = modifier
            .graphicsLayer { scaleX = cellScale; scaleY = cellScale }
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(labelColor(moveLabel?.label, false))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = san + moveLabel?.let { " • ${shortLabel(it.label)}" }.orEmpty(),
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = CmText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!evalText.isNullOrBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = evalText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CmMuted,
                    maxLines = 1
                )
            }
        }
    }
}

private fun labelColor(label: String?, selected: Boolean): Color {
    if (selected) return CmAccent
    return classificationBadgeColor(label)
}

/**
 * Official classification badge colours (Chess.com's published brand
 * icon set): Brilliant #26C2A3, Great #749BBF, Tricky #7A66F4, Best /
 * Excellent / Forced #81B64C, Good #95B776, Book #D5A47D, Inaccuracy
 * #F7C631, Mistake #FFA459, Miss #FF7769, Blunder #FA412D.
 */
internal fun classificationBadgeColor(label: String?): Color = when (label) {
    "Brilliant" -> Color(0xFF26C2A3)
    "Great" -> Color(0xFF749BBF)
    "Tricky" -> Color(0xFF7A66F4)
    "Best", "Excellent", "Forced" -> Color(0xFF81B64C)
    "Good" -> Color(0xFF95B776)
    "Book" -> Color(0xFFD5A47D)
    "Inaccuracy" -> Color(0xFFF7C631)
    "Mistake" -> Color(0xFFFFA459)
    "Miss" -> Color(0xFFFF7769)
    "Blunder" -> Color(0xFFFA412D)
    else -> CmTrack
}

private fun shortLabel(label: String): String = when (label) {
    "Excellent" -> "Excellent"
    "Inaccuracy" -> "Inaccuracy"
    else -> label
}

private fun statusText(position: Position): String = when (position.status()) {
    GameStatus.CHECKMATE -> if (position.isInCheck(position.turn)) "checkmate" else "checkmate"
    GameStatus.STALEMATE -> "stalemate"
    GameStatus.DRAW -> "draw"
    GameStatus.ONGOING -> if (position.isInCheck(position.turn)) "check" else "ongoing"
}

private fun displaySquare(displayRow: Int, displayCol: Int, flipped: Boolean): Int {
    val file = if (flipped) 7 - displayCol else displayCol
    val rank = if (flipped) displayRow else 7 - displayRow
    return squareAt(file, rank)
}

private fun rowForSquare(square: Int, flipped: Boolean): Int =
    if (flipped) rankOf(square) else 7 - rankOf(square)

private fun colForSquare(square: Int, flipped: Boolean): Int =
    if (flipped) 7 - fileOf(square) else fileOf(square)

private fun pieceDrawableRes(piece: Piece): Int = when (piece.type) {
    PieceType.KING -> if (piece.color == ChessColor.WHITE) R.drawable.piece_wk else R.drawable.piece_bk
    PieceType.QUEEN -> if (piece.color == ChessColor.WHITE) R.drawable.piece_wq else R.drawable.piece_bq
    PieceType.ROOK -> if (piece.color == ChessColor.WHITE) R.drawable.piece_wr else R.drawable.piece_br
    PieceType.BISHOP -> if (piece.color == ChessColor.WHITE) R.drawable.piece_wb else R.drawable.piece_bb
    PieceType.KNIGHT -> if (piece.color == ChessColor.WHITE) R.drawable.piece_wn else R.drawable.piece_bn
    PieceType.PAWN -> if (piece.color == ChessColor.WHITE) R.drawable.piece_wp else R.drawable.piece_bp
}
