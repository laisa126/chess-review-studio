package studio.chessreview.app.ui

import android.content.Intent

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import studio.chessreview.app.chess.OpeningBook
import java.util.Locale
import kotlin.math.exp
import kotlin.math.roundToInt
import studio.chessreview.app.chess.Color as ChessColor

private val BoardLight = Color(0xFFEEEED2)
private val BoardDark = Color(0xFF769655)
private val SelectedGold = Color(0xFFFFD54F)
private val LastMoveTint = Color(0xFFFFF59D)
private val BestMoveGreen = Color(0xFF43A047)

// Exact design tokens from n5za/chess-mate (popup.css :root variables and
// the content.js move-review card styles), wired into Compose.
private val CmBackground = Color(0xFF2E2A27)
private val CmSurface = Color(0xFF332F2B)
private val CmBorder = Color(0xFF45413B)
private val CmText = Color(0xFFF1F1F1)
private val CmMuted = Color(0xFF969592)
private val CmAccent = Color(0xFF81B64C)
private val HeaderIconTint = Color(0xFFBCB7AF)
private val CmControlBorder = Color(0xFF45413B)
private val CmBubbleBorder = Color(0xFFEDEAE3)
private val CmBubbleStart = Color(0xFFFFFFFF)
private val CmBubbleEnd = Color(0xFFFFFFFF)
private val CmCardStart = Color(0xFF4C4847)
private val CmCardEnd = Color(0xFF4C4847)
private val CmMetricBg = Color(0xFF4C4847)
private val CmMetricBorder = Color(0xFF4C4847)
private val CmPillBorder = Color(0xFFF1F1EF)
private val CmPillText = Color(0xFF2B2723)
private val CmEyebrow = Color(0xFF969592)
private val CmTrack = Color(0xFF45413B)
private val CmButtonBg = Color(0xFF3E3B38)
private val CmButtonBorder = Color(0xFF4C4847)
private val CmBadgeBg = Color(0xFFD5A47D)
private val CmBookTan = Color(0xFFD5A47D)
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
private val ScreenBackgroundBrush = Brush.verticalGradient(listOf(Color(0xFF262320), Color(0xFF211E1B)))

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
    var wasScanning by remember { mutableStateOf(false) }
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
                PgnGame(currentGame.headers, currentGame.startPosition, currentGame.moves, currentGame.sans, currentGame.result)
            )
            clipboard.setText(AnnotatedString(pgn))
            viewModel.setMessage("PGN copied to clipboard.")
        }
    }

    val shareGamePgn: () -> Unit = {
        val currentGame = state.game
        if (currentGame != null) {
            val pgn = PgnParser.toPgn(
                PgnGame(currentGame.headers, currentGame.startPosition, currentGame.moves, currentGame.sans, currentGame.result)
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
            onCloseReview = { showSummary = false },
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boardSize = minOf(maxWidth - 16.dp, (maxHeight - 399.dp).coerceAtLeast(150.dp))
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ScreenBackgroundBrush)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (game == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "♞ Chess Review Studio",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        ImportMenu(
                            onPaste = { showPasteDialog = true },
                            onOpenFile = openFilePicker,
                            onSample = { viewModel.loadSample() },
                            onChessCom = { showChessComDialog = true }
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = HeaderIconTint, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { showMoveListSheet = true }) {
                            SearchStarGlyph(color = HeaderIconTint, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { showSettingsSheet = true }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = HeaderIconTint, modifier = Modifier.size(22.dp))
                        }
                    }
                    Text(
                        text = "Game Review",
                        color = CmText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    }
                }

                if (state.gameLabels.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        itemsIndexed(state.gameLabels) { index, label ->
                            val selected = index == state.gameIndex
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) CmAccent else CmTrack,
                                modifier = Modifier.clickable { viewModel.selectGame(index) }
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (game == null) {
                    var emptyVisible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { emptyVisible = true }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = emptyVisible,
                            enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 8 }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .shadow(10.dp, CircleShape, clip = false, ambientColor = Color(0x55000000))
                                        .clip(CircleShape)
                                        .background(CmSurface)
                                        .border(1.dp, CmBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("♞", fontSize = 44.sp, color = CmAccent)
                                }
                                Text(
                                    text = "Import a game to start reviewing",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CmText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Paste a PGN, open a file, load the sample game \u2014 or pull your latest games straight from Chess.com.",
                                    fontSize = 15.sp, lineHeight = 21.sp,
                                    color = CmMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                GreenCtaButton(text = "Import from Chess.com", onClick = { showChessComDialog = true }, modifier = Modifier.fillMaxWidth().height(52.dp))
                                OutlinedButton(
                                    onClick = { viewModel.loadSample() },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CmButtonBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = CmButtonBg,
                                        contentColor = CmText
                                    ),
                                ) {
                                    Text("Load sample game", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { showPasteDialog = true },
                                        modifier = Modifier.weight(1f).height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CmButtonBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = CmButtonBg,
                                            contentColor = CmText
                                        ),
                                    ) {
                                        Text("Paste PGN", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = openFilePicker,
                                        modifier = Modifier.weight(1f).height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CmButtonBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = CmButtonBg,
                                            contentColor = CmText
                                        ),
                                    ) {
                                        Text("Open file", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CmSurface,
                                    contentColor = CmText,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "Review options",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            AnalysisPreset.entries.forEach { preset ->
                                                val selected = preset == state.preset
                                                ChessPresetChip(preset.label, selected, { viewModel.setPreset(preset) }, Modifier.weight(1f))
                                            }
                                        }
                                        BoardOptionRow("Auto-analyze on import", state.autoAnalyze) {
                                            viewModel.setAutoAnalyze(it)
                                        }
                                        BoardOptionRow("Move sounds", state.soundEnabled) {
                                            viewModel.setSoundEnabled(it)
                                        }
                                        BoardOptionRow("Best-move arrow", state.showArrows) {
                                            viewModel.setShowArrows(it)
                                        }
                                        BoardOptionRow("Piece animation", state.animateMoves) {
                                            viewModel.setAnimateMoves(it)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val displayIndex = state.displayIndex.coerceIn(0, game.moves.size)
                    val position = game.positions[displayIndex]
                    val analysis = state.analyses[displayIndex]
                    val bestMove = analysis?.bestMove?.let { Move.parseUci(it) }
                    val lastMove = if (displayIndex > 0) game.moves[displayIndex - 1] else null
                    val lastLabel = if (displayIndex > 0) state.moveLabels[displayIndex - 1] else null
                    val badgeSymbol = classificationSymbol(lastLabel?.label)
                    val badgeColor = labelColor(lastLabel?.label, false)

                    Spacer(Modifier.height(76.dp))

                    Box(modifier = Modifier.padding(horizontal = 9.dp)) {
                        CoachBubble(
                            headline = if (reviewTab == ReviewTab.BEST) bestHeadline(state, displayIndex) else coachHeadline(game, state, displayIndex),
                            body = if (reviewTab == ReviewTab.BEST) bestBody(state, displayIndex) else coachBody(game, state, displayIndex),
                            badgeSymbol = badgeSymbol,
                            badgeColor = badgeColor,
                            badgeIsBook = lastLabel?.label == "Book",
                            evalText = evalChipText(analysis)
                        )
                    }

                    if (state.isScanning || state.isSearching) {
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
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

                    Row(modifier = Modifier.fillMaxWidth()) {
                        EvalBarPill(
                            whiteShare = evalWhiteShare(analysis),
                            flipped = state.flipped,
                            modifier = Modifier.width(16.dp).height(boardSize)
                        )
                        Board(
                                position = position,
                                flipped = state.flipped,
                                selectedSquare = state.selectedSquare,
                                lastMove = lastMove,
                                bestMove = if (reviewTab == ReviewTab.BEST) bestMove else null,
                                badgeSymbol = badgeSymbol,
                                badgeColor = badgeColor,
                                badgeIsBook = lastLabel?.label == "Book",
                                lastMoveSan = if (displayIndex > 0) game.sans[displayIndex - 1] else null,
                                soundEnabled = state.soundEnabled && !state.isScanning && state.scanPreviewIndex == null,
                                showArrows = state.showArrows,
                                animateMoves = state.animateMoves && !state.isScanning && state.scanPreviewIndex == null,
                                onSquare = { viewModel.selectSquare(it) },
                                modifier = Modifier.size(boardSize)
                            )
                    }
                    if (state.selectedSquare >= 0) {
                        Text(
                            text = "Selected ${squareName(state.selectedSquare)} \u2014 tap a highlighted square to move.",
                            fontSize = 13.sp, lineHeight = 17.sp,
                            color = CmAccent,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(27.dp))

                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        MoveStrip(
                            game = game,
                            state = state,
                            onSelect = { viewModel.goTo(it) }
                        )
                    }

                    ReviewBottomBar(
                        tab = reviewTab,
                        onExplain = { reviewTab = ReviewTab.EXPLAIN },
                        onBest = {
                            reviewTab = ReviewTab.BEST
                            if (state.analyses[displayIndex]?.bestMove == null && !state.isSearching) {
                                viewModel.analyzeCurrent()
                            }
                        },
                        onSkills = {
                            if (state.summaryText.isNotBlank()) {
                                showSummary = true
                            } else {
                                viewModel.analyzeGame()
                            }
                        },
                        canNext = displayIndex < game.moves.size,
                        onNext = { viewModel.goForward() },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Flip board", fontSize = 15.sp, color = CmText)
                    OutlinedButton(
                        onClick = { viewModel.toggleFlip() },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CmButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CmButtonBg,
                            contentColor = CmText
                        )
                    ) { Text("Flip") }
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
            }
        }
    }

    if (showChessComDialog && state.chessComGames.isEmpty()) {
        var chessComUsername by remember { mutableStateOf(state.chessComUsername) }
        ChessDialogShell(
            title = "Import from Chess.com",
            onDismiss = { showChessComDialog = false },
            confirmText = "Fetch games",
            onConfirm = { viewModel.fetchChessComGames(chessComUsername) },
            confirmEnabled = !state.isLoadingChessCom && chessComUsername.isNotBlank()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a Chess.com username to load their most recent games.",
                    color = CmMuted,
                    fontSize = 15.sp, lineHeight = 21.sp
                )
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
                        border = BorderStroke(1.dp, CmBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF45413B),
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
        shape = RoundedCornerShape(12.dp),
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
    SKILLS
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
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CmButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CmButtonBg,
                    contentColor = CmBubbleText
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
            DropdownMenuItem(text = { Text("Paste PGN") }, onClick = { expanded = false; onPaste() })
            DropdownMenuItem(text = { Text("Import from Chess.com") }, onClick = { expanded = false; onChessCom() })
            DropdownMenuItem(text = { Text("Open file") }, onClick = { expanded = false; onOpenFile() })
            DropdownMenuItem(text = { Text("Load sample game") }, onClick = { expanded = false; onSample() })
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
            .height(40.dp)
            .clip(CircleShape)
            .background(if (selected) CmAccent else CmTrack)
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
    large: Boolean = false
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
            .shadow(if (pressed) 2.dp else 4.dp, RoundedCornerShape(14.dp), clip = false, ambientColor = Color(0x66000000), spotColor = Color(0x80000000))
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(14.dp))
            .background(CmGreenBrush, RoundedCornerShape(14.dp))
            .border(1.dp, CmGreenBorder, RoundedCornerShape(14.dp))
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
            fontSize = if (large) 22.sp else 18.sp,
            fontWeight = if (large) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1
        )
    }
}
@Composable
private fun EvalBarPill(whiteShare: Float, flipped: Boolean, modifier: Modifier = Modifier) {
    val animatedShare by animateFloatAsState(
        whiteShare.coerceIn(0.03f, 0.97f),
        tween(350),
        label = "evalBarShare"
    )
    // White's portion sits on White's home side: at the top when the
    // board is flipped (Black perspective, as in the reference), at the
    // bottom otherwise. Full board height, flush left of the squares.
    val topShare = if (flipped) animatedShare else 1f - animatedShare
    val topColor = if (flipped) Color(0xFFF1F1F1) else Color(0xFF4C4847)
    val bottomColor = if (flipped) Color(0xFF4C4847) else Color(0xFFF1F1F1)
    Column(modifier = modifier.background(Color(0xFF4C4847))) {
        Box(Modifier.fillMaxWidth().weight(topShare).background(topColor))
        Box(Modifier.fillMaxWidth().weight(1f - topShare).background(bottomColor))
    }
}

