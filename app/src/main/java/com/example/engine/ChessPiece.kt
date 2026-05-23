package com.example.engine

enum class PieceType { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }
enum class PieceColor { 
    WHITE, BLACK;
    fun opponent() = if (this == WHITE) BLACK else WHITE
}

data class ChessPiece(val type: PieceType, val color: PieceColor) {
    fun getSymbol(preferUnicode: Boolean = true): String {
        return if (preferUnicode) {
            when (color) {
                PieceColor.WHITE -> when (type) {
                    PieceType.KING -> "♔"
                    PieceType.QUEEN -> "♕"
                    PieceType.ROOK -> "♖"
                    PieceType.BISHOP -> "♗"
                    PieceType.KNIGHT -> "♘"
                    PieceType.PAWN -> "♙"
                }
                PieceColor.BLACK -> when (type) {
                    PieceType.KING -> "♚"
                    PieceType.QUEEN -> "♛"
                    PieceType.ROOK -> "♜"
                    PieceType.BISHOP -> "♝"
                    PieceType.KNIGHT -> "♞"
                    PieceType.PAWN -> "♟"
                }
            }
        } else {
            val letter = when (type) {
                PieceType.KING -> "K"
                PieceType.QUEEN -> "Q"
                PieceType.ROOK -> "R"
                PieceType.BISHOP -> "B"
                PieceType.KNIGHT -> "N"
                PieceType.PAWN -> "P"
            }
            if (color == PieceColor.WHITE) letter else letter.lowercase()
        }
    }
}

data class Position(val row: Int, val col: Int) {
    fun isValid() = row in 0..7 && col in 0..7
    fun algebraic(): String {
        val fileChar = ('a'.toInt() + col).toChar()
        val rankChar = ('8'.toInt() - row).toChar()
        return "$fileChar$rankChar"
    }

    companion object {
        fun fromAlgebraic(s: String): Position? {
            if (s.length < 2) return null
            val col = s[0] - 'a'
            val row = '8' - s[1]
            val pos = Position(row, col)
            return if (pos.isValid()) pos else null
        }
    }
}
