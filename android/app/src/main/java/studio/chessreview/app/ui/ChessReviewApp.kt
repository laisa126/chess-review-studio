package studio.chessreview.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import studio.chessreview.app.chess.Color as ChessColor

private val BoardLight = Color(0xFFEBECD0)
private val BoardDark = Color(0xFF739552)
private val SelectedGold = Color(0xFFFFD54F)
private val LastMoveTint = Color(0xFFFFF59D)
private val BestMoveGreen = Color(0xFF43A047)

@Composable
fun ChessReviewApp(viewModel: ChessViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(AnalysisTab.MOVES) }
    val clipboard = LocalClipboardManager.current

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importUri(uri)
    }

    // Following a scan is easier in the move list, which auto-scrolls to the
    // position being scanned. Jump there as soon as a scan starts.
    LaunchedEffect(state.isScanning) {
        if (state.isScanning) selectedTab = AnalysisTab.MOVES
    }

    // The screen is NOT one long scroll anymore. Only the tab content below
    // the controls scrolls; the header, analysis strip, board and navigation
    // stay pinned while you review or while Stockfish scans the game.
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Board is width-driven in portrait; the height cap keeps short
        // landscape screens usable without scrolling the pinned chrome away.
        val boardSize = minOf(maxWidth - 24.dp, maxHeight * 0.52f)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "♞ Chess Review Studio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            ImportMenu(
                onPaste = { showPasteDialog = true },
                onOpenFile = {
                    fileLauncher.launch(arrayOf("text/plain", "text/x-pgn", "application/x-chess-pgn", "*/*"))
                },
                onSample = { viewModel.loadSample() }
            )
        }

        if (state.gameLabels.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(state.gameLabels) { index, label ->
                    val selected = index == state.gameIndex
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { viewModel.selectGame(index) }
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val game = state.game
        if (game == null) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Import a PGN to start reviewing a game.")
            }
        } else {
            val displayIndex = state.displayIndex.coerceIn(0, game.moves.size)
            val position = game.positions[displayIndex]
            val analysis = state.analyses[displayIndex]
            val bestMove = analysis?.bestMove?.let { Move.parseUci(it) }
            val lastMove = if (displayIndex > 0) game.moves[displayIndex - 1] else null

            AnalysisStatusStrip(
                state = state,
                gameTitle = game.title,
                displayIndex = displayIndex,
                totalMoves = game.moves.size,
                turnText = if (position.turn == ChessColor.WHITE) "White" else "Black",
                statusText = statusText(position),
                onStop = { viewModel.stopAnalysis() }
            )

            // Pinned board: the eval bar stretches to exactly the board height.
            Row(
                modifier = Modifier.height(boardSize),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EvalBar(
                    evalWhiteCp = analysis?.evalWhiteCp,
                    mateWhite = analysis?.mateWhite,
                    modifier = Modifier.width(16.dp).fillMaxHeight()
                )
                Board(
                    position = position,
                    flipped = state.flipped,
                    selectedSquare = state.selectedSquare,
                    lastMove = lastMove,
                    bestMove = bestMove,
                    onSquare = { viewModel.selectSquare(it) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            NavigationControls(
                canGoBack = displayIndex > 0,
                canGoForward = displayIndex < game.moves.size,
                onStart = { viewModel.goToStart() },
                onBack = { viewModel.goBack() },
                onForward = { viewModel.goForward() },
                onEnd = { viewModel.goToEnd() },
                onFlip = { viewModel.toggleFlip() }
            )

            if (state.selectedSquare >= 0) {
                Text(
                    text = "Selected ${squareName(state.selectedSquare)} — tap a highlighted square to move.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnalysisTabs(
                selected = selectedTab,
                onSelect = { selectedTab = it },
                isScanning = state.isScanning
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    AnalysisTab.MOVES -> MoveList(
                        game = game,
                        state = state,
                        onSelect = { viewModel.goTo(it) }
                    )

                    AnalysisTab.ENGINE -> EngineTabContent(
                        state = state,
                        onPreset = { viewModel.setPreset(it) },
                        onAutoAnalyze = { viewModel.setAutoAnalyze(it) },
                        onAnalyzeGame = { viewModel.analyzeGame() },
                        onAnalyzeCurrent = { viewModel.analyzeCurrent() },
                        onStop = { viewModel.stopAnalysis() }
                    )

                    AnalysisTab.GAME -> GameTabContent(
                        state = state,
                        onCopyPgn = {
                            val pgn = PgnParser.toPgn(
                                PgnGame(game.headers, game.startPosition, game.moves, game.sans, game.result)
                            )
                            clipboard.setText(AnnotatedString(pgn))
                            viewModel.setMessage("PGN copied to clipboard.")
                        }
                    )
                }
            }
        }
    }
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste PGN") },
            text = {
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    label = { Text("PGN from Chess.com, Lichess, or a file") },
                    placeholder = { Text("1. e4 e5 2. Nf3 …") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 280.dp),
                    minLines = 6,
                    maxLines = 12
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.importText(pasteText, "pasted PGN")
                        pasteText = ""
                        showPasteDialog = false
                    },
                    enabled = pasteText.isNotBlank()
                ) { Text("Load game") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatusCard(engineStatus: String, message: String, scanProgress: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(engineStatus, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            if (scanProgress.isNotBlank()) {
                Text(scanProgress, style = MaterialTheme.typography.bodyMedium)
            }
            if (message.isNotBlank()) {
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private enum class AnalysisTab(val label: String) {
    MOVES("Moves"),
    ENGINE("Engine"),
    GAME("Game")
}

@Composable
private fun ImportMenu(onPaste: () -> Unit, onOpenFile: () -> Unit, onSample: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text("Import ▾") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Paste PGN") }, onClick = { expanded = false; onPaste() })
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
    gameTitle: String,
    displayIndex: Int,
    totalMoves: Int,
    turnText: String,
    statusText: String,
    onStop: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = gameTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.currentEvalText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        Text(
                            text = "Best ${state.currentBestText}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Move $displayIndex/$totalMoves",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    val meta = engineMetaText(state)
                    Text(
                        text = if (meta.isNotBlank()) meta else "$turnText to move • $statusText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (state.isScanning || state.isSearching) {
                    OutlinedButton(
                        onClick = onStop,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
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
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = state.scanProgressText.ifBlank { "Scanning…" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (state.isSearching) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AnalysisTabs(selected: AnalysisTab, onSelect: (AnalysisTab) -> Unit, isScanning: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        AnalysisTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Button(
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text(
                    text = if (tab == AnalysisTab.ENGINE && isScanning) "Engine ●" else tab.label,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EngineTabContent(
    state: ChessUiState,
    onPreset: (AnalysisPreset) -> Unit,
    onAutoAnalyze: (Boolean) -> Unit,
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
        Text("Scan preset", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisPreset.entries.forEach { preset ->
                val selected = preset == state.preset
                Button(
                    onClick = { onPreset(preset) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(preset.label)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto-analyze position")
            Switch(checked = state.autoAnalyze, onCheckedChange = onAutoAnalyze)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onAnalyzeGame,
                enabled = !state.isScanning,
                modifier = Modifier.weight(1.25f)
            ) {
                Text(if (state.isScanning) "Scanning…" else "Analyze game")
            }
            OutlinedButton(
                onClick = onAnalyzeCurrent,
                enabled = !state.isScanning,
                modifier = Modifier.weight(1f)
            ) { Text("This position") }
            OutlinedButton(
                onClick = onStop,
                enabled = state.isScanning || state.isSearching,
                modifier = Modifier.weight(0.85f)
            ) { Text("Stop") }
        }
        AnalysisPanel(state = state)
        Text(
            text = "Tip: while a scan runs, the board, evaluation, best move, move counter, navigation and Stop stay pinned above. The Moves tab follows the scan automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GameTabContent(state: ChessUiState, onCopyPgn: () -> Unit) {
    val game = state.game ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Review summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (state.summaryText.isNotBlank()) {
                    Text(state.summaryText, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        text = "No scan summary yet. Open the Engine tab and tap \u201cAnalyze game\u201d to classify every move with native Stockfish.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Game", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(game.title, style = MaterialTheme.typography.bodyMedium)
                Text("Result ${game.result} • ${game.moves.size} moves", style = MaterialTheme.typography.bodyMedium)
                Text("Move ${state.displayIndex}/${game.moves.size}", style = MaterialTheme.typography.bodyMedium)
            }
        }
        OutlinedButton(onClick = onCopyPgn, modifier = Modifier.fillMaxWidth()) {
            Text("Copy PGN")
        }
        Text(
            text = "Native Kotlin app · Stockfish sf_19 runs on-device (no WebView). Move labels appear in the Moves tab after a scan.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EvalBar(evalWhiteCp: Int?, mateWhite: Int?, modifier: Modifier = Modifier) {
    val rawFraction = when {
        mateWhite != null && mateWhite > 0 -> 1f
        mateWhite != null && mateWhite < 0 -> 0f
        evalWhiteCp == null -> 0.5f
        else -> (0.5 + (evalWhiteCp.coerceIn(-1200, 1200) / 2400.0)).toFloat()
    }
    val fraction = rawFraction.coerceIn(0.02f, 0.98f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF242424))
    ) {
        Box(
            Modifier
                .weight(1f - fraction)
                .fillMaxWidth()
                .background(Color(0xFF242424))
        )
        Box(
            Modifier
                .weight(fraction)
                .fillMaxWidth()
                .background(Color(0xFFF7F7F7))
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

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(2.dp, Color(0xFF263238), RoundedCornerShape(10.dp))
            .background(BoardDark)
    ) {
        val squareDp = maxWidth / 8
        val density = LocalDensity.current
        val pieceFontSize = with(density) { (squareDp.toPx() * 0.60f).toSp() }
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
                        val background = when {
                            square == selectedSquare -> SelectedGold
                            lastMove != null && (square == lastMove.from || square == lastMove.to) -> LastMoveTint
                            isLight -> BoardLight
                            else -> BoardDark
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(background)
                                .clickable { onSquare(square) }
                        ) {
                            if (square == kingInCheckSquare) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Color(0x55FF0000))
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
                            if (piece != null) {
                                Text(
                                    text = pieceGlyph(piece),
                                    modifier = Modifier.align(Alignment.Center),
                                    fontSize = pieceFontSize,
                                    lineHeight = pieceFontSize,
                                    color = if (piece.color == ChessColor.WHITE) Color(0xFFFFF8E1) else Color(0xFF111111),
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(
                                        shadow = Shadow(
                                            color = if (piece.color == ChessColor.WHITE) Color.Black else Color.White,
                                            offset = Offset(1.5f, 1.5f),
                                            blurRadius = 2.5f
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (bestMove != null) {
            Canvas(Modifier.fillMaxSize()) {
                val squareSize = size.width / 8f
                fun center(square: Int): Offset {
                    val row = rowForSquare(square, flipped)
                    val col = colForSquare(square, flipped)
                    return Offset((col + 0.5f) * squareSize, (row + 0.5f) * squareSize)
                }
                val from = center(bestMove.from)
                val to = center(bestMove.to)
                drawLine(
                    color = BestMoveGreen,
                    start = from,
                    end = to,
                    strokeWidth = squareSize * 0.14f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = BestMoveGreen,
                    radius = squareSize * 0.20f,
                    center = to
                )
            }
        }
    }
}

@Composable
private fun NavigationControls(
    canGoBack: Boolean,
    canGoForward: Boolean,
    onStart: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onEnd: () -> Unit,
    onFlip: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        TextButton(onClick = onStart, enabled = canGoBack, modifier = Modifier.weight(1f)) { Text("|<") }
        TextButton(onClick = onBack, enabled = canGoBack, modifier = Modifier.weight(1f)) { Text("<") }
        TextButton(onClick = onForward, enabled = canGoForward, modifier = Modifier.weight(1f)) { Text(">") }
        TextButton(onClick = onEnd, enabled = canGoForward, modifier = Modifier.weight(1f)) { Text(">|") }
        OutlinedButton(onClick = onFlip, modifier = Modifier.weight(1.15f)) { Text("Flip") }
    }
}

@Composable
private fun AnalysisPanel(state: ChessUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Stockfish", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = state.currentEvalText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Best: ${state.currentBestText}", style = MaterialTheme.typography.bodyMedium)
            if (state.currentPvText.isNotBlank()) {
                Text(state.currentPvText, style = MaterialTheme.typography.bodyMedium)
            }
            val engineMeta = engineMetaText(state)
            if (engineMeta.isNotBlank()) {
                Text(engineMeta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = labelColor(moveLabel?.label, selected),
        modifier = modifier.clickable { onClick() }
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
@Composable
private fun labelColor(label: String?, selected: Boolean): Color {
    if (selected) return MaterialTheme.colorScheme.primary
    return when (label) {
        "Best" -> Color(0xFF43A047)
        "Excellent" -> Color(0xFF26A69A)
        "Good" -> Color(0xFF5C6BC0)
        "Inaccuracy" -> Color(0xFFC0A062)
        "Mistake" -> Color(0xFFEF6C00)
        "Blunder" -> Color(0xFFE53935)
        else -> MaterialTheme.colorScheme.surfaceVariant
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

private fun pieceGlyph(piece: Piece): String = when (piece.type) {
    PieceType.KING -> "♚"
    PieceType.QUEEN -> "♛"
    PieceType.ROOK -> "♜"
    PieceType.BISHOP -> "♝"
    PieceType.KNIGHT -> "♞"
    PieceType.PAWN -> "♟"
}