@Composable
private fun BulbGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.05f)
            cubicTo(w * 0.79f, h * 0.05f, w * 0.93f, h * 0.27f, w * 0.89f, h * 0.47f)
            cubicTo(w * 0.86f, h * 0.62f, w * 0.73f, h * 0.67f, w * 0.67f, h * 0.77f)
            lineTo(w * 0.33f, h * 0.77f)
            cubicTo(w * 0.27f, h * 0.67f, w * 0.14f, h * 0.62f, w * 0.11f, h * 0.47f)
            cubicTo(w * 0.07f, h * 0.27f, w * 0.21f, h * 0.05f, w * 0.5f, h * 0.05f)
            close()
        }
        drawPath(path, color)
        drawRect(color, Offset(w * 0.40f, h * 0.80f), Size(w * 0.20f, h * 0.07f))
        drawRect(color, Offset(w * 0.43f, h * 0.89f), Size(w * 0.14f, h * 0.06f))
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
        drawPath(
            path = Path().apply {
                moveTo(w * 0.16f, h * 0.34f)
                cubicTo(w * 0.27f, h * 0.30f, w * 0.38f, h * 0.32f, w * 0.45f, h * 0.38f)
                moveTo(w * 0.16f, h * 0.52f)
                cubicTo(w * 0.27f, h * 0.48f, w * 0.38f, h * 0.50f, w * 0.45f, h * 0.56f)
                moveTo(w * 0.84f, h * 0.34f)
                cubicTo(w * 0.73f, h * 0.30f, w * 0.62f, h * 0.32f, w * 0.55f, h * 0.38f)
                moveTo(w * 0.84f, h * 0.52f)
                cubicTo(w * 0.73f, h * 0.48f, w * 0.62f, h * 0.50f, w * 0.55f, h * 0.56f)
            },
            color = spineColor,
            style = Stroke(width = w * 0.05f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun ReviewBottomBar(
    tab: ReviewTab,
    onExplain: () -> Unit,
    onBest: () -> Unit,
    onSkills: () -> Unit,
    canNext: Boolean,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ReviewBottomTab(
            label = "Explain",
            selected = tab == ReviewTab.EXPLAIN,
            onClick = onExplain,
            modifier = Modifier.weight(0.72f)
        ) { contentColor ->
            BulbGlyph(color = contentColor, modifier = Modifier.size(33.dp))
        }
        ReviewBottomTab(
            label = "Best",
            selected = tab == ReviewTab.BEST,
            onClick = onBest,
            modifier = Modifier.weight(0.72f)
        ) { contentColor ->
            SearchStarGlyph(color = contentColor, modifier = Modifier.size(33.dp))
        }
        ReviewBottomTab(
            label = "Skills",
            selected = tab == ReviewTab.SKILLS,
            onClick = onSkills,
            modifier = Modifier.weight(0.72f)
        ) { contentColor ->
            Icon(
                Icons.Filled.Star,
                contentDescription = "Skills",
                tint = contentColor,
                modifier = Modifier.size(32.dp)
            )
        }
        GreenCtaButton(
            text = "Next",
            onClick = onNext,
            enabled = canNext,
            modifier = Modifier.weight(1.65f).height(54.dp)
        )
    }
}

@Composable
private fun ReviewBottomTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val contentColor by animateColorAsState(
        if (selected) Color(0xFF969592) else Color(0xFF8F8C88),
        tween(180),
        label = "reviewTabColor"
    )
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(contentColor)
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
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
        Text("Scan preset", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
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
            Text("Auto-analyze position")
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
        Text("Board", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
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
            Button(
                onClick = onShowSummary,
                enabled = state.summaryText.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Review summary")
            }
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
            text = "Native Kotlin app · Stockfish sf_19 runs on-device. Move labels appear in the Moves tab after a scan.",
            fontSize = 13.sp, lineHeight = 17.sp,
            color = CmMuted
        )
    }
}

