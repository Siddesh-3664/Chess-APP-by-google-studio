package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_records")
data class GameRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val gameMode: String,
    val player1: String,
    val player2: String,
    val result: String,
    val moves: String,
    val movesCount: Int
)
