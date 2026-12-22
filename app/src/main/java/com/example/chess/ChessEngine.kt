package com.example.chess

import kotlin.math.abs
import kotlin.random.Random

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val sanLetter: String, val viName: String) {
    PAWN(100, "", "Tốt"),
    KNIGHT(320, "N", "Mã"),
    BISHOP(330, "B", "Tượng"),
    ROOK(500, "R", "Xe"),
    QUEEN(900, "Q", "Hậu"),
    KING(20000, "K", "Vua")
}

data class ChessPiece(val type: PieceType, val color: PieceColor)

data class Square(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7
    fun toAlgebraic(): String = "${('a' + col)}${8 - row}"
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false
)

enum class ChessDifficulty(val label: String, val subtitle: String, val depth: Int, val noise: Int) {
    EASY("Dễ", "Phù hợp mới chơi", 1, 220),
    MEDIUM("Trung bình", "Cân bằng chiến thuật", 2, 45),
    HARD("Khó", "Tính toán sâu", 3, 12),
    MASTER("Siêu khó", "Gần chuẩn cao thủ", 3, 0)
}

enum class ChessMode(val label: String, val subtitle: String) {
    OFFLINE_BOT("Chơi với Máy", "Chơi Offline, chọn mức độ"),
    AI_COACH("Chơi với AI", "Có phân tích & gợi ý nước đi"),
    LOCAL_PVP("2 Người", "Chơi cùng nhau trên 1 máy"),
    ONLINE_FRIENDS("Online", "Đấu với bạn bè qua phòng")
}

enum class GameStatus {
    IN_PROGRESS,
    WHITE_WINS,
    BLACK_WINS,
    STALEMATE,
    DRAW_MATERIAL
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
)

data class BoardState(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val capturedByWhite: List<ChessPiece> = emptyList(),
    val capturedByBlack: List<ChessPiece> = emptyList(),
    val lastMove: ChessMove? = null,
    val moveHistory: List<String> = emptyList()
)

object ChessEngine {

    fun initialBoard(): BoardState {
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        val grid = List(8) { r ->
            List(8) { c ->
                when (r) {
                    0 -> ChessPiece(backRank[c], PieceColor.BLACK)
                    1 -> ChessPiece(PieceType.PAWN, PieceColor.BLACK)
                    6 -> ChessPiece(PieceType.PAWN, PieceColor.WHITE)
                    7 -> ChessPiece(backRank[c], PieceColor.WHITE)
                    else -> null
                }
            }
        }
        return BoardState(board = grid)
    }

    fun pieceAt(state: BoardState, sq: Square): ChessPiece? =
        if (sq.isValid()) state.board[sq.row][sq.col] else null