private fun classificationSymbol(label: String?): String? = when (label) {
    "Brilliant" -> "!!"
    "Great" -> "!"
    "Best" -> "★"
    "Excellent" -> "!"
    "Good" -> "✓"
    "Book" -> "📖"
    "Inaccuracy" -> "?!"
    "Mistake" -> "?"
    "Miss" -> "✕"
    "Blunder" -> "??"
    else -> null
}
private fun evalWhiteShare(analysis: PositionAnalysis?): Float {
    if (analysis != null) {
        val mate = analysis.mateWhite
        if (mate != null && mate != 0) return if (mate > 0) 0.97f else 0.03f
        val cp = analysis.evalWhiteCp
        if (cp != null) {
            val share = 1.0 / (1.0 + Math.pow(10.0, -cp / 400.0))
            return (0.04 + share * 0.92).toFloat()
        }
    }
    return 0.5f
}

private fun evalChipText(analysis: PositionAnalysis?): String = when {
    analysis == null -> "—"
    analysis.mateWhite != null && analysis.mateWhite != 0 ->
        if (analysis.mateWhite > 0) "M${analysis.mateWhite}" else "-M${-analysis.mateWhite}"
    analysis.evalWhiteCp != null -> String.format(Locale.US, "%+.2f", analysis.evalWhiteCp / 100.0)
    else -> "—"
}

private fun bestHeadline(state: ChessUiState, ply: Int): String {
    val analysis = state.analyses[ply] ?: return "Best move"
    val san = analysis.bestSan?.takeIf { it.isNotBlank() } ?: return "Best move"
    return "Best move is $san"
}

