package com.example.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameDao: GameDao) {
    val allGames: Flow<List<GameRecord>> = gameDao.getAllGames()
    val gamesCount: Flow<Int> = gameDao.getGamesCount()

    suspend fun insertGame(gameRecord: GameRecord) {
        gameDao.insertGame(gameRecord)
    }

    suspend fun clearHistory() {
        gameDao.clearHistory()
    }
}
