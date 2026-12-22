package com.example.chess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chat.StickerItem
import com.example.chat.StickerPackCatalog
import com.example.data.AiTutorRepository
import com.example.data.FriendshipRecord
import com.example.data.OnlineGameRoom
import com.example.data.OnlineGameType
import com.example.data.SocialRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChessEmoteBubble(
    val id: String,
    val senderName: String,
    val isOpponent: Boolean,
    val emoji: String,
    val label: String,
    val stickerId: String = "",
    val packId: String = "",
    val tauntText: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class ChessUiState(
    val boardState: BoardState = ChessEngine.initialBoard(),
    val status: GameStatus = GameStatus.IN_PROGRESS,
    val mode: ChessMode = ChessMode.OFFLINE_BOT,
    val difficulty: ChessDifficulty = ChessDifficulty.MEDIUM,
    val playerColor: PieceColor = PieceColor.WHITE,
    val isFlipped: Boolean = false,
    val useEmeraldTheme: Boolean = false,
    val selectedSquare: Square? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotion: List<ChessMove> = emptyList(),
    val isBotThinking: Boolean = false,
    val hintMove: ChessMove? = null,
    val aiHintText: String? = null,
    val isLoadingAiHint: Boolean = false,
    val undoStack: List<BoardState> = emptyList(),
    val onlineRoom: OnlineGameRoom? = null,
    val onlineNotice: String? = null,
    val moveLog: List<String> = emptyList(),
    val playerEmote: ChessEmoteBubble? = null,
    val opponentEmote: ChessEmoteBubble? = null
)

class ChessViewModel(
    private val aiRepository: AiTutorRepository = AiTutorRepository(),
    private val socialRepository: SocialRepository? = null,
    val currentUserId: String? = null,
    val myDisplayName: String = "Bạn",
    val isGuest: Boolean = true
) : ViewModel() {

    private val _ui = MutableStateFlow(ChessUiState())
    val ui: StateFlow<ChessUiState> = _ui.asStateFlow()

    private var roomJob: Job? = null
    private var playerEmoteClearJob: Job? = null
    private var opponentEmoteClearJob: Job? = null
    private var lastSeenRemoteEmoteId: String? = null

    fun setMode(mode: ChessMode) {
        if (mode != ChessMode.ONLINE_FRIENDS && _ui.value.onlineRoom != null) {
            leaveOnlineRoom()
        }
        _ui.update {
            ChessUiState(
                mode = mode,
                difficulty = it.difficulty,
                playerColor = it.playerColor,
                isFlipped = it.playerColor == PieceColor.BLACK,
                useEmeraldTheme = it.useEmeraldTheme
            )
        }
        maybeTriggerBotMove()
    }

    fun setDifficulty(difficulty: ChessDifficulty) {
        _ui.update { it.copy(difficulty = difficulty) }
    }

    fun setPlayerColor(color: PieceColor) {
        if (_ui.value.mode == ChessMode.ONLINE_FRIENDS) return
        _ui.update {
            ChessUiState(
                mode = it.mode,
                difficulty = it.difficulty,
                playerColor = color,
                isFlipped = color == PieceColor.BLACK,
                useEmeraldTheme = it.useEmeraldTheme
            )
        }
        maybeTriggerBotMove()
    }

    fun toggleFlipBoard() {
        _ui.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun toggleBoardTheme() {
        _ui.update { it.copy(useEmeraldTheme = !it.useEmeraldTheme) }
    }

    fun newGame() {
        val cur = _ui.value
        val room = cur.onlineRoom
        if (cur.mode == ChessMode.ONLINE_FRIENDS && room != null && room.hostUid == currentUserId) {
            viewModelScope.launch {
                socialRepository?.startGameRoom(room.roomCode, mapOf("moves" to emptyList<String>()))
            }
            return
        }
        _ui.update {
            ChessUiState(
                mode = it.mode,
                difficulty = it.difficulty,
                playerColor = it.playerColor,
                isFlipped = it.playerColor == PieceColor.BLACK,
                useEmeraldTheme = it.useEmeraldTheme
            )
        }
        maybeTriggerBotMove()
    }

    fun undoMove() {
        val cur = _ui.value
        if (cur.mode == ChessMode.ONLINE_FRIENDS || cur.isBotThinking || cur.undoStack.isEmpty()) return
        val stepsToPop = if (cur.mode != ChessMode.LOCAL_PVP && cur.undoStack.size >= 2 && cur.boardState.turn == cur.playerColor) 2 else 1
        val targetIndex = (cur.undoStack.size - stepsToPop).coerceAtLeast(0)
        val restored = cur.undoStack[targetIndex]
        _ui.update {
            it.copy(
                boardState = restored,
                status = ChessEngine.gameStatus(restored),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = emptyList(),
                hintMove = null,
                aiHintText = null,
                undoStack = cur.undoStack.take(targetIndex)
            )
        }
    }

    fun dismissPromotion() {
        _ui.update { it.copy(pendingPromotion = emptyList()) }
    }

    fun choosePromotion(move: ChessMove) {
        _ui.update { it.copy(pendingPromotion = emptyList()) }
        commitMove(move)
    }

    fun onSquareTap(sq: Square) {
        val cur = _ui.value
        if (cur.status != GameStatus.IN_PROGRESS || cur.isBotThinking) return
        if (cur.mode == ChessMode.ONLINE_FRIENDS) {
            val room = cur.onlineRoom ?: return
            if (room.status != "PLAYING") return
            if (cur.boardState.turn != cur.playerColor) return
        } else if (cur.mode != ChessMode.LOCAL_PVP && cur.boardState.turn != cur.playerColor) {
            return
        }

        val sel = cur.selectedSquare
        if (sel != null) {
            val matching = cur.legalMovesForSelected.filter { it.to == sq }
            if (matching.isNotEmpty()) {
                if (matching.size > 1 && matching.any { it.promotion != null }) {
                    _ui.update { it.copy(pendingPromotion = matching) }
                } else {
                    commitMove(matching.first())
                }
                return
            }
        }

        val piece = ChessEngine.pieceAt(cur.boardState, sq)
        if (piece != null && piece.color == cur.boardState.turn) {
            val moves = ChessEngine.legalMovesFrom(cur.boardState, sq)
            _ui.update {
                it.copy(
                    selectedSquare = sq,
                    legalMovesForSelected = moves
                )
            }
        } else {
            _ui.update {
                it.copy(
                    selectedSquare = null,
                    legalMovesForSelected = emptyList()
                )
            }
        }
    }

    private fun commitMove(move: ChessMove) {
        val cur = _ui.value
        val next = ChessEngine.applyMove(cur.boardState, move)
        val status = ChessEngine.gameStatus(next)
        val encodedMove = "${move.from.row},${move.from.col},${move.to.row},${move.to.col},${move.promotion?.name.orEmpty()}"
        val updatedLog = cur.moveLog + encodedMove
        _ui.update {
            it.copy(
                boardState = next,
                status = status,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                aiHintText = null,
                undoStack = it.undoStack + cur.boardState,
                moveLog = updatedLog
            )
        }
        val room = cur.onlineRoom
        if (cur.mode == ChessMode.ONLINE_FRIENDS && room != null && socialRepository != null) {
            viewModelScope.launch {
                socialRepository.updateMatchState(
                    roomCode = room.roomCode,
                    matchState = mapOf("moves" to updatedLog),
                    status = if (status == GameStatus.IN_PROGRESS) "PLAYING" else "FINISHED"
                )
            }
        } else {
            maybeTriggerBotMove()
        }
    }

    fun createOnlineRoom(inviteFriend: FriendshipRecord? = null) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) {
            _ui.update { it.copy(onlineNotice = "Vui lòng đăng nhập Google để chơi Cờ Vua Online.") }
            return
        }
        viewModelScope.launch {
            val res = socialRepository.createGameRoom(
                hostUid = currentUserId,
                hostName = myDisplayName,
                gameType = OnlineGameType.CHESS,
                teamSize = 1,
                initialMatchState = mapOf("moves" to emptyList<String>())
            )
            res.onSuccess { room ->
                subscribeToOnlineRoom(room)
                if (inviteFriend != null) {
                    socialRepository.inviteFriendToGame(
                        myUid = currentUserId,
                        myName = myDisplayName,
                        friendUid = inviteFriend.friendUid,
                        roomCode = room.roomCode,
                        gameType = OnlineGameType.CHESS,
                        teamSize = 1
                    )
                    _ui.update { it.copy(onlineNotice = "Đã tạo phòng ${room.roomCode} và mời ${inviteFriend.friendName}!") }
                } else {
                    _ui.update { it.copy(onlineNotice = "Đã tạo phòng Cờ Vua ${room.roomCode}.") }
                }
            }.onFailure { err ->
                _ui.update { it.copy(onlineNotice = err.message ?: "Không tạo được phòng.") }
            }
        }
    }

    fun joinOnlineRoom(roomCode: String) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) {
            _ui.update { it.copy(onlineNotice = "Vui lòng đăng nhập Google để vào phòng.") }
            return
        }
        viewModelScope.launch {
            socialRepository.joinGameRoom(roomCode, currentUserId, myDisplayName)
                .onSuccess { room -> subscribeToOnlineRoom(room) }
                .onFailure { err -> _ui.update { it.copy(onlineNotice = err.message ?: "Không vào được phòng.") } }
        }
    }

    fun leaveOnlineRoom() {
        val room = _ui.value.onlineRoom
        roomJob?.cancel()
        roomJob = null
        _ui.update { it.copy(onlineRoom = null, onlineNotice = null) }
        if (room != null && socialRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                socialRepository.closeOrLeaveRoom(room.roomCode, currentUserId, room.hostUid == currentUserId)
            }
        }
    }

    private fun subscribeToOnlineRoom(initialRoom: OnlineGameRoom) {
        roomJob?.cancel()
        val myColor = if (initialRoom.blueTeamUids.contains(currentUserId)) PieceColor.WHITE else PieceColor.BLACK
        _ui.update {
            ChessUiState(
                mode = ChessMode.ONLINE_FRIENDS,
                difficulty = it.difficulty,
                playerColor = myColor,
                isFlipped = myColor == PieceColor.BLACK,
                useEmeraldTheme = it.useEmeraldTheme,
                onlineRoom = initialRoom,
                onlineNotice = "Phòng ${initialRoom.roomCode}"
            )
        }
        val repo = socialRepository ?: return
        roomJob = viewModelScope.launch {
            repo.observeGameRoom(initialRoom.roomCode).collect { room ->
                if (room == null) {
                    _ui.update { it.copy(onlineRoom = null, onlineNotice = "Phòng đã đóng.") }
                    return@collect
                }
                val color = if (room.blueTeamUids.contains(currentUserId)) PieceColor.WHITE else PieceColor.BLACK
                val remoteMoves = (room.matchState["moves"] as? List<*>).orEmpty().mapNotNull { it as? String }
                val remoteEmote = room.matchState["lastEmote"] as? Map<*, *>
                if (remoteEmote != null) {
                    val emoteId = remoteEmote["id"] as? String
                    val senderUid = remoteEmote["senderUid"] as? String
                    if (!emoteId.isNullOrBlank() && emoteId != lastSeenRemoteEmoteId && senderUid != currentUserId) {
                        lastSeenRemoteEmoteId = emoteId
                        val bubble = ChessEmoteBubble(
                            id = emoteId,
                            senderName = (remoteEmote["senderName"] as? String).orEmpty().ifBlank { "Đối thủ" },
                            isOpponent = true,
                            emoji = (remoteEmote["emoji"] as? String).orEmpty().ifBlank { "😎" },
                            label = (remoteEmote["label"] as? String).orEmpty(),
                            stickerId = (remoteEmote["stickerId"] as? String).orEmpty(),
                            packId = (remoteEmote["packId"] as? String).orEmpty(),
                            tauntText = (remoteEmote["label"] as? String).orEmpty()
                        )
                        showOpponentEmote(bubble)
                    }
                }
                val replayed = replayMoves(remoteMoves)
                _ui.update { cur ->
                    if (cur.moveLog == remoteMoves && cur.onlineRoom?.status == room.status && cur.onlineRoom?.participantUids == room.participantUids) {
                        cur.copy(onlineRoom = room, playerColor = color)
                    } else {
                        cur.copy(
                            boardState = replayed,
                            status = ChessEngine.gameStatus(replayed),
                            playerColor = color,
                            isFlipped = color == PieceColor.BLACK,
                            selectedSquare = null,
                            legalMovesForSelected = emptyList(),
                            onlineRoom = room,
                            moveLog = remoteMoves
                        )
                    }
                }
            }
        }
    }

    private fun replayMoves(encodedList: List<String>): BoardState {
        var state = ChessEngine.initialBoard()
        encodedList.forEach { raw ->
            val parts = raw.split(",")
            if (parts.size >= 4) {
                val fr = parts[0].toIntOrNull() ?: return@forEach
                val fc = parts[1].toIntOrNull() ?: return@forEach
                val tr = parts[2].toIntOrNull() ?: return@forEach
                val tc = parts[3].toIntOrNull() ?: return@forEach
                val promo = parts.getOrNull(4)?.takeIf { it.isNotBlank() }?.let { pName ->
                    PieceType.entries.firstOrNull { it.name == pName }
                }
                val move = ChessEngine.legalMovesFrom(state, Square(fr, fc))
                    .firstOrNull { it.to.row == tr && it.to.col == tc && it.promotion == promo }
                if (move != null) {
                    state = ChessEngine.applyMove(state, move)
                }
            }
        }
        return state
    }

    private fun maybeTriggerBotMove() {
        val cur = _ui.value
        if (cur.status != GameStatus.IN_PROGRESS) return
        if (cur.mode == ChessMode.LOCAL_PVP || cur.mode == ChessMode.ONLINE_FRIENDS) return
        if (cur.boardState.turn == cur.playerColor) return

        _ui.update { it.copy(isBotThinking = true) }
        val snapshot = cur.boardState
        val diff = cur.difficulty

        viewModelScope.launch {
            val start = System.currentTimeMillis()
            val best = withContext(Dispatchers.Default) {
                ChessEngine.findBestMove(snapshot, diff)
            }
            val elapsed = System.currentTimeMillis() - start
            val waitMs = (420L - elapsed).coerceAtLeast(0L)
            if (waitMs > 0) delay(waitMs)

            if (best != null) {
                val capturedPiece = ChessEngine.pieceAt(snapshot, best.to) != null || best.isEnPassant
                val after = ChessEngine.applyMove(snapshot, best)
                val nextStatus = ChessEngine.gameStatus(after)
                val gaveCheck = ChessEngine.isInCheck(after, after.turn)
                _ui.update {
                    it.copy(
                        boardState = after,
                        status = nextStatus,
                        isBotThinking = false,
                        selectedSquare = null,
                        legalMovesForSelected = emptyList(),
                        undoStack = it.undoStack + snapshot
                    )
                }
                when {
                    nextStatus == GameStatus.WHITE_WINS || nextStatus == GameStatus.BLACK_WINS -> {
                        triggerAiTaunt(StickerPackCatalog.aiReactionForWin())
                    }
                    gaveCheck -> {
                        triggerAiTaunt(StickerPackCatalog.aiReactionForCheck())
                    }
                    capturedPiece -> {
                        triggerAiTaunt(StickerPackCatalog.aiReactionForCapture())
                    }
                }
            } else {
                _ui.update { it.copy(isBotThinking = false) }
            }
        }
    }

    fun sendChessSticker(sticker: StickerItem) {
        val emoteId = "em_${System.currentTimeMillis()}_${(0..999).random()}"
        val bubble = ChessEmoteBubble(
            id = emoteId,
            senderName = myDisplayName.ifBlank { "Bạn" },
            isOpponent = false,
            emoji = sticker.fallbackEmoji,
            label = sticker.label,
            stickerId = sticker.id,
            packId = sticker.packId,
            tauntText = sticker.label
        )
        showPlayerEmote(bubble)
        broadcastOrAiReactToEmote(bubble)
    }

    fun sendChessQuickEmoji(emoji: String, label: String = "") {
        val emoteId = "em_${System.currentTimeMillis()}_${(0..999).random()}"
        val bubble = ChessEmoteBubble(
            id = emoteId,
            senderName = myDisplayName.ifBlank { "Bạn" },
            isOpponent = false,
            emoji = emoji,
            label = label,
            tauntText = label
        )
        showPlayerEmote(bubble)
        broadcastOrAiReactToEmote(bubble)
    }

    private fun showPlayerEmote(bubble: ChessEmoteBubble) {
        playerEmoteClearJob?.cancel()
        _ui.update { it.copy(playerEmote = bubble) }
        playerEmoteClearJob = viewModelScope.launch {
            delay(3_600L)
            _ui.update { cur -> if (cur.playerEmote?.id == bubble.id) cur.copy(playerEmote = null) else cur }
        }
    }

    private fun showOpponentEmote(bubble: ChessEmoteBubble) {
        opponentEmoteClearJob?.cancel()
        _ui.update { it.copy(opponentEmote = bubble) }
        opponentEmoteClearJob = viewModelScope.launch {
            delay(4_200L)
            _ui.update { cur -> if (cur.opponentEmote?.id == bubble.id) cur.copy(opponentEmote = null) else cur }
        }
    }

    private fun broadcastOrAiReactToEmote(bubble: ChessEmoteBubble) {
        val cur = _ui.value
        val room = cur.onlineRoom
        if (cur.mode == ChessMode.ONLINE_FRIENDS && room != null && socialRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                val emoteMap = mapOf(
                    "id" to bubble.id,
                    "senderUid" to currentUserId,
                    "senderName" to bubble.senderName,
                    "emoji" to bubble.emoji,
                    "label" to bubble.label,
                    "stickerId" to bubble.stickerId,
                    "packId" to bubble.packId,
                    "ts" to bubble.timestampMs
                )
                socialRepository.updateMatchState(
                    roomCode = room.roomCode,
                    matchState = mapOf(
                        "moves" to cur.moveLog,
                        "lastEmote" to emoteMap
                    )
                )
            }
        } else if (cur.mode == ChessMode.OFFLINE_BOT || cur.mode == ChessMode.AI_COACH) {
            viewModelScope.launch {
                delay((850L..1450L).random())
                triggerAiTaunt(StickerPackCatalog.aiReactionForEmote())
            }
        }
    }

    private fun triggerAiTaunt(taunt: com.example.chat.AiChessTaunt) {
        val bubble = ChessEmoteBubble(
            id = "ai_em_${System.currentTimeMillis()}_${(0..999).random()}",
            senderName = "AI Cờ Vua",
            isOpponent = true,
            emoji = taunt.sticker.fallbackEmoji,
            label = taunt.sticker.label,
            stickerId = taunt.sticker.id,
            packId = taunt.sticker.packId,
            tauntText = taunt.message
        )
        showOpponentEmote(bubble)
    }

    fun requestHint() {
        val cur = _ui.value
        if (cur.status != GameStatus.IN_PROGRESS || cur.isBotThinking || cur.isLoadingAiHint) return

        _ui.update { it.copy(isLoadingAiHint = true, aiHintText = null) }
        val snapshot = cur.boardState

        viewModelScope.launch {
            val engineBest = withContext(Dispatchers.Default) {
                ChessEngine.findBestMove(snapshot, ChessDifficulty.HARD)
            }
            if (engineBest == null) {
                _ui.update { it.copy(isLoadingAiHint = false) }
                return@launch
            }
            val movingPiece = ChessEngine.pieceAt(snapshot, engineBest.from)
            val fallbackText = "Gợi ý nước đi tốt nhất: ${movingPiece?.type?.viName ?: "Quân"} từ ${engineBest.from.toAlgebraic()} → ${engineBest.to.toAlgebraic()}."

            _ui.update { it.copy(hintMove = engineBest) }

            if (cur.mode == ChessMode.AI_COACH) {
                val fen = ChessEngine.boardToFen(snapshot)
                val prompt = "Tôi đang chơi cờ vua, thế cờ FEN: $fen. " +
                    "Nước gợi ý từ máy là ${movingPiece?.type?.viName ?: "quân"} từ ${engineBest.from.toAlgebraic()} đến ${engineBest.to.toAlgebraic()}. " +
                    "Hãy giải thích ngắn gọn (tối đa 2 câu tiếng Việt dễ hiểu) vì sao nước này có lợi về chiến thuật."
                val message = runCatching {
                    aiRepository.streamTutorReply(
                        history = emptyList(),
                        promptText = prompt,
                        attachedImage = null,
                        modelOption = com.example.data.AiModelOption.FLASH_LITE,
                        compactMode = true,
                        onChunk = { partial ->
                            if (partial.isNotBlank()) {
                                _ui.update { it.copy(aiHintText = partial) }
                            }
                        }
                    )
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallbackText
                _ui.update { it.copy(aiHintText = message, isLoadingAiHint = false) }
            } else {
                _ui.update { it.copy(aiHintText = fallbackText, isLoadingAiHint = false) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        roomJob?.cancel()
        playerEmoteClearJob?.cancel()
        opponentEmoteClearJob?.cancel()
    }
}
