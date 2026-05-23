package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ChessPiece
import com.example.engine.PieceColor
import com.example.engine.PieceType
import com.example.engine.Position
import com.example.network.ChessNetworkManager
import com.example.viewmodel.ChessViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import java.text.SimpleDateFormat
import java.util.*

// --- PROFESSIONAL POLISH M3 PURPLE LIGHT THEME PALETTE ---
val SpaceBackground = Color(0xFFFEF7FF)
val DeepSlate = Color(0xFFF3EDF7)
val WarmGold = Color(0xFF6750A4)               // M3 Primary Purple
val DeepGold = Color(0xFF21005D)               // Deep dark purple
val SoftBone = Color(0xFF1D1B20)               // On Background Dark Grey/Black
val GlossyDarkPiece = Color(0xFF381E72)
val LightSquare = Color(0xFFF3EDF7)
val DarkSquare = Color(0xFF7A62B8)
val AccentTeal = Color(0xFF006A6A)
val ErrorCrimson = Color(0xFFBA1A1A)
val ContainerPurple = Color(0xFFEADDFF)        // Light primary container
val OnContainerPurple = Color(0xFF21005D)
val BorderColor = Color(0xFFCAC4D0)            // Cool gray outline border

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChessApp(viewModel: ChessViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = SpaceBackground
    ) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                ChessViewModel.Screen.HOME -> HomeScreen(viewModel)
                ChessViewModel.Screen.PLAY -> PlayScreen(viewModel)
                ChessViewModel.Screen.HISTORY -> HistoryScreen(viewModel)
                ChessViewModel.Screen.NETWORK_SETUP -> NetworkSetupScreen(viewModel)
            }
        }
    }
}

// --- HOME SCREEN DISPLAY ---
@Composable
fun HomeScreen(viewModel: ChessViewModel) {
    val games by viewModel.gameHistory.collectAsState()
    val userElo by viewModel.userElo.collectAsState()
    val totalGames = games.size
    val whiteWins = games.count { it.result.contains("White Won") }
    val blackWins = games.count { it.result.contains("Black Won") }
    val draws = games.count { it.result.contains("Draw") }

    Scaffold(
        containerColor = SpaceBackground,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(androidx.compose.foundation.rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            brush = Brush.verticalGradient(listOf(WarmGold, Color(0xFF7A62B8))),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "♞",
                        fontSize = 44.sp,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "CHESS MIND",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepGold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Minimal. Modern. Beautifully Intelligent.",
                    fontSize = 13.sp,
                    color = SoftBone.copy(alpha = 0.6f)
                )
            }

            // Stats Block Card (Primary Container Color style)
            Card(
                colors = CardDefaults.cardColors(containerColor = ContainerPurple),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PERFORMANCE LEDGER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepGold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👑 CAREER RANK: ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentTeal
                        )
                        Text(
                            text = "$userElo ELO",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftBone
                        )
                    }

                    HorizontalDivider(color = BorderColor.copy(alpha = 0.3f), modifier = Modifier.padding(bottom = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StatItem(label = "Matches", valText = totalGames.toString())
                        StatItem(label = "White Wins", valText = whiteWins.toString())
                        StatItem(label = "Black Wins", valText = blackWins.toString())
                        StatItem(label = "Stalemates", valText = draws.toString())
                    }
                }
            }

            // Play Mode Triggers
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeButton(
                    title = "Find Online Opponent",
                    subtitle = "Real-time matchmaking & dynamic chat replies",
                    icon = Icons.Default.Public,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.ONLINE_MATCHMAKING) }
                )
                ModeButton(
                    title = "In Person Match (Local)",
                    subtitle = "Classic chess with dynamic turn timers",
                    icon = Icons.Default.People,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.PASS_AND_PLAY) }
                )
                ModeButton(
                    title = "vs Easy Bot",
                    subtitle = "Moderate blunders, fast play (ELO ~800)",
                    icon = Icons.Default.SportsEsports,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.BOT_EASY) }
                )
                ModeButton(
                    title = "vs Medium Bot",
                    subtitle = "Solid tactical & positional play (ELO ~1500)",
                    icon = Icons.Default.Memory,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.BOT_MEDIUM) }
                )
                ModeButton(
                    title = "vs Hard Bot",
                    subtitle = "Alpha-beta pruning with PST parameters (ELO ~2200)",
                    icon = Icons.Default.AddModerator,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.BOT_HARD) }
                )
                ModeButton(
                    title = "vs Gemini Chessmaster (AI)",
                    subtitle = "Conversational model with visual strategic planning",
                    icon = Icons.Default.AutoAwesome,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.BOT_GEMINI) }
                )
                ModeButton(
                    title = "Invite Friends Host (Local Sockets)",
                    subtitle = "Create local matching server over Wi-Fi",
                    icon = Icons.Default.CellTower,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.NETWORK_HOST) }
                )
                ModeButton(
                    title = "Invite Friends Join (Local Sockets)",
                    subtitle = "Connect to friend server over Wi-Fi",
                    icon = Icons.Default.Wifi,
                    onClick = { viewModel.selectModeAndStart(ChessViewModel.Mode.NETWORK_GUEST) }
                )
            }

            // Footer Control
            Button(
                onClick = { viewModel.navigateTo(ChessViewModel.Screen.HISTORY) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepSlate),
                border = BorderStroke(1.dp, BorderColor),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "History",
                    tint = WarmGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("GAME ARCHIVES (ROOM DATABASE)", color = DeepGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StatItem(label: String, valText: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valText, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DeepGold)
        Text(label, fontSize = 10.sp, color = DeepGold.copy(alpha = 0.65f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeButton(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = DeepSlate),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, BorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(ContainerPurple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = DeepGold, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SoftBone)
                Text(subtitle, fontSize = 11.sp, color = SoftBone.copy(alpha = 0.6f))
            }
            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = SoftBone.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
        }
    }
}