private fun bestBody(state: ChessUiState, ply: Int): String {
    val analysis = state.analyses[ply]
        ?: return "Analysing this position with Stockfish\u2026"
    val line = analysis.pvSan?.take(5)?.joinToString(" ")
    return if (!line.isNullOrBlank()) {
        "Engine line: $line"
    } else {
        "Evaluation ${evalChipText(analysis)}."
    }
}

private fun coachHeadline(game: LoadedGame, state: ChessUiState, ply: Int): String {
    if (ply <= 0) return "Starting position"
    val san = game.sans.getOrNull(ply - 1) ?: return "Move $ply"
    val label = state.moveLabels[ply - 1]
    return when (label?.label) {
        "Brilliant" -> "$san is brilliant!!"
        "Great" -> "$san is a great move"
        "Best" -> "$san is the best move"
        "Excellent" -> "$san is an excellent move"
        "Good" -> "$san is a good move"
        "Inaccuracy" -> "$san is an inaccuracy"
        "Book" -> if (OpeningBook.isLastBookMove(game.sans.take(ply))) {
            "$san is the last book move"
        } else {
            "$san is a book move"
        }
        "Mistake" -> "$san is a mistake"
        "Miss" -> "$san misses the tactic"
        "Blunder" -> "$san is a blunder"
        else -> "$san played"
    }
}
private fun coachBody(game: LoadedGame, state: ChessUiState, ply: Int): String {
    if (ply <= 0) {
        val startAnalysis = state.analyses[0]
        val line = startAnalysis?.pvSan?.take(4)?.joinToString(" ")
        return when {
            startAnalysis == null -> "Open Explain and tap Analyze game to scan this game with Stockfish."
            !line.isNullOrBlank() -> "Engine line: $line"
            else -> "Evaluation ${evalChipText(startAnalysis)}."
        }
    }
    val label = state.moveLabels[ply - 1]
    val before = state.analyses[ply - 1]
    val bestSan = before?.bestSan
    val san = game.sans.getOrNull(ply - 1).orEmpty()
    return when (label?.label) {
        "Book" -> OpeningBook.commentary(game.sans.take(ply)) ?: "A well-known opening move."
        "Brilliant", "Great", "Best" -> {
            val line = before?.pvSan?.take(4)?.joinToString(" ")
            if (!line.isNullOrBlank()) {
                if (label.label == "Brilliant") "Stockfish loves it. Line: $line"
                else "Stockfish's top choice. Line: $line"
            } else {
                "Stockfish ranks $san as its top choice."
            }
        }
        "Mistake", "Miss", "Blunder" -> {
            val bestText = if (!bestSan.isNullOrBlank()) "Best was $bestSan. " else ""
            if (label.label == "Miss") {
                "${bestText}(${label.cpLoss} cp lost) — the tactic is missed."
            } else {
                "${bestText}(${label.cpLoss} cp lost)"
            }
        }
        "Excellent", "Good", "Inaccuracy" -> {
            val bestText = if (!bestSan.isNullOrBlank()) "Best was $bestSan. " else ""
            "${bestText}(${label.cpLoss} cp lost)"
        }
        else -> if (!bestSan.isNullOrBlank()) {
            "Best was $bestSan. Open Explain to scan the full game."
        } else {
            "Not analysed yet. Open Explain and tap Analyze game."
        }
    }
}

