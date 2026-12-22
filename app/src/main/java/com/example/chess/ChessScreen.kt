package com.example.chess

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.chat.AnimatedStickerView
import com.example.chat.StickerDownloadManager
import com.example.chat.StickerPackCatalog
import com.example.chat.StickerPackPickerPanel
import com.example.ui.components.AiryCard
import com.example.ui.components.SoftPillBadge
import com.example.util.TapSoundManager

private val CHESS_QUICK_EMOJIS = listOf(
    "😂" to "Cười xỉu",
    "😎" to "Đỉnh cao",
    "😏" to "Khịa nhẹ",
    "😈" to "Dính bẫy rồi",
    "🔥" to "Cháy quá",
    "🤔" to "Nghĩ kỹ đi",
    "😭" to "Tha cho mình",
    "👏" to "Nước hay!"
)

@Composable
fun ChessScreen(viewModel: ChessViewModel) {
    val context = LocalContext.current
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val state = ui.boardState
    var chessRoomInput by remember { mutableStateOf("") }
    var showEmotePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        StickerDownloadManager.ensureInitialized(context)
    }

    val lightSq = if (ui.useEmeraldTheme) Color(0xFFEEEED2) else Color(0xFFF0D9B5)
    val darkSq = if (ui.useEmeraldTheme) Color(0xFF769656) else Color(0xFFB58863)
    val selectedColor = Color(0xFFF6F669).copy(alpha = 0.85f)
    val lastMoveColor = Color(0xFFBACA2B).copy(alpha = 0.65f)
    val hintColor = Color(0xFF38BDF8).copy(alpha = 0.72f)
    val checkColor = Color(0xFFEF4444).copy(alpha = 0.75f)

    val whiteMat = state.capturedByWhite.sumOf { it.type.value / 100 }
    val blackMat = state.capturedByBlack.sumOf { it.type.value / 100 }
    val matDiff = whiteMat - blackMat

    val inCheckColor = if (ChessEngine.isInCheck(state, state.turn)) state.turn else null
    val checkedKingSq = inCheckColor?.let { ChessEngine.findKing(state, it) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cờ Vua Giải Trí",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Thư giãn sau giờ ôn thi • Chơi offline & AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SoftPillBadge(
                    text = when {
                        ui.isBotThinking -> "Máy đang nghĩ..."
                        state.turn == PieceColor.WHITE -> "Lượt Trắng"
                        else -> "Lượt Đen"
                    },
                    containerColor = if (state.turn == PieceColor.WHITE) Color(0xFFE0EBFF) else Color(0xFF1E293B),
                    contentColor = if (state.turn == PieceColor.WHITE) Color(0xFF1D4ED8) else Color.White,
                    icon = if (ui.isBotThinking) Icons.Rounded.SmartToy else null
                )
            }

            // Mode selector (Offline Bot / AI Coach / 2 Players / Online)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ChessMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = ui.mode == mode,
                        onClick = { viewModel.setMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, ChessMode.entries.size),
                        modifier = Modifier.testTag("chess_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = when (mode) {
                                ChessMode.OFFLINE_BOT -> "Máy"
                                ChessMode.AI_COACH -> "AI"
                                ChessMode.LOCAL_PVP -> "2 Người"
                                ChessMode.ONLINE_FRIENDS -> "Online"
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            if (ui.mode == ChessMode.ONLINE_FRIENDS) {
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val room = ui.onlineRoom
                        if (room == null) {
                            if (!ui.onlineNotice.isNullOrBlank()) {
                                Text(ui.onlineNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { viewModel.createOnlineRoom() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Tạo phòng")
                                }
                                OutlinedTextField(
                                    value = chessRoomInput,
                                    onValueChange = { chessRoomInput = it.uppercase() },
                                    placeholder = { Text("Mã phòng") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = { viewModel.joinOnlineRoom(chessRoomInput) },
                                    enabled = chessRoomInput.trim().length >= 4,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Vào")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Phòng Cờ Vua ${room.roomCode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (room.status == "WAITING") "Đang chờ bạn bè tham gia..."
                                        else "Bạn cầm quân ${if (ui.playerColor == PieceColor.WHITE) "Trắng" else "Đen"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.leaveOnlineRoom() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Rời phòng")
                                }
                            }
                        }
                    }
                }
            } else if (ui.mode != ChessMode.LOCAL_PVP) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChessDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = ui.difficulty == diff,
                            onClick = { viewModel.setDifficulty(diff) },
                            label = { Text(diff.label) },
                            modifier = Modifier.testTag("chess_diff_${diff.name.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = ui.playerColor == PieceColor.WHITE,
                        onClick = { viewModel.setPlayerColor(PieceColor.WHITE) },
                        label = { Text("Cầm Trắng") }
                    )
                    FilterChip(
                        selected = ui.playerColor == PieceColor.BLACK,
                        onClick = { viewModel.setPlayerColor(PieceColor.BLACK) },
                        label = { Text("Cầm Đen") }
                    )
                }
            }

            // Opponent Captured Pieces Bar
            CapturedStrip(
                label = if (ui.isFlipped) "Trắng" else "Đen",
                pieces = if (ui.isFlipped) state.capturedByWhite else state.capturedByBlack,
                advantage = if (ui.isFlipped) (if (matDiff > 0) "+$matDiff" else null) else (if (matDiff < 0) "+${-matDiff}" else null)
            )

            // Floating Opponent / AI Emote & Taunt Banner
            AnimatedVisibility(
                visible = ui.opponentEmote != null,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                ui.opponentEmote?.let { emote ->
                    ChessEmoteToastCard(emote = emote, alignEnd = false)
                }
            }

            // 8x8 Interactive Chess Board
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(3.dp, if (ui.useEmeraldTheme) Color(0xFF4A6633) else Color(0xFF78350F)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    for (displayRow in 0..7) {
                        val row = if (ui.isFlipped) 7 - displayRow else displayRow
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (displayCol in 0..7) {
                                val col = if (ui.isFlipped) 7 - displayCol else displayCol
                                val sq = Square(row, col)
                                val piece = ChessEngine.pieceAt(state, sq)
                                val isLight = (row + col) % 2 == 0
                                val isSelected = ui.selectedSquare == sq
                                val isLastFrom = state.lastMove?.from == sq
                                val isLastTo = state.lastMove?.to == sq
                                val isHint = ui.hintMove?.from == sq || ui.hintMove?.to == sq
                                val isCheckedKing = checkedKingSq == sq
                                val legalHere = ui.legalMovesForSelected.firstOrNull { it.to == sq }

                                val bg = when {
                                    isCheckedKing -> checkColor
                                    isSelected -> selectedColor
                                    isHint -> hintColor
                                    isLastFrom || isLastTo -> lastMoveColor
                                    isLight -> lightSq
                                    else -> darkSq
                                }

                                val coordColor = if (isLight) darkSq else lightSq

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(bg)
                                        .clickable { viewModel.onSquareTap(sq) }
                                        .testTag("chess_sq_${row}_${col}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Rank coordinate on left column
                                    if (displayCol == 0) {
                                        Text(
                                            text = "${8 - row}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = coordColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(start = 2.dp, top = 1.dp)
                                        )
                                    }
                                    // File coordinate on bottom row
                                    if (displayRow == 7) {
                                        Text(
                                            text = "${'a' + col}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = coordColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 2.dp, bottom = 1.dp)
                                        )
                                    }

                                    // Legal move indicator (dot for empty square, ring for capture)
                                    if (legalHere != null) {
                                        if (piece == null && !legalHere.isEnPassant) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.26f))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize(0.88f)
                                                    .clip(CircleShape)
                                                    .border(4.dp, Color.Black.copy(alpha = 0.30f), CircleShape)
                                            )
                                        }
                                    }

                                    if (piece != null) {
                                        ChessPieceIcon(
                                            piece = piece,
                                            modifier = Modifier.fillMaxSize(0.86f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Player Emote Banner
            AnimatedVisibility(
                visible = ui.playerEmote != null,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                ui.playerEmote?.let { emote ->
                    ChessEmoteToastCard(emote = emote, alignEnd = true)
                }
            }

            // Player Captured Pieces Bar
            CapturedStrip(
                label = if (ui.isFlipped) "Đen" else "Trắng",
                pieces = if (ui.isFlipped) state.capturedByBlack else state.capturedByWhite,
                advantage = if (ui.isFlipped) (if (matDiff < 0) "+${-matDiff}" else null) else (if (matDiff > 0) "+$matDiff" else null)
            )

            // AI Hint / Tactical Coach Card
            if (ui.aiHintText != null || ui.isLoadingAiHint) {
                AiryCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (ui.isLoadingAiHint) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("AI đang phân tích thế cờ...", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = ui.aiHintText.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Action Buttons Row (Undo, Hint, Sticker/Emote)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = viewModel::undoMove,
                    enabled = ui.undoStack.isNotEmpty() && !ui.isBotThinking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("chess_undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Đi lại", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Đi lại", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = viewModel::requestHint,
                    enabled = ui.status == GameStatus.IN_PROGRESS && !ui.isBotThinking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("chess_hint_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Gợi ý", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Gợi ý", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        showEmotePicker = !showEmotePicker
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("chess_emote_button")
                ) {
                    Icon(Icons.Rounded.EmojiEmotions, contentDescription = "Sticker biểu cảm", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sticker", maxLines = 1)
                }
            }

            // Expandable Chess Emoji & Animated Sticker Pack Panel
            AnimatedVisibility(
                visible = showEmotePicker,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CHESS_QUICK_EMOJIS.forEach { (emoji, label) ->
                            OutlinedButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    viewModel.sendChessQuickEmoji(emoji, label)
                                    showEmotePicker = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("$emoji $label", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    StickerPackPickerPanel(
                        initialPackId = "chess_taunt",
                        onSelectSticker = { sticker ->
                            viewModel.sendChessSticker(sticker)
                            showEmotePicker = false
                        },
                        onClose = { showEmotePicker = false }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = viewModel::toggleFlipBoard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.FlipCameraAndroid, contentDescription = "Lật bàn", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lật bàn", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = viewModel::toggleBoardTheme,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = "Đổi màu bàn", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (ui.useEmeraldTheme) "Bàn gỗ" else "Bàn xanh", maxLines = 1)
                }
                Button(
                    onClick = viewModel::newGame,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("chess_new_game_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Ván mới", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ván mới", maxLines = 1)
                }
            }

            // Move History Log
            if (state.moveHistory.isNotEmpty()) {
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Lịch sử nước đi (${state.moveHistory.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.moveHistory.chunked(2).forEachIndexed { idx, pair ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${pair.joinToString(" ")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    // Pawn Promotion Picker Dialog
    if (ui.pendingPromotion.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPromotion,
            title = { Text("Phong cấp quân Tốt", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ui.pendingPromotion.forEach { move ->
                        val type = move.promotion ?: PieceType.QUEEN
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.choosePromotion(move) }
                                .padding(8.dp)
                        ) {
                            ChessPieceIcon(
                                piece = ChessPiece(type, state.turn),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(type.viName, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Checkmate / Stalemate Result Dialog
    if (ui.status != GameStatus.IN_PROGRESS) {
        val (title, subtitle) = when (ui.status) {
            GameStatus.WHITE_WINS -> "Trắng chiếu hết!" to "Chúc mừng quân Trắng giành chiến thắng."
            GameStatus.BLACK_WINS -> "Đen chiếu hết!" to "Quân Đen đã giành chiến thắng ván này."
            GameStatus.STALEMATE -> "Hòa cờ (Hết nước đi)" to "Không bên nào bị chiếu nhưng hết nước hợp lệ."
            GameStatus.DRAW_MATERIAL -> "Hòa cờ (Thiếu lực lượng)" to "Không đủ quân để chiếu hết."
            GameStatus.IN_PROGRESS -> "" to ""
        }
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(40.dp)
                )
            },
            title = { Text(title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
            text = { Text(subtitle, textAlign = TextAlign.Center) },
            confirmButton = {
                Button(onClick = viewModel::newGame) { Text("Chơi ván mới") }
            },
            dismissButton = {
                FilledTonalButton(onClick = viewModel::undoMove) { Text("Xem / Đi lại") }
            }
        )
    }
}

@Composable
private fun CapturedStrip(
    label: String,
    pieces: List<ChessPiece>,
    advantage: String?
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth().height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quân $label bắt:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pieces.sortedByDescending { it.type.value }.forEach { p ->
                    ChessPieceIcon(piece = p, modifier = Modifier.size(22.dp))
                }
            }
            if (!advantage.isNullOrBlank()) {
                SoftPillBadge(
                    text = advantage,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
private fun ChessEmoteToastCard(
    emote: ChessEmoteBubble,
    alignEnd: Boolean
) {
    val sticker = remember(emote.stickerId) {
        if (emote.stickerId.isNotBlank()) StickerPackCatalog.findById(emote.stickerId) else null
    }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (emote.isOpponent) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.primaryContainer,
            shadowElevation = 4.dp,
            border = BorderStroke(
                1.dp,
                if (emote.isOpponent) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (sticker != null) {
                    AnimatedStickerView(
                        sticker = sticker,
                        modifier = Modifier.size(48.dp),
                        allowRemoteFallback = false
                    )
                } else {
                    Text(emote.emoji, fontSize = 32.sp)
                }
                Column(modifier = Modifier.widthIn(max = 220.dp)) {
                    Text(
                        text = emote.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (emote.isOpponent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    if (emote.tauntText.isNotBlank()) {
                        Text(
                            text = emote.tauntText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (emote.isOpponent) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