// --- CHESSBOARD & GAMEPLAY SCREEN ---
@Composable
fun PlayScreen(viewModel: ChessViewModel) {
    val board by viewModel.boardState.collectAsState()
    val selectedPos by viewModel.selectedPosition.collectAsState()
    val legalMoves by viewModel.validMoves.collectAsState()
    val isWhiteTurn by viewModel.whiteTurn.collectAsState()
    val isCheck by viewModel.isCheck.collectAsState()
    val gameMode by viewModel.gameMode.collectAsState()
    val status by viewModel.statusMessage.collectAsState()
    val gameCompleted by viewModel.gameCompleted.collectAsState()
    val winner by viewModel.winner.collectAsState()

    val capturedByWhite by viewModel.capturedByWhite.collectAsState()
    val capturedByBlack by viewModel.capturedByBlack.collectAsState()

    val whiteSeconds by viewModel.whiteTime.collectAsState()
    val blackSeconds by viewModel.blackTime.collectAsState()
    val timerEnabled by viewModel.timerEnabled.collectAsState()

    val geminiBanter by viewModel.geminiBanter.collectAsState()
    val isGeminiThinking by viewModel.isGeminiLoading.collectAsState()

    val movesHistory by viewModel.gameMovesLog.collectAsState()

    val matchedOpponentName by viewModel.matchedOpponentName.collectAsState()
    val matchedOpponentElo by viewModel.matchedOpponentElo.collectAsState()
    val matchedOpponentAvatar by viewModel.matchedOpponentAvatar.collectAsState()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        containerColor = SpaceBackground,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Action Line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.navigateTo(ChessViewModel.Screen.HOME) }) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = DeepGold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = gameMode.label.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmGold,
                        letterSpacing = 1.sp
                    )
                    Text(status, fontSize = 13.sp, color = SoftBone.copy(alpha = 0.8f))
                }
                IconButton(onClick = { viewModel.resetActiveGame() }) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset Game", tint = DeepGold)
                }
            }

            // CHESS PLAYERS TIMELINES (Black Player)
            PlayerBadgeCard(
                name = if (gameMode == ChessViewModel.Mode.NETWORK_GUEST) "Host (White)" else if (gameMode == ChessViewModel.Mode.PASS_AND_PLAY) "Guest Player" else if (gameMode == ChessViewModel.Mode.ONLINE_MATCHMAKING) "$matchedOpponentName ($matchedOpponentElo ELO)" else getOpponentName(gameMode),
                isMyTurn = !isWhiteTurn && !gameCompleted,
                captured = capturedByWhite, // pieces White captured (so Black lost them)
                secondsLeft = blackSeconds,
                timerEnabled = timerEnabled,
                avatarPiece = if (gameMode == ChessViewModel.Mode.ONLINE_MATCHMAKING) matchedOpponentAvatar else "♞"
            )

            // Gemini Dialogue Chat bubble
            if (gameMode == ChessViewModel.Mode.BOT_GEMINI) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(64.dp)
                        .background(ContainerPurple, RoundedCornerShape(16.dp))
                        .border(
                            1.dp,
                            if (isGeminiThinking) AccentTeal else WarmGold.copy(alpha = 0.4f),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    if (isGeminiThinking) AccentTeal.copy(alpha = 0.15f) else WarmGold.copy(alpha = 0.15f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "♊",
                                fontSize = 18.sp,
                                color = if (isGeminiThinking) AccentTeal else DeepGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GEMINI COACH COMMENTARY",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isGeminiThinking) AccentTeal else DeepGold,
                                letterSpacing = 1.sp
                            )
                            if (isGeminiThinking) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Analyzing chessboard strategies...", fontSize = 11.sp, color = OnContainerPurple.copy(alpha = 0.7f))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    LinearProgressIndicator(
                                        modifier = Modifier.width(32.dp).height(2.dp),
                                        color = AccentTeal,
                                        trackColor = Color.Transparent
                                    )
                                }
                            } else {
                                Text(
                                    text = geminiBanter ?: "Make your opening gambit!",
                                    fontSize = 11.sp,
                                    color = OnContainerPurple,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            val themeIndex by viewModel.boardThemeIndex.collectAsState()
            val lastMove by viewModel.lastMove.collectAsState()

            // CHESSBOARD DRAWING
            ChessBoardGrid(
                board = board,
                selectedPos = selectedPos,
                legalMoves = legalMoves,
                isCheck = isCheck,
                lastMove = lastMove,
                themeIndex = themeIndex,
                onSquareClick = { viewModel.selectCell(it) }
            )

            // BEAUTIFUL INTERACTIVE THEME SELECTOR PILLS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BOARD THEME:  ",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftBone.copy(alpha = 0.6f),
                    letterSpacing = 0.5.sp
                )
                ChessBoardThemes.forEachIndexed { idx, theme ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(24.dp)
                            .background(
                                color = if (themeIndex == idx) theme.border else Color.Transparent,
                                shape = CircleShape
                            )
                            .border(
                                width = if (themeIndex == idx) 1.5.dp else 1.dp,
                                color = if (themeIndex == idx) theme.accent else BorderColor.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .clickable { viewModel.updateThemeIndex(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(theme.lightSquare))
                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(theme.darkSquare))
                        }
                    }
                }
            }

            // CHESS PLAYERS TIMELINES (White Player)
            PlayerBadgeCard(
                name = if (gameMode == ChessViewModel.Mode.NETWORK_GUEST) "Guest (You)" else "Host / White (You)",
                isMyTurn = isWhiteTurn && !gameCompleted,
                captured = capturedByBlack,
                secondsLeft = whiteSeconds,
                timerEnabled = timerEnabled,
                avatarPiece = "♘"
            )

            // Dynamic Moves History or Live Chat collapsible layout card
            var activeTab by remember { mutableStateOf(0) } // 0 = Moves Log, 1 = Live Chat Banter
            val chatMessages by viewModel.networkManager.chatMessages.collectAsState()
            var chatInputText by remember { mutableStateOf("") }

            Card(
                colors = CardDefaults.cardColors(containerColor = DeepSlate),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(138.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    // Small Tabs Indicator
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MOVE RECOGNIZED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeTab == 0) WarmGold else SoftBone.copy(alpha = 0.4f),
                            modifier = Modifier.clickable { activeTab = 0 }
                        )
                        if (gameMode.name.startsWith("NETWORK") || gameMode == ChessViewModel.Mode.ONLINE_MATCHMAKING) {
                            Box(modifier = Modifier.clickable { activeTab = 1 }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "LIVE CHAT BANTER",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (activeTab == 1) WarmGold else SoftBone.copy(alpha = 0.4f)
                                    )
                                    if (chatMessages.isNotEmpty() && activeTab == 0) {
                                        Box(
                                            modifier = Modifier
                                                .padding(start = 4.dp)
                                                .size(6.dp)
                                                .background(AccentTeal, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = BorderColor.copy(alpha = 0.3f), modifier = Modifier.padding(bottom = 8.dp))

                    if (activeTab == 0) {
                        // Move log display
                        if (movesHistory.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No moves logged yet. Let's make an opening!", fontSize = 11.sp, color = SoftBone.copy(alpha = 0.5f))
                            }
                        } else {
                            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(movesHistory.size) { index ->
                                    val log = movesHistory[index]
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = ContainerPurple.copy(alpha = 0.3f)),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.15f))
                                    ) {
                                        Text(
                                            text = "${index + 1}. $log",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            color = SoftBone,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Live Chat Messages & Sending layout
                        Column(modifier = Modifier.fillMaxSize()) {
                            androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 4.dp),
                                reverseLayout = true
                            ) {
                                items(chatMessages.asReversed()) { msg ->
                                    val (sender, text) = msg
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                        horizontalArrangement = if (sender == "You") Arrangement.End else Arrangement.Start
                                    ) {
                                        Column(
                                            horizontalAlignment = if (sender == "You") Alignment.End else Alignment.Start
                                        ) {
                                            Text(
                                                text = sender,
                                                fontSize = 8.sp,
                                                color = if (sender == "You") WarmGold else AccentTeal,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Card(
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (sender == "You") ContainerPurple else SpaceBackground
                                                ),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = text,
                                                    fontSize = 10.sp,
                                                    color = SoftBone,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.foundation.text.BasicTextField(
                                    value = chatInputText,
                                    onValueChange = { chatInputText = it },
                                    textStyle = LocalTextStyle.current.copy(color = SoftBone, fontSize = 11.sp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(SpaceBackground, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(WarmGold)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        if (chatInputText.isNotBlank()) {
                                            viewModel.networkManager.sendChat(chatInputText)
                                            
                                            // Simulated quick replies during matchmaking
                                            if (gameMode == ChessViewModel.Mode.ONLINE_MATCHMAKING) {
                                                coroutineScope.launch {
                                                    delay(Random.nextLong(1500, 3000))
                                                    val replies = listOf(
                                                        "Nice move! Good game 🤝", "Haha, indeed!", "Let's see who is smarter!",
                                                        "Ooh, sharp comment!", "Focusing now!"
                                                    )
                                                    viewModel.networkManager.injectSimulatedChat(matchedOpponentName, replies.random())
                                                }
                                            }
                                            
                                            chatInputText = ""
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = "Send Chat",
                                        tint = WarmGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal dialog trigger for Game Done
    if (gameCompleted) {
        AlertDialog(
            onDismissRequest = { viewModel.resetActiveGame() },
            title = { Text("Match Concluded", color = WarmGold, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = if (winner == "Draw") "The game ended in a draw." else "$winner Player is victorious!",
                        color = SoftBone,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "The records have been securely written locally to the ledger archives.",
                        color = SoftBone.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.resetActiveGame() },
                    colors = ButtonDefaults.buttonColors(containerColor = WarmGold)
                ) {
                    Text("PLAY RESTAGE", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.navigateTo(ChessViewModel.Screen.HOME) }) {
                    Text("MAIN DASHBOARD", color = DeepGold)
                }
            },
            containerColor = DeepSlate
        )
    }
}

private fun getOpponentName(mode: ChessViewModel.Mode): String {
    return when (mode) {
        ChessViewModel.Mode.PASS_AND_PLAY -> "Guest Player (In Person)"
        ChessViewModel.Mode.BOT_EASY -> "Easy Bot (ELO ~800)"
        ChessViewModel.Mode.BOT_MEDIUM -> "Medium Bot (ELO ~1500)"
        ChessViewModel.Mode.BOT_HARD -> "Hard Bot (ELO ~2200)"
        ChessViewModel.Mode.BOT_GEMINI -> "Gemini AI"
        ChessViewModel.Mode.ONLINE_MATCHMAKING -> "Online Chess Master"
        ChessViewModel.Mode.NETWORK_HOST -> "Friend (Disconnected)"
        ChessViewModel.Mode.NETWORK_GUEST -> "Friend (Disconnected)"
    }
}

@Composable
fun PlayerBadgeCard(
    name: String,
    isMyTurn: Boolean,
    captured: List<ChessPiece>,
    secondsLeft: Int,
    timerEnabled: Boolean,
    avatarPiece: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isMyTurn) ContainerPurple else DeepSlate
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (isMyTurn) WarmGold else BorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (isMyTurn) 4.dp else 0.dp, RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (isMyTurn) WarmGold.copy(alpha = 0.15f) else BorderColor.copy(alpha = 0.3f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = avatarPiece, fontSize = 22.sp, color = if (isMyTurn) DeepGold else SoftBone)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMyTurn) DeepGold else SoftBone
                    )
                    // Captured Pieces Visual representations
                    if (captured.isEmpty()) {
                        Text("No pieces captured", fontSize = 10.sp, color = SoftBone.copy(alpha = 0.5f))
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            captured.take(12).forEach { piece ->
                                Text(piece.getSymbol(preferUnicode = true), fontSize = 12.sp, color = SoftBone)
                            }
                            if (captured.size > 12) {
                                Text("+${captured.size - 12}", fontSize = 9.sp, color = DeepGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Timer Clock UI
            if (timerEnabled) {
                val mins = secondsLeft / 60
                val secs = secondsLeft % 60
                val timeString = String.format("%02d:%02d", mins, secs)
                
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isMyTurn) WarmGold else BorderColor.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = timeString,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMyTurn) Color.White else SoftBone,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

// BEAUTIFUL CHESSBOARD THEMES definitions
data class AppBoardTheme(
    val name: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val border: Color,
    val accent: Color
)

val ChessBoardThemes = listOf(
    AppBoardTheme(
        name = "Classic Emerald",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF769656), // Beautiful Olive Green (Chess.com style)
        border = Color(0xFF5E7D41),
        accent = Color(0xFF2C5E43)
    ),
    AppBoardTheme(
        name = "Walnut Wood",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863), // Rich wood brown
        border = Color(0xFF8C6442),
        accent = Color(0xFFFFCC00)
    ),
    AppBoardTheme(
        name = "Midnight Frost",
        lightSquare = Color(0xFFECEFF1),
        darkSquare = Color(0xFF5A738E), // Slate blue
        border = Color(0xFF3B4E61),
        accent = Color(0xFF00B0FF)
    ),
    AppBoardTheme(
        name = "Neon Cyberpunk",
        lightSquare = Color(0xFF2D142C),
        darkSquare = Color(0xFF1F0318), // Deep purple cyber wave
        border = Color(0xFFE23E57),
        accent = Color(0xFF00FFCC)
    )
)

private val filesList = listOf('a', 'b', 'c', 'd', 'e', 'f', 'g', 'h')

// 8x8 GRID CANVAS-OR-ROW COMPILED CHESSBOARD
@Composable
fun ChessBoardGrid(
    board: Array<Array<ChessPiece?>>,
    selectedPos: Position?,
    legalMoves: List<Position>,
    isCheck: Boolean,
    lastMove: Pair<Position, Position>?,
    themeIndex: Int,
    onSquareClick: (Position) -> Unit
) {
    val selectedTheme = ChessBoardThemes.getOrElse(themeIndex) { ChessBoardThemes[0] }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .border(2.5.dp, selectedTheme.border, RoundedCornerShape(24.dp))
            .background(selectedTheme.darkSquare)
    ) {
        val squareSize = maxWidth / 8

        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0..7) {
                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    for (col in 0..7) {
                        val pos = Position(row, col)
                        val piece = board[row][col]

                        val isSquareLight = (row + col) % 2 == 0
                        val normalColor = if (isSquareLight) selectedTheme.lightSquare else selectedTheme.darkSquare

                        // Determine highlights
                        val isSelected = selectedPos == pos
                        val isLegalTarget = pos in legalMoves
                        
                        // Last move highlight
                        val isLastMoveHighlight = lastMove != null && (pos == lastMove.first || pos == lastMove.second)

                        // Highlight checking King specifically
                        val isKingTileCheck = isCheck && piece?.type == com.example.engine.PieceType.KING && 
                            com.example.engine.ChessEngine.isKingInCheckMock(piece.color, board)

                        var tileColor = normalColor
                        if (isSelected) {
                            tileColor = tileColor.mix(selectedTheme.accent, 0.45f)
                        } else if (isLastMoveHighlight) {
                            tileColor = tileColor.mix(Color(0xFFFFF176), 0.35f) // Soft gold highlight for previous move trace
                        } else if (isKingTileCheck && isCheck) {
                            tileColor = tileColor.mix(ErrorCrimson, 0.4f) // Intense red alert for king in check
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(tileColor)
                                .border(
                                    if (isSelected) BorderStroke(1.8.dp, selectedTheme.accent) else BorderStroke(0.dp, Color.Transparent)
                                )
                                .clickable { onSquareClick(pos) },
                            contentAlignment = Alignment.Center
                        ) {
                            // Overlay nice crisp board coordinates (Professional Design)
                            if (col == 0) {
                                Text(
                                    text = "${8 - row}",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (isSquareLight) selectedTheme.darkSquare.copy(alpha = 0.85f) else selectedTheme.lightSquare.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 5.dp, top = 3.dp)
                                )
                            }
                            if (row == 7) {
                                Text(
                                    text = "${filesList[col]}",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (isSquareLight) selectedTheme.darkSquare.copy(alpha = 0.85f) else selectedTheme.lightSquare.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 5.dp, bottom = 3.dp)
                                )
                            }

                            // Draw Piece Visual
                            if (piece != null) {
                                ChessPieceVisualToken(piece = piece, size = squareSize - 6.dp)
                            }

                            // Draw Valid Move Indicators
                            if (isLegalTarget) {
                                val isCapture = piece != null
                                if (isCapture) {
                                    Box(
                                        modifier = Modifier
                                            .size(squareSize - 4.dp)
                                            .border(2.5.dp, ErrorCrimson, CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .background(AccentTeal, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Color Utility mixing for stylish designs
fun Color.mix(other: Color, power: Float): Color {
    val r = this.red + (other.red - this.red) * power
    val g = this.green + (other.green - this.green) * power
    val b = this.blue + (other.blue - this.blue) * power
    return Color(r, g, b, 1f)
}

@Composable
fun ChessPieceVisualToken(piece: ChessPiece, size: Dp) {
    val isWhite = piece.color == PieceColor.WHITE
    
    // Premium luxury wood, pearl, and obsidian slate gradients
    val backgroundBrush = if (isWhite) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFDF9), // Radiant Pearl White
                Color(0xFFF6EFEB), // Cool Warm-Ivory
                Color(0xFFEADBCE)  // Light Golden Walnut Grain
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF423B36), // Charcoal Walnut Tree Core
                Color(0xFF26211E), // Deep Wooden Bark
                Color(0xFF141110)  // Premium Polished Obsidian
            )
        )
    }

    // High quality metallic and timber tactile edges
    val borderStroke = if (isWhite) {
        BorderStroke(1.5.dp, Color(0xFFC0AFA2)) // Solid Mahogany Frame Outline
    } else {
        BorderStroke(1.5.dp, Color(0xFF8D6E63)) // Tactile Antique Bronze Rims
    }

    // High contrast polished solid silhouettes
    val symbolColor = if (isWhite) {
        Color(0xFF381A08) // Extreme deep vintage chocolate walnut shadow
    } else {
        Color(0xFFFFF1D6) // Radiant light creamy sunburst gold
    }

    Box(
        modifier = Modifier
            .size(size)
            .shadow(4.5.dp, CircleShape, clip = false)
            .background(brush = backgroundBrush, shape = CircleShape)
            .border(borderStroke, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // Inner delicate ring for craftsmanship details
        Box(
            modifier = Modifier
                .fillMaxSize(0.85f)
                .border(
                    width = 0.8.dp,
                    color = if (isWhite) Color(0x28381A08) else Color(0x22FFF1D6),
                    shape = CircleShape
                )
        )

        val symbolStr = when (piece.type) {
            PieceType.KING -> "♚"
            PieceType.QUEEN -> "♛"
            PieceType.ROOK -> "♜"
            PieceType.BISHOP -> "♝"
            PieceType.KNIGHT -> "♞"
            PieceType.PAWN -> "♟"
        }

        // Beautiful hand-pressed 3D letterpress alignment
        Box(contentAlignment = Alignment.Center) {
            // Drop-highlight underlay
            Text(
                text = symbolStr,
                fontSize = 25.sp,
                color = if (isWhite) Color(0xB2FFFFFF) else Color(0x66000000),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = 1.dp)
            )
            // Primary letterpress silhouette
            Text(
                text = symbolStr,
                fontSize = 25.sp,
                color = symbolColor,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

// --- NETWORK CLIENT/SERVER SETUP PORTAL ---
@Composable
fun NetworkSetupScreen(viewModel: ChessViewModel) {
    val connectionState by viewModel.networkManager.connectionState.collectAsState()
    val errorMessage by viewModel.networkManager.errorMessage.collectAsState()
    val hostIpAddress by viewModel.hostIpAddress.collectAsState()
    val gameMode by viewModel.gameMode.collectAsState()
    val isSearching by viewModel.isSearchingOpponent.collectAsState()

    var joinIpInput by remember { mutableStateOf("") } // standard string placeholder
    
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Scaffold(
        containerColor = SpaceBackground,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Action
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.navigateTo(ChessViewModel.Screen.HOME) }) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = DeepGold)
                }
                Text(
                    text = if (isSearching) "ONLINE MATCHMAKER PORTAL" else "LOCAL SOCKETS MATCHMAKER",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepGold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }

            // Connection State Actions Cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isSearching) {
                    // Matchmaker pulse visualization
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .background(ContainerPurple, CircleShape)
                            .border(2.dp, AccentTeal, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = WarmGold,
                            modifier = Modifier.size(100.dp),
                            strokeWidth = 3.dp
                        )
                        Text("📡", fontSize = 42.sp)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        "DISCOVERING COMPATIBLE OPPONENT...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmGold,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Connecting you with global Chessmasters...",
                        fontSize = 13.sp,
                        color = SoftBone.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Your rank matches: ${viewModel.userElo.value} ELO",
                        fontSize = 11.sp,
                        color = AccentTeal,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else if (gameMode == ChessViewModel.Mode.NETWORK_HOST) {
                    // Host Setup Display
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepSlate),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "YOUR HOST CONNECTIONS LEDGER",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepGold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                hostIpAddress,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = SoftBone,
                                fontFamily = FontFamily.Monospace
                            )
                            Text("Port: 8989 (TCP Sockets)", fontSize = 11.sp, color = SoftBone.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(hostIpAddress))
                                    Toast.makeText(context, "IP Address Copied!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ContainerPurple),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, null, tint = DeepGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("COPY IP ADDRESS", color = DeepGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Searching pulse visual
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = WarmGold)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Awaiting friend connection...",
                            fontSize = 14.sp,
                            color = SoftBone,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tell your friend to Join Game and enter this IP",
                            fontSize = 12.sp,
                            color = SoftBone.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )
                    }

                } else {
                    // Join Game Display
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepSlate),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                "CONNECT TO FRIEND HOST NODE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepGold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            
                            OutlinedTextField(
                                value = joinIpInput,
                                onValueChange = { joinIpInput = it },
                                label = { Text("Friend's Host IP", color = SoftBone.copy(alpha = 0.5f)) },
                                placeholder = { Text("e.g. 192.168.1.100", color = SoftBone.copy(alpha = 0.4f)) },
                                textStyle = LocalTextStyle.current.copy(color = SoftBone, fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = WarmGold,
                                    unfocusedBorderColor = BorderColor
                                )
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Button(
                                onClick = { viewModel.joinNetworkGame(joinIpInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = WarmGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("CONNECT LIVE CLIENT", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    
                    if (connectionState == ChessNetworkManager.State.CONNECTING) {
                         Spacer(modifier = Modifier.height(24.dp))
                         CircularProgressIndicator(color = WarmGold)
                         Spacer(modifier = Modifier.height(8.dp))
                         Text("Shaking hands with socket node...", fontSize = 13.sp, color = SoftBone)
                    }
                }

                // Error messaging feedback
                if (errorMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = errorMessage,
                        color = ErrorCrimson,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Connection cancellation rules
            TextButton(
                onClick = { viewModel.navigateTo(ChessViewModel.Screen.HOME) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("CANCEL MATCHMAKER", color = SoftBone.copy(alpha = 0.6f))
            }
        }
    }
}

// --- ROOM HISTORY GAME RECORDS LEDGER ---
@Composable
fun HistoryScreen(viewModel: ChessViewModel) {
    val gameRecords by viewModel.gameHistory.collectAsState()

    Scaffold(
        containerColor = SpaceBackground,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
        ) {
            // Header Content
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.navigateTo(ChessViewModel.Screen.HOME) }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = DeepGold)
                    }
                    Text(
                        text = "GAME LEDGER ARCHIVE",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepGold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                
                if (gameRecords.isNotEmpty()) {
                    IconButton(onClick = { viewModel.clearDatabaseHistory() }) {
                        Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear Games Ledger", tint = ErrorCrimson)
                    }
                }
            }

            // Scrollable Timeline ledger list
            if (gameRecords.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.GridOff, contentDescription = null, tint = SoftBone.copy(alpha = 0.2f), modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Ledger registry is currently empty.", fontSize = 14.sp, color = SoftBone.copy(alpha = 0.5f))
                        Text("Play a completed match to record entries.", fontSize = 11.sp, color = SoftBone.copy(alpha = 0.3f))
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                    items(gameRecords) { record ->
                        val date = remember(record.timestamp) {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(record.timestamp))
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = DeepSlate),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        record.gameMode.uppercase(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepGold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(date, fontSize = 10.sp, color = SoftBone.copy(alpha = 0.5f))
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${record.player1} (White)", fontSize = 13.sp, color = SoftBone, fontWeight = FontWeight.Bold)
                                        Text("vs ${record.player2} (Black)", fontSize = 11.sp, color = SoftBone.copy(alpha = 0.6f))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (record.result.contains("White Won")) ContainerPurple else BorderColor.copy(alpha = 0.3f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = record.result,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (record.result.contains("White Won")) DeepGold else SoftBone
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Moves Count: ${record.movesCount} | Steps Record: ${if (record.moves.isBlank()) "No detail steps" else record.moves.split(",").take(10).joinToString(", ") + if (record.movesCount > 10) "..." else ""}",
                                    fontSize = 10.sp,
                                    color = SoftBone.copy(alpha = 0.5f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