@Composable
private fun CoachAvatar(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = minOf(size.width / 120f, size.height / 210f)
        val ox = (size.width - 120f * s) / 2f
        val oy = (size.height - 210f * s) / 2f
        fun x(u: Float) = ox + u * s
        fun y(v: Float) = oy + v * s
        val skin = Color(0xFF96684A)
        val skinShadow = Color(0xFF7C4E30)
        val dark = Color(0xFF1E130C)
        drawRoundRect(
            color = skinShadow,
            topLeft = Offset(x(46f), y(128f)),
            size = Size(28f * s, 36f * s),
            cornerRadius = CornerRadius(7f * s, 7f * s)
        )
        val sweater = Path().apply {
            moveTo(x(2f), y(210f))
            cubicTo(x(8f), y(176f), x(26f), y(164f), x(44f), y(158f))
            cubicTo(x(52f), y(164f), x(56f), y(170f), x(60f), y(176f))
            cubicTo(x(64f), y(170f), x(68f), y(164f), x(76f), y(158f))
            cubicTo(x(94f), y(164f), x(112f), y(176f), x(118f), y(210f))
            close()
        }
        drawPath(sweater, Color(0xFF5F6FAE))
        val shirt = Path().apply {
            moveTo(x(46f), y(158f))
            lineTo(x(74f), y(158f))
            lineTo(x(60f), y(180f))
            close()
        }
        drawPath(shirt, Color(0xFFF4F4F2))
        drawCircle(skin, 9f * s, Offset(x(22f), y(92f)))
        drawCircle(skin, 9f * s, Offset(x(98f), y(92f)))
        drawOval(skinShadow, Offset(x(21f) - 3.4f * s, y(92f) - 5f * s), Size(6.8f * s, 10f * s))
        drawOval(skinShadow, Offset(x(99f) - 3.4f * s, y(92f) - 5f * s), Size(6.8f * s, 10f * s))
        val face = Path().apply {
            moveTo(x(60f), y(30f))
            cubicTo(x(86f), y(30f), x(100f), y(54f), x(100f), y(80f))
            cubicTo(x(100f), y(104f), x(92f), y(128f), x(76f), y(138f))
            cubicTo(x(66f), y(144f), x(54f), y(144f), x(44f), y(138f))
            cubicTo(x(28f), y(128f), x(20f), y(104f), x(20f), y(80f))
            cubicTo(x(20f), y(54f), x(34f), y(30f), x(60f), y(30f))
            close()
        }
        drawPath(face, skin)
        val hair = Path().apply {
            moveTo(x(20f), y(84f))
            cubicTo(x(18f), y(38f), x(36f), y(14f), x(60f), y(14f))
            cubicTo(x(84f), y(14f), x(102f), y(38f), x(100f), y(84f))
            cubicTo(x(99f), y(66f), x(96f), y(54f), x(88f), y(46f))
            cubicTo(x(80f), y(38f), x(70f), y(34f), x(60f), y(36f))
            cubicTo(x(50f), y(34f), x(40f), y(38f), x(32f), y(46f))
            cubicTo(x(24f), y(54f), x(21f), y(66f), x(20f), y(84f))
            close()
        }
        drawPath(hair, Color(0xFF1A1410))
        val brows = Path().apply {
            moveTo(x(36f), y(70f))
            quadraticBezierTo(x(47f), y(65f), x(58f), y(69f))
            moveTo(x(62f), y(69f))
            quadraticBezierTo(x(73f), y(65f), x(84f), y(70f))
        }
        drawPath(brows, dark, style = Stroke(width = 6.5f * s, cap = StrokeCap.Round))
        val eyeL = Path().apply {
            moveTo(x(38f), y(84f))
            quadraticBezierTo(x(47f), y(76f), x(56f), y(84f))
            quadraticBezierTo(x(47f), y(90.5f), x(38f), y(84f))
            close()
        }
        val eyeR = Path().apply {
            moveTo(x(64f), y(84f))
            quadraticBezierTo(x(73f), y(76f), x(82f), y(84f))
            quadraticBezierTo(x(73f), y(90.5f), x(64f), y(84f))
            close()
        }
        drawPath(eyeL, Color.White)
        drawPath(eyeR, Color.White)
        val lids = Path().apply {
            moveTo(x(38f), y(84f))
            quadraticBezierTo(x(47f), y(76f), x(56f), y(84f))
            moveTo(x(64f), y(84f))
            quadraticBezierTo(x(73f), y(76f), x(82f), y(84f))
        }
        drawPath(lids, dark, style = Stroke(width = 2.2f * s, cap = StrokeCap.Round))
        drawCircle(Color(0xFF241407), 4.2f * s, Offset(x(49.5f), y(84f)))
        drawCircle(Color(0xFF241407), 4.2f * s, Offset(x(75.5f), y(84f)))
        drawCircle(Color.White, 1.1f * s, Offset(x(51f), y(82.4f)))
        drawCircle(Color.White, 1.1f * s, Offset(x(77f), y(82.4f)))
        val nose = Path().apply {
            moveTo(x(60f), y(90f))
            lineTo(x(56f), y(102f))
            quadraticBezierTo(x(60f), y(107f), x(64f), y(102f))
        }
        drawPath(nose, Color(0xFF7A4C2A), style = Stroke(width = 2.2f * s, cap = StrokeCap.Round))
        drawOval(Color(0xFF633C22), Offset(x(55f) - 3f * s, y(103.5f) - 2f * s), Size(6f * s, 4f * s))
        drawOval(Color(0xFF633C22), Offset(x(65f) - 3f * s, y(103.5f) - 2f * s), Size(6f * s, 4f * s))
        val smile = Path().apply {
            moveTo(x(40f), y(118f))
            quadraticBezierTo(x(60f), y(134f), x(80f), y(118f))
            quadraticBezierTo(x(60f), y(126f), x(40f), y(118f))
            close()
        }
        drawPath(smile, Color.White)
        val smileLine = Path().apply {
            moveTo(x(40f), y(118f))
            quadraticBezierTo(x(60f), y(134f), x(80f), y(118f))
            moveTo(x(40f), y(118f))
            quadraticBezierTo(x(37.5f), y(113f), x(37.5f), y(109f))
            moveTo(x(80f), y(118f))
            quadraticBezierTo(x(82.5f), y(113f), x(82.5f), y(109f))
        }
        drawPath(smileLine, Color(0xFF4E3018), style = Stroke(width = 2.4f * s, cap = StrokeCap.Round))
        val chinShadow = Path().apply {
            moveTo(x(50f), y(146f))
            quadraticBezierTo(x(60f), y(152f), x(70f), y(146f))
            lineTo(x(70f), y(156f))
            quadraticBezierTo(x(60f), y(160f), x(50f), y(156f))
            close()
        }
        drawPath(chinShadow, Color.Black.copy(alpha = 0.16f))
        val collarL = Path().apply {
            moveTo(x(38f), y(154f))
            lineTo(x(58f), y(162f))
            lineTo(x(49f), y(186f))
            lineTo(x(34f), y(166f))
            close()
        }
        val collarR = Path().apply {
            moveTo(x(82f), y(154f))
            lineTo(x(62f), y(162f))
            lineTo(x(71f), y(186f))
            lineTo(x(86f), y(166f))
            close()
        }
        drawPath(collarL, Color(0xFFF4F4F2))
        drawPath(collarR, Color(0xFFF4F4F2))
    }
}