    fun findKing(state: BoardState, color: PieceColor): Square? {
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c]
                if (p != null && p.color == color && p.type == PieceType.KING) {
                    return Square(r, c)
                }
            }
        }
        return null
    }

    fun isSquareAttacked(board: List<List<ChessPiece?>>, target: Square, byColor: PieceColor): Boolean {
        val pawnDir = if (byColor == PieceColor.WHITE) 1 else -1
        for (dc in listOf(-1, 1)) {
            val pr = target.row + pawnDir
            val pc = target.col + dc
            if (pr in 0..7 && pc in 0..7) {
                val p = board[pr][pc]
                if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
            }
        }

        val knightOffsets = listOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        for ((dr, dc) in knightOffsets) {
            val nr = target.row + dr
            val nc = target.col + dc
            if (nr in 0..7 && nc in 0..7) {
                val p = board[nr][nc]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val kr = target.row + dr
                val kc = target.col + dc
                if (kr in 0..7 && kc in 0..7) {
                    val p = board[kr][kc]
                    if (p != null && p.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        val bishopDirs = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        for ((dr, dc) in bishopDirs) {
            var r = target.row + dr
            var c = target.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                r += dr
                c += dc
            }
        }

        val rookDirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in rookDirs) {
            var r = target.row + dr
            var c = target.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                r += dr
                c += dc
            }
        }

        return false
    }

    fun isInCheck(state: BoardState, color: PieceColor): Boolean {
        val kingSq = findKing(state, color) ?: return false
        return isSquareAttacked(state.board, kingSq, color.opposite())
    }

    fun legalMovesFrom(state: BoardState, from: Square): List<ChessMove> {
        val piece = pieceAt(state, from) ?: return emptyList()
        if (piece.color != state.turn) return emptyList()
        return pseudoMovesFrom(state, from, piece).filter { move ->
            val next = applyMoveRaw(state, move)
            !isInCheck(next, piece.color)
        }
    }

    fun allLegalMoves(state: BoardState, color: PieceColor = state.turn): List<ChessMove> {
        val st = if (state.turn == color) state else state.copy(turn = color)
        val moves = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = st.board[r][c]
                if (p != null && p.color == color) {
                    val from = Square(r, c)
                    for (m in pseudoMovesFrom(st, from, p)) {
                        val next = applyMoveRaw(st, m)
                        if (!isInCheck(next, color)) {
                            moves.add(m)
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun pseudoMovesFrom(state: BoardState, from: Square, piece: ChessPiece): List<ChessMove> {
        val out = mutableListOf<ChessMove>()
        val board = state.board
        val color = piece.color
        val opp = color.opposite()

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (color == PieceColor.WHITE) -1 else 1
                val startRow = if (color == PieceColor.WHITE) 6 else 1
                val promoRow = if (color == PieceColor.WHITE) 0 else 7

                val one = Square(from.row + dir, from.col)
                if (one.isValid() && board[one.row][one.col] == null) {
                    if (one.row == promoRow) {
                        listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach {
                            out.add(ChessMove(from, one, promotion = it))
                        }
                    } else {
                        out.add(ChessMove(from, one))
                    }
                    val two = Square(from.row + dir * 2, from.col)
                    if (from.row == startRow && board[two.row][two.col] == null) {
                        out.add(ChessMove(from, two))
                    }
                }

                for (dc in listOf(-1, 1)) {
                    val cap = Square(from.row + dir, from.col + dc)
                    if (!cap.isValid()) continue
                    val target = board[cap.row][cap.col]
                    if (target != null && target.color == opp) {
                        if (cap.row == promoRow) {
                            listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach {
                                out.add(ChessMove(from, cap, promotion = it))
                            }
                        } else {
                            out.add(ChessMove(from, cap))
                        }
                    } else if (state.enPassantTarget == cap) {
                        out.add(ChessMove(from, cap, isEnPassant = true))
                    }
                }
            }

            PieceType.KNIGHT -> {
                val jumps = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                for ((dr, dc) in jumps) {
                    val to = Square(from.row + dr, from.col + dc)
                    if (!to.isValid()) continue
                    val t = board[to.row][to.col]
                    if (t == null || t.color == opp) out.add(ChessMove(from, to))
                }
            }

            PieceType.BISHOP -> addSlidingMoves(board, from, color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), out)
            PieceType.ROOK -> addSlidingMoves(board, from, color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), out)
            PieceType.QUEEN -> addSlidingMoves(
                board, from, color,
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1), out
            )

            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val to = Square(from.row + dr, from.col + dc)
                        if (!to.isValid()) continue
                        val t = board[to.row][to.col]
                        if (t == null || t.color == opp) out.add(ChessMove(from, to))
                    }
                }
                // Castling
                val homeRow = if (color == PieceColor.WHITE) 7 else 0
                if (from.row == homeRow && from.col == 4 && !isSquareAttacked(board, from, opp)) {
                    val canK = if (color == PieceColor.WHITE) state.castling.whiteKingSide else state.castling.blackKingSide
                    val canQ = if (color == PieceColor.WHITE) state.castling.whiteQueenSide else state.castling.blackQueenSide
                    if (canK &&
                        board[homeRow][5] == null &&
                        board[homeRow][6] == null &&
                        board[homeRow][7]?.type == PieceType.ROOK &&
                        board[homeRow][7]?.color == color &&
                        !isSquareAttacked(board, Square(homeRow, 5), opp) &&
                        !isSquareAttacked(board, Square(homeRow, 6), opp)
                    ) {
                        out.add(ChessMove(from, Square(homeRow, 6), isCastleKingSide = true))
                    }
                    if (canQ &&
                        board[homeRow][3] == null &&
                        board[homeRow][2] == null &&
                        board[homeRow][1] == null &&
                        board[homeRow][0]?.type == PieceType.ROOK &&
                        board[homeRow][0]?.color == color &&
                        !isSquareAttacked(board, Square(homeRow, 3), opp) &&
                        !isSquareAttacked(board, Square(homeRow, 2), opp)
                    ) {
                        out.add(ChessMove(from, Square(homeRow, 2), isCastleQueenSide = true))
                    }
                }
            }
        }
        return out
    }

    private fun addSlidingMoves(
        board: List<List<ChessPiece?>>,
        from: Square,
        color: PieceColor,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p == null) {
                    out.add(ChessMove(from, Square(r, c)))
                } else {
                    if (p.color != color) out.add(ChessMove(from, Square(r, c)))
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun applyMoveRaw(state: BoardState, move: ChessMove): BoardState {
        val grid = Array(8) { r -> Array(8) { c -> state.board[r][c] } }
        val moving = grid[move.from.row][move.from.col] ?: return state
        grid[move.from.row][move.from.col] = null

        if (move.isEnPassant) {
            grid[move.from.row][move.to.col] = null
        }

        if (move.isCastleKingSide) {
            val row = move.from.row
            grid[row][5] = grid[row][7]
            grid[row][7] = null
        } else if (move.isCastleQueenSide) {
            val row = move.from.row
            grid[row][3] = grid[row][0]
            grid[row][0] = null
        }

        val placed = if (move.promotion != null) ChessPiece(move.promotion, moving.color) else moving
        grid[move.to.row][move.to.col] = placed

        return state.copy(
            board = grid.map { it.toList() },
            turn = state.turn.opposite()
        )
    }

    fun applyMove(state: BoardState, move: ChessMove): BoardState {
        val moving = pieceAt(state, move.from) ?: return state
        val captured = if (move.isEnPassant) {
            state.board[move.from.row][move.to.col]
        } else {
            pieceAt(state, move.to)
        }

        val grid = Array(8) { r -> Array(8) { c -> state.board[r][c] } }
        grid[move.from.row][move.from.col] = null
        if (move.isEnPassant) {
            grid[move.from.row][move.to.col] = null
        }
        if (move.isCastleKingSide) {
            val row = move.from.row
            grid[row][5] = grid[row][7]
            grid[row][7] = null
        } else if (move.isCastleQueenSide) {
            val row = move.from.row
            grid[row][3] = grid[row][0]
            grid[row][0] = null
        }
        val placed = if (move.promotion != null) ChessPiece(move.promotion, moving.color) else moving
        grid[move.to.row][move.to.col] = placed

        var c = state.castling
        if (moving.type == PieceType.KING) {
            c = if (moving.color == PieceColor.WHITE) {
                c.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                c.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) c = c.copy(whiteQueenSide = false)
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) c = c.copy(whiteKingSide = false)
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) c = c.copy(blackQueenSide = false)
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) c = c.copy(blackKingSide = false)

        val nextEp = if (moving.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }

        val capW = if (moving.color == PieceColor.WHITE && captured != null) state.capturedByWhite + captured else state.capturedByWhite
        val capB = if (moving.color == PieceColor.BLACK && captured != null) state.capturedByBlack + captured else state.capturedByBlack

        val tempState = state.copy(
            board = grid.map { it.toList() },
            turn = state.turn.opposite(),
            castling = c,
            enPassantTarget = nextEp,
            capturedByWhite = capW,
            capturedByBlack = capB,
            lastMove = move
        )

        val san = buildSan(moving, move, captured != null, tempState)
        return tempState.copy(moveHistory = state.moveHistory + san)
    }

    private fun buildSan(moving: ChessPiece, move: ChessMove, isCapture: Boolean, afterState: BoardState): String {
        val core = when {
            move.isCastleKingSide -> "O-O"
            move.isCastleQueenSide -> "O-O-O"
            else -> {
                val pPrefix = if (moving.type == PieceType.PAWN) {
                    if (isCapture) "${'a' + move.from.col}" else ""
                } else {
                    moving.type.sanLetter
                }
                val capStr = if (isCapture) "x" else ""
                val promoStr = if (move.promotion != null) "=${move.promotion.sanLetter}" else ""
                "$pPrefix$capStr${move.to.toAlgebraic()}$promoStr"
            }
        }
        val status = gameStatus(afterState)
        val suffix = when {
            status == GameStatus.WHITE_WINS || status == GameStatus.BLACK_WINS -> "#"
            isInCheck(afterState, afterState.turn) -> "+"
            else -> ""
        }
        return "$core$suffix"
    }

    fun gameStatus(state: BoardState): GameStatus {
        val moves = allLegalMoves(state, state.turn)
        if (moves.isEmpty()) {
            return if (isInCheck(state, state.turn)) {
                if (state.turn == PieceColor.WHITE) GameStatus.BLACK_WINS else GameStatus.WHITE_WINS
            } else {
                GameStatus.STALEMATE
            }
        }
        // Basic insufficient material check
        val pieces = state.board.flatten().filterNotNull()
        if (pieces.size == 2) return GameStatus.DRAW_MATERIAL
        if (pieces.size == 3 && pieces.any { it.type == PieceType.BISHOP || it.type == PieceType.KNIGHT }) {
            return GameStatus.DRAW_MATERIAL
        }
        return GameStatus.IN_PROGRESS
    }

    fun boardToFen(state: BoardState): String {
        val rows = state.board.joinToString("/") { row ->
            var empty = 0
            buildString {
                for (p in row) {
                    if (p == null) {
                        empty++
                    } else {
                        if (empty > 0) {
                            append(empty)
                            empty = 0
                        }
                        val ch = when (p.type) {
                            PieceType.PAWN -> 'p'
                            PieceType.KNIGHT -> 'n'
                            PieceType.BISHOP -> 'b'
                            PieceType.ROOK -> 'r'
                            PieceType.QUEEN -> 'q'
                            PieceType.KING -> 'k'
                        }
                        append(if (p.color == PieceColor.WHITE) ch.uppercaseChar() else ch)
                    }
                }
                if (empty > 0) append(empty)
            }
        }
        val turnCh = if (state.turn == PieceColor.WHITE) "w" else "b"
        return "$rows $turnCh"
    }

    // ---------- Offline Minimax + Alpha-Beta AI Engine ----------

    private val pawnTable = arrayOf(
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
        intArrayOf(50, 50, 50, 50, 50, 50, 50, 50),
        intArrayOf(10, 10, 20, 30, 30, 20, 10, 10),
        intArrayOf(5, 5, 10, 27, 27, 10, 5, 5),
        intArrayOf(0, 0, 0, 24, 24, 0, 0, 0),
        intArrayOf(5, -5, -10, 0, 0, -10, -5, 5),
        intArrayOf(5, 10, 10, -20, -20, 10, 10, 5),
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
    )

    private val knightTable = arrayOf(
        intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50),
        intArrayOf(-40, -20, 0, 0, 0, 0, -20, -40),
        intArrayOf(-30, 0, 10, 15, 15, 10, 0, -30),
        intArrayOf(-30, 5, 15, 20, 20, 15, 5, -30),
        intArrayOf(-30, 0, 15, 20, 20, 15, 0, -30),
        intArrayOf(-30, 5, 10, 15, 15, 10, 5, -30),
        intArrayOf(-40, -20, 0, 5, 5, 0, -20, -40),
        intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50)
    )

    private val bishopTable = arrayOf(
        intArrayOf(-20, -10, -10, -10, -10, -10, -10, -20),
        intArrayOf(-10, 0, 0, 0, 0, 0, 0, -10),
        intArrayOf(-10, 0, 8, 12, 12, 8, 0, -10),
        intArrayOf(-10, 6, 8, 12, 12, 8, 6, -10),
        intArrayOf(-10, 0, 10, 12, 12, 10, 0, -10),
        intArrayOf(-10, 10, 10, 10, 10, 10, 10, -10),
        intArrayOf(-10, 6, 0, 0, 0, 0, 6, -10),
        intArrayOf(-20, -10, -10, -10, -10, -10, -10, -20)
    )

    private fun positionalBonus(piece: ChessPiece, r: Int, c: Int): Int {
        val row = if (piece.color == PieceColor.WHITE) r else 7 - r
        return when (piece.type) {
            PieceType.PAWN -> pawnTable[row][c]
            PieceType.KNIGHT -> knightTable[row][c]
            PieceType.BISHOP -> bishopTable[row][c]
            PieceType.ROOK -> if (row == 1) 12 else 0
            PieceType.QUEEN -> if (row in 2..5 && c in 2..5) 6 else 0
            PieceType.KING -> if (row == 7 && (c == 2 || c == 6)) 18 else 0
        }
    }

    fun evaluate(state: BoardState, masterBonus: Boolean = false): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c] ?: continue
                var v = p.type.value + positionalBonus(p, r, c)
                if (masterBonus && r in 3..4 && c in 3..4) v += 14
                score += if (p.color == PieceColor.WHITE) v else -v
            }
        }
        return score
    }

    fun findBestMove(state: BoardState, difficulty: ChessDifficulty): ChessMove? {
        val moves = orderedMoves(state, allLegalMoves(state, state.turn))
        if (moves.isEmpty()) return null
        val maximizing = state.turn == PieceColor.WHITE
        val masterBonus = difficulty == ChessDifficulty.MASTER

        var bestMove = moves.first()
        var bestScore = if (maximizing) Int.MIN_VALUE else Int.MAX_VALUE

        for (move in moves) {
            val next = applyMoveRaw(state, move)
            val baseEval = minimax(
                state = next,
                depth = difficulty.depth - 1,
                alpha = Int.MIN_VALUE + 1000,
                beta = Int.MAX_VALUE - 1000,
                maximizing = !maximizing,
                masterBonus = masterBonus
            )
            val jitter = if (difficulty.noise > 0) Random.nextInt(-difficulty.noise, difficulty.noise + 1) else 0
            val score = baseEval + jitter
            if (maximizing) {
                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMove = move
                }
            }
        }
        return bestMove
    }

    private fun orderedMoves(state: BoardState, moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { m ->
            var score = 0
            val target = pieceAt(state, m.to)
            val mover = pieceAt(state, m.from)
            if (target != null && mover != null) {
                score += target.type.value * 10 - mover.type.value
            }
            if (m.promotion != null) score += 800
            if (m.isCastleKingSide || m.isCastleQueenSide) score += 120
            score
        }
    }

    private fun minimax(
        state: BoardState,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizing: Boolean,
        masterBonus: Boolean
    ): Int {
        val legal = allLegalMoves(state, state.turn)
        if (legal.isEmpty()) {
            return if (isInCheck(state, state.turn)) {
                if (maximizing) -100_000 - depth else 100_000 + depth
            } else {
                0
            }
        }
        if (depth <= 0) {
            return evaluate(state, masterBonus)
        }

        var a = alpha
        var b = beta
        val ordered = orderedMoves(state, legal)

        if (maximizing) {
            var maxEval = Int.MIN_VALUE
            for (m in ordered) {
                val next = applyMoveRaw(state, m)
                val ev = minimax(next, depth - 1, a, b, false, masterBonus)
                if (ev > maxEval) maxEval = ev
                if (ev > a) a = ev
                if (b <= a) break
            }
            return maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (m in ordered) {
                val next = applyMoveRaw(state, m)
                val ev = minimax(next, depth - 1, a, b, true, masterBonus)
                if (ev < minEval) minEval = ev
                if (ev < b) b = ev
                if (b <= a) break
            }
            return minEval
        }
    }
}
