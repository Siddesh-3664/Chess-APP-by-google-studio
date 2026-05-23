package com.example.engine

class ChessBoard {
    var grid: Array<Array<ChessPiece?>> = Array(8) { Array(8) { null } }
    
    var whiteKingMoved = false
    var whiteLeftRookMoved = false
    var whiteRightRookMoved = false
    var blackKingMoved = false
    var blackLeftRookMoved = false
    var blackRightRookMoved = false
    
    init {
        reset()
    }

    fun reset() {
        grid = Array(8) { Array(8) { null } }
        whiteKingMoved = false
        whiteLeftRookMoved = false
        whiteRightRookMoved = false
        blackKingMoved = false
        blackLeftRookMoved = false
        blackRightRookMoved = false

        // Set up Black non-pawns
        grid[0][0] = ChessPiece(PieceType.ROOK, PieceColor.BLACK)
        grid[0][1] = ChessPiece(PieceType.KNIGHT, PieceColor.BLACK)
        grid[0][2] = ChessPiece(PieceType.BISHOP, PieceColor.BLACK)
        grid[0][3] = ChessPiece(PieceType.QUEEN, PieceColor.BLACK)
        grid[0][4] = ChessPiece(PieceType.KING, PieceColor.BLACK)
        grid[0][5] = ChessPiece(PieceType.BISHOP, PieceColor.BLACK)
        grid[0][6] = ChessPiece(PieceType.KNIGHT, PieceColor.BLACK)
        grid[0][7] = ChessPiece(PieceType.ROOK, PieceColor.BLACK)

        // Set up Black pawns
        for (col in 0..7) {
            grid[1][col] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
        }

        // Set up White pawns
        for (col in 0..7) {
            grid[6][col] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
        }

        // Set up White non-pawns
        grid[7][0] = ChessPiece(PieceType.ROOK, PieceColor.WHITE)
        grid[7][1] = ChessPiece(PieceType.KNIGHT, PieceColor.WHITE)
        grid[7][2] = ChessPiece(PieceType.BISHOP, PieceColor.WHITE)
        grid[7][3] = ChessPiece(PieceType.QUEEN, PieceColor.WHITE)
        grid[7][4] = ChessPiece(PieceType.KING, PieceColor.WHITE)
        grid[7][5] = ChessPiece(PieceType.BISHOP, PieceColor.WHITE)
        grid[7][6] = ChessPiece(PieceType.KNIGHT, PieceColor.WHITE)
        grid[7][7] = ChessPiece(PieceType.ROOK, PieceColor.WHITE)
    }

    fun copyGrid(): Array<Array<ChessPiece?>> {
        return Array(8) { r -> Array(8) { c -> grid[r][c]?.copy() } }
    }

    fun loadGrid(pieces: Array<Array<ChessPiece?>>) {
        grid = Array(8) { r -> Array(8) { c -> pieces[r][c]?.copy() } }
    }

    // Returns a representation of the board state as a matrix of simplified strings, extremely useful for JSON/Gemini exports
    fun serialize(): List<List<String>> {
        return grid.map { row ->
            row.map { it?.getSymbol(preferUnicode = false) ?: "" }
        }
    }