@Composable
private fun CoachBubble(
    headline: String,
    body: String,
    badgeSymbol: String?,
    badgeColor: Color,
    badgeIsBook: Boolean = false,
    evalText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(modifier = Modifier.width(30.dp).height(92.dp)) {
            CoachAvatar(
                modifier = Modifier
                    .width(56.dp)
                    .height(98.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-10).dp, y = 6.dp)
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFFFFFF),
                modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp)
            ) {
                AnimatedContent(
                    targetState = headline to body,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "coachText"
                ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (badgeSymbol != null) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (badgeIsBook) {
                                    BookGlyph(color = Color.White, modifier = Modifier.size(15.dp))
                                } else {
                                    Text(
                                        text = badgeSymbol,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Text(
                            text = headline,
                            modifier = Modifier.weight(1f),
                            color = Color(0xFF191919),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFF0F0F0))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = evalText,
                                color = Color(0xFF191919),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = body,
                        color = Color(0xFF33302B),
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-5).dp, y = 12.dp)
                    .size(13.dp)
                    .rotate(45f)
                    .background(Color(0xFFFFFFFF))
            )
        }
    }
}
@Composable
private fun MoveStrip(game: LoadedGame, state: ChessUiState, onSelect: (Int) -> Unit) {
    val listState = rememberLazyListState()
    val currentItem = (state.displayIndex - 1).coerceIn(0, maxOf(0, game.moves.size - 1))

    LaunchedEffect(state.displayIndex) {
        if (game.moves.isNotEmpty() && !listState.isScrollInProgress) {
            if (state.isScanning) {
                listState.scrollToItem(currentItem, -24)
            } else {
                listState.animateScrollToItem(currentItem, -24)
            }
        }
    }

    // Reference strip: opponent book moves carry a small tan book badge,
    // the current move sits in a dark chip, distant moves fade out.
    val userIsBlack = state.flipped
    Row(
        modifier = Modifier.fillMaxWidth().height(40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StripChevron(text = "‹", enabled = state.displayIndex > 0) { onSelect(state.displayIndex - 1) }
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    val fade = if (selected) 1f else (1f - minOf(0.55f, distance * 0.16f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (prefix.isNotBlank()) {
                            Text(
                                text = prefix.trim(),
                                color = CmText.copy(alpha = fade),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        if (showBook) {
                            Box(
                                modifier = Modifier
                                    .size(21.dp)
                                    .clip(CircleShape)
                                    .background(CmBookTan),
                                contentAlignment = Alignment.Center
                            ) {
                                BookGlyph(color = Color.White, modifier = Modifier.size(12.dp))
                            }
                            Spacer(Modifier.width(5.dp))
                        }
                        val chipColor by animateColorAsState(
                            if (selected) CmTrack else Color.Transparent,
                            label = "moveStripChip"
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = chipColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .clickable { onSelect(ply) }
                            ) {
                                Text(
                                    text = game.sans[index],
                                    color = if (selected) Color.White else CmText.copy(alpha = fade),
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (selected) {
                                Box(
                                    Modifier
                                        .padding(top = 1.dp)
                                        .width(26.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFFC9C4BC))
                                )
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
                    .width(26.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CmBackground)))
            )
        }
        StripChevron(text = "›", enabled = state.displayIndex < game.moves.size) { onSelect(state.displayIndex + 1) }
    }
}

@Composable
private fun ChevronGlyph(left: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            if (left) {
                moveTo(w * 0.62f, h * 0.12f)
                lineTo(w * 0.26f, h * 0.5f)
                lineTo(w * 0.62f, h * 0.88f)
            } else {
                moveTo(w * 0.38f, h * 0.12f)
                lineTo(w * 0.74f, h * 0.5f)
                lineTo(w * 0.38f, h * 0.88f)
            }
        }
        drawPath(p, color, style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
    }
}

@Composable
private fun StripChevron(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        ChevronGlyph(
            left = text == "‹",
            color = CmMuted.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(32.dp)
        )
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

@Composable
private fun PlayerColumn(name: String, isWhite: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = name,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isWhite) Color(0xFFF2F2F2) else Color(0xFF37474F))
                .border(3.dp, if (isWhite) Color(0xFF86C94C) else Color.Black, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(1).uppercase(),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isWhite) Color(0xFF263238) else Color.White
            )
        }
    }
}

