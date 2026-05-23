package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ChessDatabase
import com.example.data.GameRecord
import com.example.data.GameRepository
import com.example.engine.*
import com.example.gemini.GeminiClient
import com.example.network.ChessNetworkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    enum class Screen {
        HOME, PLAY, HISTORY, NETWORK_SETUP
    }

    enum class Mode(val label: String) {
        PASS_AND_PLAY("Pass & Play (Local)"),
        BOT_EASY("Easy Bot (ELO ~800)"),
        BOT_MEDIUM("Medium Bot (ELO ~1500)"),
        BOT_HARD("Hard Bot (ELO ~2200)"),
        BOT_GEMINI("Gemini AI (Chatbot opponent)"),
        ONLINE_MATCHMAKING("Online Matchmaker"),
        NETWORK_HOST("Local Host Match"),
        NETWORK_GUEST("Local Join Match")
    }

    private val database = ChessDatabase.getDatabase(application)
    private val repository = GameRepository(database.gameDao())

    val gameHistory = repository.allGames.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val networkManager = ChessNetworkManager()

    // Screen State
    private val _currentScreen = MutableStateFlow(Screen.HOME)
    val currentScreen = _currentScreen.asStateFlow()

    // Game Mode State
    private val _gameMode = MutableStateFlow(Mode.PASS_AND_PLAY)
    val gameMode = _gameMode.asStateFlow()

    // Active Chess Logic
    val chessBoard = ChessBoard()
    private val _boardState = MutableStateFlow<Array<Array<ChessPiece?>>>(chessBoard.copyGrid())
    val boardState = _boardState.asStateFlow()

    private val _selectedPosition = MutableStateFlow<Position?>(null)
    val selectedPosition = _selectedPosition.asStateFlow()

    private val _validMoves = MutableStateFlow<List<Position>>(emptyList())
    val validMoves = _validMoves.asStateFlow()

    private val _whiteTurn = MutableStateFlow(true)
    val whiteTurn = _whiteTurn.asStateFlow()

    private val _isCheck = MutableStateFlow(false)
    val isCheck = _isCheck.asStateFlow()

    private val _gameCompleted = MutableStateFlow(false)
    val gameCompleted = _gameCompleted.asStateFlow()

    private val _winner = MutableStateFlow<String?>(null) // "White", "Black", "Draw"
    val winner = _winner.asStateFlow()

    private val _statusMessage = MutableStateFlow("White's Turn")
    val statusMessage = _statusMessage.asStateFlow()

    // Captured pieces
    private val _capturedByWhite = MutableStateFlow<List<ChessPiece>>(emptyList())
    val capturedByWhite = _capturedByWhite.asStateFlow()

    private val _capturedByBlack = MutableStateFlow<List<ChessPiece>>(emptyList())
    val capturedByBlack = _capturedByBlack.asStateFlow()

    // Game Logs
    private val _gameMovesLog = MutableStateFlow<List<String>>(emptyList())
    val gameMovesLog = _gameMovesLog.asStateFlow()

    // Gemini Chat Bubble
    private val _geminiBanter = MutableStateFlow<String?>(null)
    val geminiBanter = _geminiBanter.asStateFlow()

    private val _isGeminiLoading = MutableStateFlow(false)
    val isGeminiLoading = _isGeminiLoading.asStateFlow()

    // Clocks
    private val _timerEnabled = MutableStateFlow(true)
    val timerEnabled = _timerEnabled.asStateFlow()

    private val _whiteTime = MutableStateFlow(600) // 10 minutes (600 seconds)
    val whiteTime = _whiteTime.asStateFlow()

    private val _blackTime = MutableStateFlow(600)
    val blackTime = _blackTime.asStateFlow()

    private var timerJob: Job? = null

    // Network configurations
    private val _hostIpAddress = MutableStateFlow("")
    val hostIpAddress = _hostIpAddress.asStateFlow()

    // Highlighted last move for better visual UX
    private val _lastMove = MutableStateFlow<Pair<Position, Position>?>(null)
    val lastMove = _lastMove.asStateFlow()

    // Custom Board Theme index
    private val _boardThemeIndex = MutableStateFlow(0)
    val boardThemeIndex = _boardThemeIndex.asStateFlow()

    // User ELO rating in SharedPreferences (Career rating)
    private val _userElo = MutableStateFlow(1200)
    val userElo = _userElo.asStateFlow()

    // Matchmaking simulated states
    private val _isSearchingOpponent = MutableStateFlow(false)
    val isSearchingOpponent = _isSearchingOpponent.asStateFlow()

    private val _matchedOpponentName = MutableStateFlow("")
    val matchedOpponentName = _matchedOpponentName.asStateFlow()

    private val _matchedOpponentElo = MutableStateFlow(1200)
    val matchedOpponentElo = _matchedOpponentElo.asStateFlow()

    private val _matchedOpponentAvatar = MutableStateFlow("♟")
    val matchedOpponentAvatar = _matchedOpponentAvatar.asStateFlow()

    init {
        _hostIpAddress.value = networkManager.getLocalIpAddress()
        _userElo.value = getUserEloFromPrefs()
        _boardThemeIndex.value = getUserThemeIndexFromPrefs()
        
        // Listen to networking events
        networkManager.onMoveReceived = { from, to ->
            makeMoveLocally(from, to, sentOverNetwork = false)
        }
        networkManager.onResetReceived = {
            resetActiveGame(triggerNetworkReset = false)
        }
    }

    private fun getUserEloFromPrefs(): Int {
        val prefs = getApplication<Application>().getSharedPreferences("chess_app_prefs", android.content.Context.MODE_PRIVATE)
        return prefs.getInt("user_elo", 1200)
    }

    private fun updateUserEloInPrefs(newElo: Int) {
        val prefs = getApplication<Application>().getSharedPreferences("chess_app_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putInt("user_elo", newElo).apply()
        _userElo.value = newElo
    }

    private fun getUserThemeIndexFromPrefs(): Int {
        val prefs = getApplication<Application>().getSharedPreferences("chess_app_prefs", android.content.Context.MODE_PRIVATE)
        return prefs.getInt("board_theme_index", 0)
    }

    fun updateThemeIndex(index: Int) {
        val prefs = getApplication<Application>().getSharedPreferences("chess_app_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putInt("board_theme_index", index).apply()
        _boardThemeIndex.value = index
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
        if (screen == Screen.HOME && _gameMode.value.name.startsWith("NETWORK")) {
            networkManager.disconnect()
        }
    }

    fun selectModeAndStart(mode: Mode, initialTimeSeconds: Int = 600) {
        _gameMode.value = mode
        _whiteTime.value = initialTimeSeconds
        _blackTime.value = initialTimeSeconds
        _timerEnabled.value = initialTimeSeconds > 0

        if (mode == Mode.NETWORK_HOST) {
            networkManager.hostGame()
            _currentScreen.value = Screen.NETWORK_SETUP
        } else if (mode == Mode.NETWORK_GUEST) {
            _currentScreen.value = Screen.NETWORK_SETUP
        } else if (mode == Mode.ONLINE_MATCHMAKING) {
            startOnlineMatchmaking()
        } else {
            // Offline game
            resetActiveGame()
            _currentScreen.value = Screen.PLAY
        }
    }

    private fun startOnlineMatchmaking() {
        _isSearchingOpponent.value = true
        _currentScreen.value = Screen.NETWORK_SETUP

        viewModelScope.launch {
            // Simulated matchmaking search duration
            delay(2800)
            
            // Randomly pick unique chessmaster profile
            val names = listOf(
                "KasparovFan", "MagnusSmurf", "QueenSlayer", "HikaruNami", "Andrea_Chess", 
                "BotezGambit", "AlphaZeroJr", "EnPassantPrince", "Rook_n_Roll", "Checkmate_Champs"
            )
            val flags = listOf("🇺🇸", "🇬🇧", "🇮🇳", "🇳🇴", "🇨🇦", "🇩🇪", "🇫🇷", "🇯🇵", "🇧🇷")
            val avatars = listOf("♞", "♝", "♜", "♛", "♟", "♚")
            
            val baseRating = _userElo.value
            val opponentRating = (baseRating + Random.nextInt(-100, 120)).coerceIn(800, 2800)
            val opponentName = "${flags.random()} ${names.random()}"
            val opponentAvatar = avatars.random()
            
            _matchedOpponentName.value = opponentName
            _matchedOpponentElo.value = opponentRating
            _matchedOpponentAvatar.value = opponentAvatar
            _isSearchingOpponent.value = false
            
            // Start game
            resetActiveGame()
            _currentScreen.value = Screen.PLAY
            
            // Welcome Greeting
            delay(1000)
            networkManager.injectSimulatedChat(opponentName, "Good luck! Let's have a great match 🤝")
        }
    }

    fun joinNetworkGame(ip: String) {
        if (ip.isNotBlank()) {
            networkManager.joinGame(ip)
            viewModelScope.launch {
                networkManager.connectionState.collect { connectionState ->
                    if (connectionState == ChessNetworkManager.State.CONNECTED) {
                        resetActiveGame(triggerNetworkReset = false)
                        _currentScreen.value = Screen.PLAY
                    }
                }
            }
        }
    }

    fun resetActiveGame(triggerNetworkReset: Boolean = true) {
        chessBoard.reset()
        _boardState.value = chessBoard.copyGrid()
        _selectedPosition.value = null
        _validMoves.value = emptyList()
        _lastMove.value = null
        _whiteTurn.value = true
        _isCheck.value = false
        _gameCompleted.value = false
        _winner.value = null
        _capturedByWhite.value = emptyList()
        _capturedByBlack.value = emptyList()
        _gameMovesLog.value = emptyList()
        _geminiBanter.value = if (_gameMode.value == Mode.BOT_GEMINI) "Ready to lose to AI?" else null
        _statusMessage.value = "White's Turn"

        // Clocks reset
        _whiteTime.value = if (_timerEnabled.value) 600 else 0
        _blackTime.value = if (_timerEnabled.value) 600 else 0

        if (triggerNetworkReset && _gameMode.value.name.startsWith("NETWORK")) {
            networkManager.sendReset()
        }

        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        if (!_timerEnabled.value) return

        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (!_gameCompleted.value) {
                    if (_whiteTurn.value) {
                        if (_whiteTime.value > 0) {
                            _whiteTime.value -= 1
                            if (_whiteTime.value == 0) {
                                completeGame("BlackWins", "Time Out")
                            }
                        }
                    } else {
                        if (_blackTime.value > 0) {
                            _blackTime.value -= 1
                            if (_blackTime.value == 0) {
                                completeGame("WhiteWins", "Time Out")
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        networkManager.disconnect()
    }

    fun selectCell(pos: Position) {
        if (_gameCompleted.value) return
        
        // Block interaction if it is network and it is not our turn
        if (_gameMode.value == Mode.NETWORK_HOST && !_whiteTurn.value) return
        if (_gameMode.value == Mode.NETWORK_GUEST && _whiteTurn.value) return

        // Block interaction if bot is thinking
        if (!_whiteTurn.value && (_gameMode.value.name.startsWith("BOT") || _gameMode.value == Mode.ONLINE_MATCHMAKING)) return

        val clickedPiece = chessBoard.getPieceAt(pos)
        val selected = _selectedPosition.value

        if (selected == null) {
            // Select piece
            if (clickedPiece != null && (clickedPiece.color == PieceColor.WHITE) == _whiteTurn.value) {
                _selectedPosition.value = pos
                _validMoves.value = chessBoard.getLegalMoves(pos)
            }
        } else {
            if (pos in _validMoves.value) {
                // Execute valid move
                makeMoveLocally(selected, pos)
            } else {
                // Change selection
                if (clickedPiece != null && (clickedPiece.color == PieceColor.WHITE) == _whiteTurn.value) {
                    _selectedPosition.value = pos
                    _validMoves.value = chessBoard.getLegalMoves(pos)
                } else {
                    _selectedPosition.value = null
                    _validMoves.value = emptyList()
                }
            }
        }
    }

    // Handles actual coordinates movements
    private fun makeMoveLocally(from: Position, to: Position, sentOverNetwork: Boolean = true) {
        val movingPiece = chessBoard.getPieceAt(from) ?: return
        val targetPiece = chessBoard.getPieceAt(to)

        val success = chessBoard.makeMove(from, to)
        if (success) {
            _lastMove.value = Pair(from, to)
            // Log move
            val moveLog = "${movingPiece.getSymbol(preferUnicode = false)}${from.algebraic()} -> ${to.algebraic()}"
            val logs = _gameMovesLog.value.toMutableList()
            logs.add(moveLog)
            _gameMovesLog.value = logs

            // Capture logic
            if (targetPiece != null) {
                if (movingPiece.color == PieceColor.WHITE) {
                    val captured = _capturedByWhite.value.toMutableList()
                    captured.add(targetPiece)
                    _capturedByWhite.value = captured
                } else {
                    val captured = _capturedByBlack.value.toMutableList()
                    captured.add(targetPiece)
                    _capturedByBlack.value = captured
                }
            }

            // Sync with board UI
            _boardState.value = chessBoard.copyGrid()
            _selectedPosition.value = null
            _validMoves.value = emptyList()

            // Transmit changes through socket backend
            if (sentOverNetwork && _gameMode.value.name.startsWith("NETWORK")) {
                networkManager.sendMove(from, to)
            }

            // Game end check
            val nextColor = movingPiece.color.opponent()
            _whiteTurn.value = nextColor == PieceColor.WHITE
            
            val isNextInCheck = chessBoard.isKingInCheck(nextColor)
            _isCheck.value = isNextInCheck
            
            val hasMoves = chessBoard.hasAnyLegalMoves(nextColor)

            if (!hasMoves) {
                if (isNextInCheck) {
                    val win = if (movingPiece.color == PieceColor.WHITE) "White" else "Black"
                    completeGame(win, "Checkmate")
                } else {
                    completeGame("Draw", "Stalemate")
                }
            } else {
                _statusMessage.value = if (_whiteTurn.value) "White's Turn" else "Black's Turn"
                if (isNextInCheck) {
                    _statusMessage.value += " (Check!)"
                }

                // Opponent move trigger
                val triggerOpponentMove = !(_whiteTurn.value) && (_gameMode.value.name.startsWith("BOT") || _gameMode.value == Mode.ONLINE_MATCHMAKING)
                if (triggerOpponentMove) {
                    triggerBotMovement()
                }
            }
        }
    }

    private fun triggerBotMovement() {
        val currentMode = _gameMode.value
        viewModelScope.launch {
            delay(500) // realistic wait
            val move = withContext(Dispatchers.Default) {
                when (currentMode) {
                    Mode.BOT_EASY -> ChessEngine.getEasyBotMove(chessBoard, PieceColor.BLACK)
                    Mode.BOT_MEDIUM -> ChessEngine.getMediumBotMove(chessBoard, PieceColor.BLACK)
                    Mode.BOT_HARD -> ChessEngine.getHardBotMove(chessBoard, PieceColor.BLACK)
                    Mode.ONLINE_MATCHMAKING -> {
                        val opponentElo = _matchedOpponentElo.value
                        when {
                            opponentElo < 1200 -> ChessEngine.getEasyBotMove(chessBoard, PieceColor.BLACK)
                            opponentElo < 1800 -> ChessEngine.getMediumBotMove(chessBoard, PieceColor.BLACK)
                            else -> ChessEngine.getHardBotMove(chessBoard, PieceColor.BLACK)
                        }
                    }
                    else -> null
                }
            }
            if (move != null) {
                makeMoveLocally(move.first, move.second)
                if (currentMode == Mode.ONLINE_MATCHMAKING && Random.nextFloat() < 0.22f) {
                    simulateOpponentChat()
                }
            } else if (currentMode == Mode.BOT_GEMINI) {
                triggerGeminiAiMove()
            }
        }
    }

    private fun simulateOpponentChat() {
        val banter = listOf(
            "Nice move!", "Ah, a classic opening strategy.", "You play very defensively.",
            "Let's see if you can protect your king!", "Splendid piece structure there.",
            "En passant on your mind? 😄", "This is getting highly tactical!", "Phew, close one!",
            "Good game so far!"
        )
        viewModelScope.launch {
            delay(Random.nextLong(600, 1800))
            networkManager.injectSimulatedChat(_matchedOpponentName.value, banter.random())
        }
    }

    private suspend fun triggerGeminiAiMove() {
        _isGeminiLoading.value = true
        _geminiBanter.value = "Contemplating the board universe..."
        
        // Get all legal moves for Black
        val blackLegalMoves = ChessEngine.getAllLegalMoves(chessBoard, PieceColor.BLACK)
        if (blackLegalMoves.isEmpty()) {
            _isGeminiLoading.value = false
            return
        }

        // Convert current chess layout into static string
        val serializedBoard = chessBoard.serialize().joinToString("\n") { row ->
            row.joinToString(" ") { if (it.isEmpty()) "." else it }
        }

        val gameExcerpt = _gameMovesLog.value.takeLast(10).joinToString(", ")

        val apiKey = BuildConfig.GEMINI_API_KEY
        val hasKey = apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY"

        var geminiRes: com.example.gemini.GeminiChessResult? = null

        if (hasKey) {
            geminiRes = withContext(Dispatchers.IO) {
                GeminiClient.getGeminiMoveAndBanter(serializedBoard, blackLegalMoves, gameExcerpt, apiKey)
            }
        }

        _isGeminiLoading.value = false

        if (geminiRes != null) {
            val index = geminiRes.selectedMoveIndex
            val securedIndex = if (index in blackLegalMoves.indices) index else 0
            val move = blackLegalMoves[securedIndex]
            
            _geminiBanter.value = geminiRes.comment
            delay(1500) // Let player read banter
            makeMoveLocally(move.first, move.second)
        } else {
            // Local fallback
            val fallbackMsg = if (!hasKey) {
                "My neural network is offline (Missing Gemini API Key!). Proceeding with offline calculations..."
            } else {
                "Fascinating complexity. Let me formulate a quick reply!"
            }
            _geminiBanter.value = fallbackMsg
            delay(1500)
            val move = withContext(Dispatchers.Default) {
                ChessEngine.getMediumBotMove(chessBoard, PieceColor.BLACK)
            }
            if (move != null) {
                makeMoveLocally(move.first, move.second)
            }
        }
    }

    private fun completeGame(resultWinner: String, reason: String) {
        _gameCompleted.value = true
        _winner.value = resultWinner
        timerJob?.cancel()

        adjustEloAfterGame(resultWinner)

        val p1 = if (_gameMode.value == Mode.NETWORK_GUEST) "Guest (You)" else "Host (You)"
        val p2 = when (_gameMode.value) {
            Mode.PASS_AND_PLAY -> "Local Guest"
            Mode.BOT_EASY -> "Easy Bot (ELO ~800)"
            Mode.BOT_MEDIUM -> "Medium Bot (ELO ~1500)"
            Mode.BOT_HARD -> "Hard Bot (ELO ~2200)"
            Mode.BOT_GEMINI -> "Gemini Chatbot"
            Mode.ONLINE_MATCHMAKING -> _matchedOpponentName.value
            Mode.NETWORK_HOST -> "Guest Friend"
            Mode.NETWORK_GUEST -> "Host Friend"
        }

        val resultText = when (resultWinner) {
            "White" -> "White Won by $reason"
            "Black" -> "Black Won by $reason"
            else -> "Draw by $reason"
        }

        _statusMessage.value = "Game Over! $resultText"

        // Persist game log
        viewModelScope.launch(Dispatchers.IO) {
            val record = GameRecord(
                gameMode = _gameMode.value.label,
                player1 = p1,
                player2 = p2,
                result = resultText,
                moves = _gameMovesLog.value.joinToString(","),
                movesCount = _gameMovesLog.value.size
            )
            repository.insertGame(record)
        }
    }

    private fun adjustEloAfterGame(winner: String) {
        val current = _userElo.value
        val opponentElo = when (_gameMode.value) {
            Mode.BOT_EASY -> 800
            Mode.BOT_MEDIUM -> 1500
            Mode.BOT_HARD -> 2200
            Mode.BOT_GEMINI -> 1800
            Mode.ONLINE_MATCHMAKING -> _matchedOpponentElo.value
            else -> return // Pass & Play or direct Friends doesn't affect Career Rank
        }

        val actualScore = when {
            winner.contains("White") -> 1.0  // Player is always white side (P1) in Bot matches
            winner.contains("Black") -> 0.0
            else -> 0.5
        }
        
        // Standard ELO equation
        val expectedScore = 1.0 / (1.0 + Math.pow(10.0, (opponentElo - current).toDouble() / 400.0))
        val kFactor = 32
        val newElo = (current + kFactor * (actualScore - expectedScore)).toInt().coerceIn(100, 3000)
        
        updateUserEloInPrefs(newElo)
    }

    // Erases historic game data
    fun clearDatabaseHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
        }
    }
}