    fun deserialize(serialized: List<List<String>>) {
        for (r in 0..7) {
            for (c in 0..7) {
                val s = serialized[r][c]
                if (s.isEmpty()) {
                    grid[r][c] = null
                } else {
                    val color = if (s[0].isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    val typeChar = s.lowercase()[0]
                    val type = when (typeChar) {
                        'p' -> PieceType.PAWN
                        'n' -> PieceType.KNIGHT
                        'b' -> PieceType.BISHOP
                        'r' -> PieceType.ROOK
                        'q' -> PieceType.QUEEN
                        'k' -> PieceType.KING
                        else -> PieceType.PAWN
                    }
                    grid[r][c] = ChessPiece(type, color)
                }
            }
        }
    }

    fun getPieceAt(pos: Position): ChessPiece? {
        return if (pos.isValid()) grid[pos.row][pos.col] else null
    }

    // Helper to calculate raw movement capabilities, ignoring king-threat validation
    fun calculatePseudoLegalMoves(from: Position, boardGrid: Array<Array<ChessPiece?>> = grid): List<Position> {
        val piece = boardGrid[from.row][from.col] ?: return emptyList()
        val moves = mutableListOf<Position>()
        val color = piece.color

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (color == PieceColor.WHITE) -1 else 1
                val r1 = from.row + dir
                if (r1 in 0..7 && boardGrid[r1][from.col] == null) {
                    moves.add(Position(r1, from.col))
                    // Dual step
                    val startRow = if (color == PieceColor.WHITE) 6 else 1
                    val r2 = from.row + (2 * dir)
                    if (from.row == startRow && boardGrid[r2][from.col] == null) {
                        moves.add(Position(r2, from.col))
                    }
                }
                // Diagonals (captures)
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
                addSlidingMoves(from, listOf(Pair(-1, -1), Pair(-1, 1), Pair(1, -1), Pair(1, 1)), boardGrid, moves)
            }
            PieceType.ROOK -> {
                addSlidingMoves(from, listOf(Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1)), boardGrid, moves)
            }
            PieceType.QUEEN -> {
                addSlidingMoves(from, listOf(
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

                // Add Castling moves if candidate conditions match
                if (color == PieceColor.WHITE) {
                    if (!whiteKingMoved && from.row == 7 && from.col == 4) {
                        // Kingside Castle (E1 -> G1)
                        if (!whiteRightRookMoved && boardGrid[7][7]?.type == PieceType.ROOK && boardGrid[7][7]?.color == PieceColor.WHITE) {
                            if (boardGrid[7][5] == null && boardGrid[7][6] == null) {
                                moves.add(Position(7, 6))
                            }
                        }
                        // Queenside Castle (E1 -> C1)
                        if (!whiteLeftRookMoved && boardGrid[7][0]?.type == PieceType.ROOK && boardGrid[7][0]?.color == PieceColor.WHITE) {
                            if (boardGrid[7][1] == null && boardGrid[7][2] == null && boardGrid[7][3] == null) {
                                moves.add(Position(7, 2))
                            }
                        }
                    }
                } else {
                    if (!blackKingMoved && from.row == 0 && from.col == 4) {
                        // Kingside Castle (E8 -> G8)
                        if (!blackRightRookMoved && boardGrid[0][7]?.type == PieceType.ROOK && boardGrid[0][7]?.color == PieceColor.BLACK) {
                            if (boardGrid[0][5] == null && boardGrid[0][6] == null) {
                                moves.add(Position(0, 6))
                            }
                        }
                        // Queenside Castle (E8 -> C8)
                        if (!blackLeftRookMoved && boardGrid[0][0]?.type == PieceType.ROOK && boardGrid[0][0]?.color == PieceColor.BLACK) {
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

    private fun addSlidingMoves(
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
                    break // Stream blocked
                }
                r += dr
                c += dc
            }
        }
    }

    // Finds the King of a specific color
    fun findKing(color: PieceColor, boardGrid: Array<Array<ChessPiece?>>): Position? {
        for (r in 0..7) {
            for (c in 0..7) {
                val p = boardGrid[r][c]
                if (p != null && p.type == PieceType.KING && p.color == color) {
                    return Position(r, c)
                }
            }
        }
        return null
    }

    // Checks whether the side under color is currently in check
    fun isKingInCheck(color: PieceColor, boardGrid: Array<Array<ChessPiece?>> = grid): Boolean {
        val kingPos = findKing(color, boardGrid) ?: return false
        val enemyColor = color.opponent()

        // Scan the entire board for enemy pieces and check if kingPos is a pseudo-legal target
        for (r in 0..7) {
            for (c in 0..7) {
                val piece = boardGrid[r][c]
                if (piece != null && piece.color == enemyColor) {
                    val pseudoMoves = calculatePseudoLegalMoves(Position(r, c), boardGrid)
                    if (kingPos in pseudoMoves) {
                        return true
                    }
                }
            }
        }
        return false
    }

    // Fully legal moves validation, checking if a move leaves the King exposed to threat
    fun getLegalMoves(from: Position): List<Position> {
        val piece = grid[from.row][from.col] ?: return emptyList()
        val pseudoMoves = calculatePseudoLegalMoves(from)
        val legalMoves = mutableListOf<Position>()

        for (to in pseudoMoves) {
            // Special rules for castling
            if (piece.type == PieceType.KING && Math.abs(to.col - from.col) == 2) {
                // 1. King must not be currently in check
                if (isKingInCheck(piece.color, grid)) continue
                
                // 2. King must not pass through a square attacked by an enemy piece
                val stepCol = if (to.col == 6) 5 else 3 // Kingside: f1/f8, Queenside: d1/d8
                val tempGridStep = Array(8) { r -> Array(8) { c -> grid[r][c]?.copy() } }
                tempGridStep[from.row][stepCol] = tempGridStep[from.row][from.col]
                tempGridStep[from.row][from.col] = null
                if (isKingInCheck(piece.color, tempGridStep)) continue
            }

            // Simulate move
            val tempGrid = Array(8) { r -> Array(8) { c -> grid[r][c]?.copy() } }
            tempGrid[to.row][to.col] = tempGrid[from.row][from.col]
            tempGrid[from.row][from.col] = null

            if (!isKingInCheck(piece.color, tempGrid)) {
                legalMoves.add(to)
            }
        }
        return legalMoves
    }

    // Checks if a player has any legal moves anywhere on the board
    fun hasAnyLegalMoves(color: PieceColor): Boolean {
        for (r in 0..7) {
            for (c in 0..7) {
                val p = grid[r][c]
                if (p != null && p.color == color) {
                    if (getLegalMoves(Position(r, c)).isNotEmpty()) {
                        return true
                    }
                }
            }
        }
        return false
    }

    // Moves piece. Returns true if move actually occurs successfully.
    // Handles simple pawn promotion to Queen automatically.
    fun makeMove(from: Position, to: Position): Boolean {
        val piece = grid[from.row][from.col] ?: return false
        val legal = getLegalMoves(from)
        
        if (to in legal) {
            // Apply castling rook repositioning before moving the king
            if (piece.type == PieceType.KING && Math.abs(to.col - from.col) == 2) {
                if (to.col == 6) { // Kingside Castle
                    val rook = grid[from.row][7]
                    grid[from.row][5] = rook
                    grid[from.row][7] = null
                    if (piece.color == PieceColor.WHITE) whiteRightRookMoved = true else blackRightRookMoved = true
                } else if (to.col == 2) { // Queenside Castle
                    val rook = grid[from.row][0]
                    grid[from.row][3] = rook
                    grid[from.row][0] = null
                    if (piece.color == PieceColor.WHITE) whiteLeftRookMoved = true else blackLeftRookMoved = true
                }
            }

            // Normal move execute
            grid[to.row][to.col] = piece
            grid[from.row][from.col] = null

            // Update respective moved flags
            if (piece.type == PieceType.KING) {
                if (piece.color == PieceColor.WHITE) {
                    whiteKingMoved = true
                } else {
                    blackKingMoved = true
                }
            } else if (piece.type == PieceType.ROOK) {
                if (piece.color == PieceColor.WHITE) {
                    if (from.row == 7 && from.col == 0) whiteLeftRookMoved = true
                    if (from.row == 7 && from.col == 7) whiteRightRookMoved = true
                } else {
                    if (from.row == 0 && from.col == 0) blackLeftRookMoved = true
                    if (from.row == 0 && from.col == 7) blackRightRookMoved = true
                }
            }

            // Pawn promotion
            if (piece.type == PieceType.PAWN && (to.row == 0 || to.row == 7)) {
                grid[to.row][to.col] = ChessPiece(PieceType.QUEEN, piece.color)
            }
            return true
        }
        return false
    }
}