@Composable
private fun AccuracyBox(text: String, isWhite: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isWhite) Color(0xFFF1F1F1) else Color(0xFF4C4847))
            .padding(vertical = 12.dp),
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
    symbol: String,
    internalLabel: String,
    whiteCount: Int,
    blackCount: Int,
    onClick: (() -> Unit)? = null
) {
    val color = labelColor(internalLabel, false)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayName,
            modifier = Modifier.width(104.dp),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = "$whiteCount",
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                maxLines = 1
            )
        }
        Text(
            text = "$blackCount",
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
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
    modifier: Modifier = Modifier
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
            i to cp.coerceIn(-600, 600)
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
        fun yFor(cp: Int): Float = midY - (cp / 600f) * (h / 2f * 0.9f)
        for (k in 0 until points.size - 1) {
            val (i1, c1) = points[k]
            val (i2, c2) = points[k + 1]
            drawLine(lineColor, Offset(xFor(i1), yFor(c1)), Offset(xFor(i2), yFor(c2)), strokeWidth = 3f)
        }
        points.forEach { (i, cp) ->
            drawCircle(lineColor, radius = 4f, center = Offset(xFor(i), yFor(cp)))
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
    onCloseReview: () -> Unit,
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
        Triple("Brilliant", "!!", "Brilliant"),
        Triple("Great", "!", "Great"),
        Triple("Best", "★", "Best"),
        Triple("Excellent", "!", "Excellent"),
        Triple("Good", "✓", "Good"),
        Triple("Book", "📖", "Book"),
        Triple("Inaccuracy", "?!", "Inaccuracy"),
        Triple("Mistake", "?", "Mistake"),
        Triple("Miss", "✕", "Miss"),
        Triple("Blunder", "??", "Blunder")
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
        "${moveNumberLabel(game, index)} ${game.sans[index]} \u2022 ${label.label} (${label.cpLoss} cp lost)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onCloseReview,
                
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back to review", tint = CmMuted)
            }
            Text(
                text = "Game Review",
                color = CmText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onFlip,
                
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Flip board", tint = CmText)
            }
            IconButton(
                onClick = onEngine,
                
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "Engine settings", tint = CmText)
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                CoachAvatar(modifier = Modifier.width(90.dp).height(99.dp))
                Box(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFFFFFFF))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = coachSummarySentence(state),
                            color = Color(0xFF2B2723),
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = (-6).dp)
                            .size(15.dp)
                            .rotate(45f)
                            .background(Color(0xFFFFFFFF))
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF1F1F1))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(Color(0xFF4C4847))
                )
                EvalGraph(
                    game = game,
                    analyses = state.analyses,
                    currentIndex = state.displayIndex,
                    onSelect = onSelectPly,
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Players",
                    modifier = Modifier.width(86.dp),
                    color = CmText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                PlayerColumn(name = whiteName, isWhite = true, modifier = Modifier.weight(1f))
                PlayerColumn(name = blackName, isWhite = false, modifier = Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Accuracy",
                    modifier = Modifier.width(86.dp),
                    color = CmText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                AccuracyBox(
                    text = accuracyForColor(game, state, isWhite = true),
                    isWhite = true,
                    modifier = Modifier.weight(1f)
                )
                AccuracyBox(
                    text = accuracyForColor(game, state, isWhite = false),
                    isWhite = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CmBorder)
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                classRows.forEach { (displayName, symbol, internalLabel) ->
                    val (whiteCount, blackCount) = counts[internalLabel] ?: (0 to 0)
                    val firstPly = state.moveLabels.entries
                        .filter { it.value.label == internalLabel }
                        .minByOrNull { it.key }
                        ?.let { it.key + 1 }
                    SummaryClassRow(
                        displayName = displayName,
                        symbol = symbol,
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
                    Text("⌄", fontSize = 22.sp, color = CmMuted, modifier = Modifier.graphicsLayer { rotationZ = avgCpChevronRot })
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
                            modifier = Modifier.width(104.dp),
                            color = CmText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = averageCpLoss(game, state, isWhite = true)?.toString() ?: "—",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = CmText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(Modifier.size(34.dp))
                        Text(
                            text = averageCpLoss(game, state, isWhite = false)?.toString() ?: "—",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = CmText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CmBorder)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Game Rating",
                    modifier = Modifier.width(104.dp),
                    color = CmText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                AccuracyBox(
                    text = gameRatingForColor(game, state, isWhite = true),
                    isWhite = true,
                    modifier = Modifier.weight(1f)
                )
                AccuracyBox(
                    text = gameRatingForColor(game, state, isWhite = false),
                    isWhite = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Advanced Stats",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 8.dp),
                    textAlign = TextAlign.Center,
                    color = CmText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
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
                                .height(44.dp)
                                .clickable { openStat = if (openStat == label) null else label },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.width(104.dp),
                                color = CmText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CmAccent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box(
                                modifier = Modifier.width(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = CmMuted,
                                    modifier = Modifier.size(22.dp)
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
                                    .padding(start = 104.dp, end = 8.dp, bottom = 6.dp),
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
                    modifier = Modifier.weight(1f).height(58.dp),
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
                        val symbol = classificationSymbol(label.label) ?: "•"
                        val chipColor = labelColor(label.label, false)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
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
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(chipColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = symbol,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${moveNumberLabel(game, index)} ${game.sans[index]} • ${label.label}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${label.cpLoss} cp lost",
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
            large = true,
            modifier = Modifier.fillMaxWidth().height(64.dp)
        )
    }
}
private data class PieceSlide(val dxSquares: Float, val dySquares: Float, val knight: Boolean)

/**
 * Work out where each newly arrived piece slid from by diffing the
 * previous and current occupancy (Chessground-style cosmetic diff):
 * exact piece matches first, then pawn-to-promotion matches.
 */
private fun computePieceSlides(
    previous: Map<Int, Piece>,
    current: Map<Int, Piece>,
    flipped: Boolean
): Map<Int, PieceSlide> {
    if (previous.isEmpty() || previous == current) return emptyMap()
    val result = mutableMapOf<Int, PieceSlide>()
    val usedSources = mutableSetOf<Int>()
    for ((dest, piece) in current) {
        if (previous[dest] == piece) continue
        var source = previous.keys.firstOrNull { sq ->
            sq != dest && sq !in usedSources && previous[sq] == piece && current[sq] != piece
        }
        if (source == null && piece.type != PieceType.PAWN) {
            source = previous.keys.firstOrNull { sq ->
                val prevPiece = previous[sq]
                sq != dest && sq !in usedSources && prevPiece?.type == PieceType.PAWN &&
                    prevPiece.color == piece.color && current[sq] != prevPiece
            }
        }
        if (source != null) {
            usedSources += source
            result[dest] = PieceSlide(
                dxSquares = (colForSquare(source, flipped) - colForSquare(dest, flipped)).toFloat(),
                dySquares = (rowForSquare(source, flipped) - rowForSquare(dest, flipped)).toFloat(),
                knight = piece.type == PieceType.KNIGHT
            )
        }
    }
    return result
}

@Composable
private fun BoardOptionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)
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

@Composable
private fun Board(
    position: Position,
    flipped: Boolean,
    selectedSquare: Int,
    lastMove: Move?,
    bestMove: Move?,
    badgeSymbol: String? = null,
    badgeColor: Color = Color(0xFF43A047),
    badgeIsBook: Boolean = false,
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

    // Play the move sound once per played move. During scan previews the
    // caller passes soundEnabled = false, which also keeps the board quiet.
    var lastSoundedMove by remember { mutableStateOf<Move?>(null) }
    LaunchedEffect(lastMove, position) {
        val move = lastMove
        if (move != null && move != lastSoundedMove) {
            lastSoundedMove = move
            if (soundEnabled) {
                val san = lastMoveSan.orEmpty()
                val movedPiece = position.pieceAt(move.to)
                val isCastle = movedPiece?.type == PieceType.KING &&
                    kotlin.math.abs(fileOf(move.to) - fileOf(move.from)) == 2
                val givesCheck = position.isInCheck(position.turn)
                val kind = when {
                    move.promotion != null || san.contains("=") -> BoardSoundPlayer.Kind.PROMOTE
                    givesCheck -> BoardSoundPlayer.Kind.CHECK
                    isCastle || san.startsWith("O-O") -> BoardSoundPlayer.Kind.CASTLE
                    san.contains("x") -> BoardSoundPlayer.Kind.CAPTURE
                    else -> BoardSoundPlayer.Kind.MOVE
                }
                soundPlayer.play(kind)
            }
        }
    }

    // Sliding piece animation: diff the previous occupancy against the new
    // one so the moved piece glides from its origin square (castling and
    // promotion included) instead of popping in place.
    val currentPieces = remember(position) {
        position.board.mapIndexedNotNull { square, piece -> piece?.let { square to it } }.toMap()
    }
    var previousPieces by remember { mutableStateOf<Map<Int, Piece>>(emptyMap()) }
    val pieceSlides = remember(position, animateMoves, flipped) {
        if (animateMoves) {
            computePieceSlides(previousPieces, currentPieces, flipped)
        } else {
            emptyMap()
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
                                        .background(Color(0xA6C9A86A))
                                )
                            } else if (lastMove != null && (square == lastMove.from || square == lastMove.to)) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Color(0x8CC9A86A))
                                )
                            }
                            if (displayCol == 0) {
                                Text(
                                    text = "${rank + 1}",
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 3.dp, top = 2.dp),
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
                                        .padding(end = 3.dp, bottom = 2.dp),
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
                                            .background(Color(0x66000000))
                                    )
                                } else {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .padding(2.dp)
                                            .border(3.dp, Color(0xAA000000), RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                            val pieceScale = remember(square) { Animatable(1f) }
                            val badgeScale = remember(square) { Animatable(1f) }
                            val slide = pieceSlides[square]
                            val slideProgress = remember(square) { Animatable(1f) }
                            LaunchedEffect(slide) {
                                if (slide != null) {
                                    slideProgress.snapTo(0f)
                                    slideProgress.animateTo(
                                        1f,
                                        tween(if (slide.knight) 240 else 190, easing = FastOutSlowInEasing)
                                    )
                                } else {
                                    slideProgress.snapTo(1f)
                                }
                            }
                            LaunchedEffect(piece, slide) {
                                if (piece != null && slide == null) {
                                    pieceScale.snapTo(0.8f)
                                    pieceScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f))
                                } else {
                                    pieceScale.snapTo(1f)
                                }
                            }
                            LaunchedEffect(badgeSymbol, lastMove) {
                                if (badgeSymbol != null && lastMove != null && square == lastMove.to) {
                                    badgeScale.snapTo(0.35f)
                                    badgeScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
                                }
                            }
                            if (piece != null) {
                                Image(
                                    painter = painterResource(pieceDrawableRes(piece)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(squareDp * 0.045f)
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = pieceScale.value
                                            scaleY = pieceScale.value
                                            if (slide != null) {
                                                val remaining = 1f - slideProgress.value
                                                val squarePx = with(density) { squareDp.toPx() }
                                                translationX = slide.dxSquares * squarePx * remaining
                                                translationY = slide.dySquares * squarePx * remaining
                                            }
                                        }
                                )
                            }
                            if (badgeSymbol != null && lastMove != null && square == lastMove.to) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = squareDp * 0.20f, y = (-squareDp * 0.20f))
                                        .size(squareDp * 0.50f)
                                        .clip(CircleShape)
                                        .background(badgeColor)
                                        .border(1.5.dp, Color.White, CircleShape)
                                        .graphicsLayer { scaleX = badgeScale.value; scaleY = badgeScale.value },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (badgeIsBook) {
                                        BookGlyph(color = Color.White, modifier = Modifier.size(squareDp * 0.27f))
                                    } else {
                                        Text(
                                            text = badgeSymbol,
                                            color = Color.White,
                                            fontSize = with(density) { (squareDp.toPx() * 0.24f).toSp() },
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (bestMove != null && showArrows) {
            val arrowProgress = remember(bestMove, flipped) { Animatable(0f) }
            LaunchedEffect(bestMove, flipped) {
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
                val from = center(bestMove.from)
                val to = center(bestMove.to)
                val delta = to - from
                val length = delta.getDistance()
                if (length > 0f) {
                    val unit = Offset(delta.x / length, delta.y / length)
                    val perp = Offset(-unit.y, unit.x)
                    val progress = arrowProgress.value.coerceIn(0f, 1f)
                    val tip = Offset(from.x + delta.x * progress, from.y + delta.y * progress)
                    val headScale = progress.coerceAtLeast(0.15f)
                    val headLength = squareSize * 0.44f * headScale
                    val headWidth = squareSize * 0.36f * headScale
                    val headBase = Offset(tip.x - unit.x * headLength, tip.y - unit.y * headLength)
                    val arrowColor = BestMoveGreen.copy(alpha = 0.88f)
                    drawLine(
                        color = arrowColor,
                        start = from,
                        end = headBase,
                        strokeWidth = squareSize * 0.15f,
                        cap = StrokeCap.Round
                    )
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
    }
}

@Composable
private fun AnalysisPanel(state: ChessUiState) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CmSurface,
        contentColor = CmText,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Stockfish", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
            Text(
                text = state.currentEvalText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CmAccent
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
        MovePlyCell(
            san = game.sans[ply - 1],
            moveLabel = state.moveLabels[ply - 1],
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
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Chess.com-style neutral cells: dark row, coloured classification dot,
    // white move text; the current move sits on a raised grey cell.
    val animatedColor by animateColorAsState(
        if (selected) CmTrack else Color(0xFF2B2825),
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
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun labelColor(label: String?, selected: Boolean): Color {
    if (selected) return CmAccent
    // Colours measured from the reference screens; identical to the
    // chess.com tokens documented in ALL-CHESS docs/CHESSCOM_REFERENCE.md
    // (Brilliant #26C2A3, Great #749BBF, Book #D5A47D, Inaccuracy #F7C631,
    // Mistake #FFA459, Miss #FF7769, Blunder #FA412D, Good #95B776).
    return when (label) {
        "Brilliant" -> Color(0xFF26C2A3)
        "Great" -> Color(0xFF749BBF)
        "Best" -> Color(0xFF79B64C)
        "Excellent" -> Color(0xFF81B64C)
        "Good" -> Color(0xFF95B776)
        "Book" -> Color(0xFFD5A47D)
        "Inaccuracy" -> Color(0xFFF7C631)
        "Mistake" -> Color(0xFFFFA459)
        "Miss" -> Color(0xFFFF7769)
        "Blunder" -> Color(0xFFFA412D)
        else -> CmTrack
    }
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
