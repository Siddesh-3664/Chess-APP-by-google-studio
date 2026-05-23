package com.example.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object ChessEngine {

    // Piece-Square Tables (PST) for Positional Evaluation
    // Rewarding central board dominance, pawn promotion storms, active knights, and king safety (castle).
    private val pawnTable = arrayOf(
        intArrayOf( 0,  0,  0,  0,  0,  0,  0,  0),
        intArrayOf(50, 50, 50, 50, 50, 50, 50, 50),
        intArrayOf(10, 10, 20, 30, 30, 20, 10, 10),
        intArrayOf( 5,  5, 10, 25, 25, 10,  5,  5),
        intArrayOf( 0,  0,  0, 20, 20,  0,  0,  0),
        intArrayOf( 5, -5,-10,  0,  0,-10, -5,  5),
        intArrayOf( 5, 10, 10,-20,-20, 10, 10,  5),
        intArrayOf( 0,  0,  0,  0,  0,  0,  0,  0)
    )

    private val knightTable = arrayOf(
        intArrayOf(-50,-40,-30,-30,-30,-30,-40,-50),
        intArrayOf(-40,-20,  0,  0,  0,  0,-20,-40),
        intArrayOf(-30,  0, 10, 15, 15, 10,  0,-30),
        intArrayOf(-30,  5, 15, 20, 20, 15,  5,-30),
        intArrayOf(-30,  0, 15, 20, 20, 15,  0,-30),
        intArrayOf(-30,  5, 10, 15, 15, 10,  5,-30),
        intArrayOf(-40,-20,  0,  5,  5,  0,-20,-40),
        intArrayOf(-50,-40,-30,-30,-30,-30,-40,-50)
    )

    private val bishopTable = arrayOf(
        intArrayOf(-20,-10,-10,-10,-10,-10,-10,-20),
        intArrayOf(-10,  0,  0,  0,  0,  0,  0,-10),
        intArrayOf(-10,  0,  5, 10, 10,  5,  0,-10),
        intArrayOf(-10,  5,  5, 10, 10,  5,  5,-10),
        intArrayOf(-10,  0, 10, 10, 10, 10,  0,-10),
        intArrayOf(-10, 10, 10, 10, 10, 10, 10,-10),
        intArrayOf(-10,  5,  0,  0,  0,  0,  5,-10),
        intArrayOf(-20,-10,-10,-10,-10,-10,-10,-20)
    )

    private val rookTable = arrayOf(
        intArrayOf( 0,  0,  0,  0,  0,  0,  0,  0),
        intArrayOf( 5, 10, 10, 10, 10, 10, 10,  5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf( 0,  0,  0,  5,  5,  0,  0,  0)
    )

    private val queenTable = arrayOf(
        intArrayOf(-20,-10,-10, -5, -5,-10,-10,-20),
        intArrayOf(-10,  0,  0,  0,  0,  0,  0,-10),
        intArrayOf(-10,  0,  5,  5,  5,  5,  0,-10),
        intArrayOf( -5,  0,  5,  5,  5,  5,  0, -5),
        intArrayOf(  0,  0,  5,  5,  5,  5,  0,  0),
        intArrayOf(-10,  5,  5,  5,  5,  5,  5,-10),
        intArrayOf(-10,  0,  5,  0,  0,  5,  0,-10),
        intArrayOf(-20,-10,-10, -5, -5,-10,-10,-20)
    )

    private val kingTable = arrayOf(
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-20,-30,-30,-40,-40,-30,-30,-20),
        intArrayOf(-10,-20,-20,-20,-20,-20,-20,-10),
        intArrayOf( 20, 20,  0,  0,  0,  0, 20, 20),
        intArrayOf( 20, 30, 10,  0,  0, 10, 30, 20)
    )

    // Evaluates a board grid from the perspective of standard piece-square parameters.
    fun evaluateGrid(grid: Array<Array<ChessPiece?>>, color: PieceColor, usePst: Boolean = true): Int {
        var score = 0
        
        // Add active check bonuses/penalties to make the bots more active and sharp
        if (isKingInCheckMock(color.opponent(), grid)) {
            score += 45
        }
        if (isKingInCheckMock(color, grid)) {
            score -= 45
        }
        
        var selfBishopCount = 0
        var oppBishopCount = 0
        val selfPawns = IntArray(8)
        val oppPawns = IntArray(8)
        val selfRooks = mutableListOf<Position>()
        val oppRooks = mutableListOf<Position>()

        for (r in 0..7) {
            for (c in 0..7) {
                val piece = grid[r][c] ?: continue
                val isSelf = piece.color == color
                
                if (piece.type == PieceType.BISHOP) {
                    if (isSelf) selfBishopCount++ else oppBishopCount++
                }
                if (piece.type == PieceType.PAWN) {
                    if (isSelf) selfPawns[c]++ else oppPawns[c]++
                }
                if (piece.type == PieceType.ROOK) {
                    if (isSelf) selfRooks.add(Position(r, c)) else oppRooks.add(Position(r, c))
                }

                // Base material value
                var valScore = when (piece.type) {
                    PieceType.PAWN -> 100
                    PieceType.KNIGHT -> 320
                    PieceType.BISHOP -> 330
                    PieceType.ROOK -> 500
                    PieceType.QUEEN -> 900
                    PieceType.KING -> 20000
                }
                
                if (usePst) {
                    // Position table indices (flip row Index for black pieces)
                    val tableRow = if (piece.color == PieceColor.WHITE) r else 7 - r
                    val tableCol = c
                    
                    val pstBonus = when (piece.type) {
                        PieceType.PAWN -> pawnTable[tableRow][tableCol]
                        PieceType.KNIGHT -> knightTable[tableRow][tableCol]
                        PieceType.BISHOP -> bishopTable[tableRow][tableCol]
                        PieceType.ROOK -> rookTable[tableRow][tableCol]
                        PieceType.QUEEN -> queenTable[tableRow][tableCol]
                        PieceType.KING -> kingTable[tableRow][tableCol]
                    }
                    valScore += pstBonus
                }
                
                if (isSelf) {
                    score += valScore
                } else {
                    score -= valScore
                }
            }
        }

        // Positional Intelligence: Bishop Pair Bonuses
        if (selfBishopCount >= 2) score += 30
        if (oppBishopCount >= 2) score -= 30

        // Positional Intelligence: Rooks on Open/Semi-Open Files
        for (pos in selfRooks) {
            if (selfPawns[pos.col] == 0) {
                score += if (oppPawns[pos.col] == 0) 25 else 15
            }
        }
        for (pos in oppRooks) {
            if (oppPawns[pos.col] == 0) {
                score -= if (selfPawns[pos.col] == 0) 25 else 15
            }
        }

        return score
    }

    // Returns all legal moves containing Pair(from, to) for a given color
    fun getAllLegalMoves(chessBoard: ChessBoard, color: PieceColor): List<Pair<Position, Position>> {
        val moves = mutableListOf<Pair<Position, Position>>()
        val originalGrid = chessBoard.copyGrid()

        for (r in 0..7) {
            for (c in 0..7) {
                val piece = originalGrid[r][c]
                if (piece != null && piece.color == color) {
                    val from = Position(r, c)
                    val legalMoves = chessBoard.getLegalMoves(from)
                    for (to in legalMoves) {
                        moves.add(Pair(from, to))
                    }
                }
            }
        }
        return moves
    }

    // Prioritizes captured and checking actions to fast-track alpha-beta pruning
    private fun sortMoves(moves: List<Pair<Position, Position>>, grid: Array<Array<ChessPiece?>>): List<Pair<Position, Position>> {
        return moves.sortedByDescending { (from, to) ->
            var priority = 0
            val target = grid[to.row][to.col]
            if (target != null) {
                val attackerVal = getPieceBaseValue(grid[from.row][from.col]?.type)
                val targetVal = getPieceBaseValue(target.type)
                priority += (10 * targetVal) - attackerVal // Capturing big pieces with low pieces first
            }
            // Promote pawns to queen
            val piece = grid[from.row][from.col]
            if (piece?.type == PieceType.PAWN && (to.row == 0 || to.row == 7)) {
                priority += 800
            }
            priority
        }
    }

    private fun getPieceBaseValue(type: PieceType?): Int {
        return when (type) {
            PieceType.PAWN -> 100
            PieceType.KNIGHT -> 320
            PieceType.BISHOP -> 330
            PieceType.ROOK -> 500
            PieceType.QUEEN -> 900
            PieceType.KING -> 20000
            null -> 0
        }
    }

    // EASY BOT (ELO ~800): Plays a random move 40% of the time, and a raw depth-1 greedy material move 60% of the time.
    fun getEasyBotMove(chessBoard: ChessBoard, color: PieceColor): Pair<Position, Position>? {
        val moves = getAllLegalMoves(chessBoard, color)
        if (moves.isEmpty()) return null

        if (Random.nextFloat() < 0.40f) {
            return moves.randomOrNull()
        }
        
        // Depth 1 material only search
        return getBestSearchMove(chessBoard, color, depth = 1, usePst = false)
    }

    // MEDIUM BOT (ELO ~1500): Plays depth-3 minimax search with material & positional PST bonuses.
    fun getMediumBotMove(chessBoard: ChessBoard, color: PieceColor): Pair<Position, Position>? {
        return getBestSearchMove(chessBoard, color, depth = 3, usePst = true)
    }

    // HARD BOT (ELO ~2200): Highly intelligent depth-4 minimax with alpha-beta pruning, move sorting, and complete PST metrics.
    fun getHardBotMove(chessBoard: ChessBoard, color: PieceColor): Pair<Position, Position>? {
        return getBestSearchMove(chessBoard, color, depth = 4, usePst = true)
    }

    // Generic search entry point with configured depth & PST features
    private fun getBestSearchMove(
        chessBoard: ChessBoard,
        color: PieceColor,
        depth: Int,
        usePst: Boolean
    ): Pair<Position, Position>? {
        val moves = getAllLegalMoves(chessBoard, color)
        if (moves.isEmpty()) return null

        val initialGrid = chessBoard.copyGrid()
        val sorted = sortMoves(moves, initialGrid)

        var bestMove: Pair<Position, Position>? = null
        var bestScore = Int.MIN_VALUE

        for (move in sorted) {
            val (from, to) = move
            val movingPiece = initialGrid[from.row][from.col] ?: continue
            val capturedPiece = initialGrid[to.row][to.col]

            // Make move
            initialGrid[to.row][to.col] = movingPiece
            initialGrid[from.row][from.col] = null

            // Simulating pawn promotion to queen
            val promotedToQueen = movingPiece.type == PieceType.PAWN && (to.row == 0 || to.row == 7)
            if (promotedToQueen) {
                initialGrid[to.row][to.col] = ChessPiece(PieceType.QUEEN, movingPiece.color)
            }

            // Simulating castling rook movement
            val isCastle = movingPiece.type == PieceType.KING && Math.abs(to.col - from.col) == 2
            var rookFromCol = -1
            var rookToCol = -1
            if (isCastle) {
                if (to.col == 6) { // Kingside
                    rookFromCol = 7
                    rookToCol = 5
                } else if (to.col == 2) { // Queenside
                    rookFromCol = 0
                    rookToCol = 3
                }
                val rook = initialGrid[from.row][rookFromCol]
                initialGrid[from.row][rookToCol] = rook
                initialGrid[from.row][rookFromCol] = null
            }

            val score = minimax(initialGrid, depth - 1, false, color, Int.MIN_VALUE, Int.MAX_VALUE, usePst)

            // Unmake move
            if (isCastle) {
                val rook = initialGrid[from.row][rookToCol]
                initialGrid[from.row][rookFromCol] = rook
                initialGrid[from.row][rookToCol] = null
            }
            initialGrid[from.row][from.col] = movingPiece
            initialGrid[to.row][to.col] = capturedPiece

            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
        }

        return bestMove ?: moves.randomOrNull()
    }

    private fun minimax(
        grid: Array<Array<ChessPiece?>>,
        depth: Int,
        isMaximizing: Boolean,
        maximizingColor: PieceColor,
        alpha: Int,
        beta: Int,
        usePst: Boolean
    ): Int {
        if (depth == 0) {
            return evaluateGrid(grid, maximizingColor, usePst)
        }

        val currentColor = if (isMaximizing) maximizingColor else maximizingColor.opponent()
        val moves = getMockGridMoves(grid, currentColor)

        if (moves.isEmpty()) {
            return if (isKingInCheckMock(currentColor, grid)) {
                if (isMaximizing) -100000 + depth else 100000 - depth // checkmate
            } else {
                0 // stalemate
            }
        }

        val sorted = sortMoves(moves, grid)
        var localAlpha = alpha
        var localBeta = beta

        if (isMaximizing) {
            var maxEval = Int.MIN_VALUE
            for (move in sorted) {
                val (from, to) = move
                val movingPiece = grid[from.row][from.col] ?: continue
                val capturedPiece = grid[to.row][to.col]

                // Make move
                grid[to.row][to.col] = movingPiece
                grid[from.row][from.col] = null

                // Simulating pawn promotion to queen
                val promotedToQueen = movingPiece.type == PieceType.PAWN && (to.row == 0 || to.row == 7)
                if (promotedToQueen) {
                    grid[to.row][to.col] = ChessPiece(PieceType.QUEEN, movingPiece.color)
                }

                // Simulating castling rook movement
                val isCastle = movingPiece.type == PieceType.KING && Math.abs(to.col - from.col) == 2
                var rookFromCol = -1
                var rookToCol = -1
                if (isCastle) {
                    if (to.col == 6) { // Kingside
                        rookFromCol = 7
                        rookToCol = 5
                    } else if (to.col == 2) { // Queenside
                        rookFromCol = 0
                        rookToCol = 3
                    }
                    val rook = grid[from.row][rookFromCol]
                    grid[from.row][rookToCol] = rook
                    grid[from.row][rookFromCol] = null
                }

                val eval = minimax(grid, depth - 1, false, maximizingColor, localAlpha, localBeta, usePst)

                // Unmake move
                if (isCastle) {
                    val rook = grid[from.row][rookToCol]
                    grid[from.row][rookFromCol] = rook
                    grid[from.row][rookToCol] = null
                }
                grid[from.row][from.col] = movingPiece
                grid[to.row][to.col] = capturedPiece

                maxEval = max(maxEval, eval)
                localAlpha = max(localAlpha, eval)
                if (localBeta <= localAlpha) break
            }
            return maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (move in sorted) {
                val (from, to) = move
                val movingPiece = grid[from.row][from.col] ?: continue
                val capturedPiece = grid[to.row][to.col]

                // Make move
                grid[to.row][to.col] = movingPiece
                grid[from.row][from.col] = null

                // Simulating pawn promotion to queen
                val promotedToQueen = movingPiece.type == PieceType.PAWN && (to.row == 0 || to.row == 7)
                if (promotedToQueen) {
                    grid[to.row][to.col] = ChessPiece(PieceType.QUEEN, movingPiece.color)
                }

                // Simulating castling rook movement
                val isCastle = movingPiece.type == PieceType.KING && Math.abs(to.col - from.col) == 2
                var rookFromCol = -1
                var rookToCol = -1
                if (isCastle) {
                    if (to.col == 6) { // Kingside
                        rookFromCol = 7
                        rookToCol = 5
                    } else if (to.col == 2) { // Queenside
                        rookFromCol = 0
                        rookToCol = 3
                    }
                    val rook = grid[from.row][rookFromCol]
                    grid[from.row][rookToCol] = rook
                    grid[from.row][rookFromCol] = null
                }

                val eval = minimax(grid, depth - 1, true, maximizingColor, localAlpha, localBeta, usePst)

                // Unmake move
                if (isCastle) {
                    val rook = grid[from.row][rookToCol]
                    grid[from.row][rookFromCol] = rook
                    grid[from.row][rookToCol] = null
                }
                grid[from.row][from.col] = movingPiece
                grid[to.row][to.col] = capturedPiece

                minEval = min(minEval, eval)
                localBeta = min(localBeta, eval)
                if (localBeta <= localAlpha) break
            }
            return minEval
        }
    }

    private fun cloneGrid(original: Array<Array<ChessPiece?>>): Array<Array<ChessPiece?>> {
        return Array(8) { r -> Array(8) { c -> original[r][c]?.copy() } }
    }

    private fun getMockGridMoves(grid: Array<Array<ChessPiece?>>, color: PieceColor): List<Pair<Position, Position>> {
        val lists = mutableListOf<Pair<Position, Position>>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = grid[r][c]
                if (p != null && p.color == color) {
                    val from = Position(r, c)
                    val pseudoMoves = calculatePseudoLegalMovesMock(from, grid)
                    for (to in pseudoMoves) {
                        // In-place make/unmake for safe checking without allocation
                        val originalDest = grid[to.row][to.col]
                        grid[to.row][to.col] = p
                        grid[from.row][from.col] = null

                        val works = !isKingInCheckMock(color, grid)

                        grid[from.row][from.col] = p
                        grid[to.row][to.col] = originalDest

                        if (works) {
                            lists.add(Pair(from, to))
                        }
                    }
                }
            }
        }
        return lists
    }

    fun isKingInCheckMock(color: PieceColor, grid: Array<Array<ChessPiece?>>): Boolean {
        var kingPos: Position? = null
        for (r in 0..7) {
            for (c in 0..7) {
                val p = grid[r][c]
                if (p != null && p.type == PieceType.KING && p.color == color) {
                    kingPos = Position(r, c)
                    break
                }
            }
        }
        if (kingPos == null) return false

        val enemyColor = color.opponent()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = grid[r][c]
                if (p != null && p.color == enemyColor) {
                    val pseudoMoves = calculatePseudoLegalMovesMock(Position(r, c), grid)
                    if (kingPos in pseudoMoves) return true
                }
            }
        }
        return false
    }

    private fun calculatePseudoLegalMovesMock(from: Position, boardGrid: Array<Array<ChessPiece?>>): List<Position> {
        val piece = boardGrid[from.row][from.col] ?: return emptyList()
        val moves = mutableListOf<Position>()
        val color = piece.color

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (color == PieceColor.WHITE) -1 else 1
                val r1 = from.row + dir
                if (r1 in 0..7 && boardGrid[r1][from.col] == null) {
                    moves.add(Position(r1, from.col))
                    val startRow = if (color == PieceColor.WHITE) 6 else 1
                    val r2 = from.row + (2 * dir)
                    if (from.row == startRow && boardGrid[r2][from.col] == null) {
                        moves.add(Position(r2, from.col))
                    }
                }
                for (dc in listOf(-1, 1)) {
                    val c = from.col + dc
                    val r = from.row + dir
                    if (r in 0..7 && c in 0..7) {
                        val occupant = boardGrid[r][c]
                        if (occupant != null && occupant.color != color) {
                            moves.add(Position(r, c))
                        }
                    }
                }
            }
            PieceType.KNIGHT -> {
                val offsets = listOf(
                    Pair(-2, -1), Pair(-2, 1), Pair(-1, -2), Pair(-1, 2),
                    Pair(1, -2), Pair(1, 2), Pair(2, -1), Pair(2, 1)
                )
                for ((dr, dc) in offsets) {
                    val r = from.row + dr
                    val c = from.col + dc
                    val pos = Position(r, c)
                    if (pos.isValid()) {
                        val target = boardGrid[r][c]
                        if (target == null || target.color != color) {
                            moves.add(pos)
                        }
                    }
                }
            }
            PieceType.BISHOP -> {
                addSlidingMovesMock(from, listOf(Pair(-1, -1), Pair(-1, 1), Pair(1, -1), Pair(1, 1)), boardGrid, moves)
            }
            PieceType.ROOK -> {
                addSlidingMovesMock(from, listOf(Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1)), boardGrid, moves)
            }
            PieceType.QUEEN -> {
                addSlidingMovesMock(from, listOf(
                    Pair(-1, -1), Pair(-1, 1), Pair(1, -1), Pair(1, 1),
                    Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1)
                ), boardGrid, moves)
            }
            PieceType.KING -> {
                val offsets = listOf(
                    -1 to -1, -1 to 0, -1 to 1,
                    0 to -1,          0 to 1,
                    1 to -1,  1 to 0,  1 to 1
                )
                for ((dr, dc) in offsets) {
                    val r = from.row + dr
                    val c = from.col + dc
                    val pos = Position(r, c)
                    if (pos.isValid()) {
                        val target = boardGrid[r][c]
                        if (target == null || target.color != color) {
                            moves.add(pos)
                        }
                    }
                }

                // Mock Castling proposals for depth simulations
                if (color == PieceColor.WHITE) {
                    if (from.row == 7 && from.col == 4 && boardGrid[7][4]?.color == PieceColor.WHITE && boardGrid[7][4]?.type == PieceType.KING) {
                        // Kingside
                        if (boardGrid[7][7]?.type == PieceType.ROOK && boardGrid[7][7]?.color == PieceColor.WHITE) {
                            if (boardGrid[7][5] == null && boardGrid[7][6] == null) {
                                moves.add(Position(7, 6))
                            }
                        }
                        // Queenside
                        if (boardGrid[7][0]?.type == PieceType.ROOK && boardGrid[7][0]?.color == PieceColor.WHITE) {
                            if (boardGrid[7][1] == null && boardGrid[7][2] == null && boardGrid[7][3] == null) {
                                moves.add(Position(7, 2))
                            }
                        }
                    }
                } else {
                    if (from.row == 0 && from.col == 4 && boardGrid[0][4]?.color == PieceColor.BLACK && boardGrid[0][4]?.type == PieceType.KING) {
                        // Kingside
                        if (boardGrid[0][7]?.type == PieceType.ROOK && boardGrid[0][7]?.color == PieceColor.BLACK) {
                            if (boardGrid[0][5] == null && boardGrid[0][6] == null) {
                                moves.add(Position(0, 6))
                            }
                        }
                        // Queenside
                        if (boardGrid[0][0]?.type == PieceType.ROOK && boardGrid[0][0]?.color == PieceColor.BLACK) {
                            if (boardGrid[0][1] == null && boardGrid[0][2] == null && boardGrid[0][3] == null) {
                                moves.add(Position(0, 2))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMovesMock(
        from: Position,
        directions: List<Pair<Int, Int>>,
        boardGrid: Array<Array<ChessPiece?>>,
        moves: MutableList<Position>
    ) {
        val piece = boardGrid[from.row][from.col] ?: return
        val color = piece.color
        for ((dr, dc) in directions) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val target = boardGrid[r][c]
                if (target == null) {
                    moves.add(Position(r, c))
                } else {
                    if (target.color != color) {
                        moves.add(Position(r, c))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }
}
