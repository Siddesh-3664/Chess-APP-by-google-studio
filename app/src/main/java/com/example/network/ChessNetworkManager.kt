package com.example.network

import android.util.Log
import com.example.engine.Position
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

class ChessNetworkManager {

    enum class State {
        IDLE, HOSTING, CONNECTING, CONNECTED, DISCONNECTED, ERROR
    }

    private val _connectionState = MutableStateFlow(State.IDLE)
    val connectionState = _connectionState.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage = _errorMessage.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<Pair<String, String>>>(emptyList()) // Pair(Sender, Text)
    val chatMessages = _chatMessages.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var writer: PrintWriter? = null
    private var reader: BufferedReader? = null

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    var isHost: Boolean = false
        private set

    var onMoveReceived: ((Position, Position) -> Unit)? = null
    var onResetReceived: (() -> Unit)? = null

    // Retrieves the actual local IPv4 address of the device on Wi-Fi
    fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address is Inet4Address) {
                        val host = address.hostAddress
                        if (!host.isNullOrEmpty() && host != "127.0.0.1") {
                            return host
                        }
                    }
                }
            }
        } catch (ex: Exception) {
            Log.e("ChessNetwork", "Error getting local IP: ", ex)
        }
        return "Not Connected to Wi-Fi"
    }

    // Starts the Host Game Server
    fun hostGame(port: Int = 8989) {
        disconnect()
        isHost = true
        _connectionState.value = State.HOSTING
        _errorMessage.value = ""
        _chatMessages.value = emptyList()

        scope.launch {
            try {
                serverSocket = ServerSocket(port)
                Log.d("ChessNetwork", "Server started on port $port")
                
                // Block until a friend joins
                val socket = serverSocket?.accept() ?: return@launch
                clientSocket = socket
                setupConnectionStreams(socket)
                _connectionState.value = State.CONNECTED
                
                // Expose handshake
                sendLine("HANDSHAKE:HOST")
                listenToSocket()
            } catch (e: Exception) {
                if (_connectionState.value == State.HOSTING) {
                    _connectionState.value = State.ERROR
                    _errorMessage.value = "Failed to host: ${e.localizedMessage}"
                }
            }
        }
    }

    // Connects to a Hosted Server
    fun joinGame(hostIp: String, port: Int = 8989) {
        disconnect()
        isHost = false
        _connectionState.value = State.CONNECTING
        _errorMessage.value = ""
        _chatMessages.value = emptyList()

        scope.launch {
            try {
                val socket = Socket(hostIp, port)
                clientSocket = socket
                setupConnectionStreams(socket)
                _connectionState.value = State.CONNECTED
                
                // Expose handshake
                sendLine("HANDSHAKE:GUEST")
                listenToSocket()
            } catch (e: Exception) {
                _connectionState.value = State.ERROR
                _errorMessage.value = "Failed to connect to $hostIp: ${e.localizedMessage}"
            }
        }
    }

    private fun setupConnectionStreams(socket: Socket) {
        writer = PrintWriter(socket.getOutputStream(), true)
        reader = BufferedReader(InputStreamReader(socket.getInputStream()))
    }

    private fun listenToSocket() {
        try {
            var line: String?
            while (reader != null) {
                line = reader?.readLine() ?: break
                handleIncomingLine(line)
            }
        } catch (e: Exception) {
            Log.e("ChessNetwork", "Socket connection error", e)
        } finally {
            if (_connectionState.value == State.CONNECTED) {
                _connectionState.value = State.DISCONNECTED
            }
        }
    }

    private fun handleIncomingLine(line: String) {
        Log.d("ChessNetwork", "Received line: $line")
        when {
            line.startsWith("HANDSHAKE:") -> {
                Log.d("ChessNetwork", "Connected with remote: " + line.substringAfter("HANDSHAKE:"))
            }
            line.startsWith("MOVE:") -> {
                val payload = line.substringAfter("MOVE:")
                val parts = payload.split(",")
                if (parts.size == 4) {
                    val fromRow = parts[0].toIntOrNull() ?: return
                    val fromCol = parts[1].toIntOrNull() ?: return
                    val toRow = parts[2].toIntOrNull() ?: return
                    val toCol = parts[3].toIntOrNull() ?: return
                    
                    val from = Position(fromRow, fromCol)
                    val to = Position(toRow, toCol)

                    scope.launch(Dispatchers.Main) {
                        onMoveReceived?.invoke(from, to)
                    }
                }
            }
            line.startsWith("CHAT:") -> {
                val msg = line.substringAfter("CHAT:")
                val sender = if (isHost) "Guest" else "Host"
                scope.launch {
                    val currentList = _chatMessages.value.toMutableList()
                    currentList.add(Pair(sender, msg))
                    _chatMessages.value = currentList
                }
            }
            line == "RESET" -> {
                scope.launch(Dispatchers.Main) {
                    onResetReceived?.invoke()
                }
            }
        }
    }

    fun sendMove(from: Position, to: Position) {
        sendLine("MOVE:${from.row},${from.col},${to.row},${to.col}")
    }

    fun sendChat(message: String) {
        if (message.isBlank()) return
        scope.launch {
            val currentList = _chatMessages.value.toMutableList()
            currentList.add(Pair("You", message))
            _chatMessages.value = currentList
        }
        sendLine("CHAT:$message")
    }

    fun injectSimulatedChat(sender: String, message: String) {
        val currentList = _chatMessages.value.toMutableList()
        currentList.add(Pair(sender, message))
        _chatMessages.value = currentList
    }

    fun sendReset() {
        sendLine("RESET")
    }

    private fun sendLine(line: String) {
        scope.launch {
            try {
                writer?.println(line)
            } catch (e: Exception) {
                Log.e("ChessNetwork", "Error writing to socket", e)
            }
        }
    }

    // Disconnects active sessions and resets state
    fun disconnect() {
        try {
            writer?.close()
            reader?.close()
            clientSocket?.close()
            serverSocket?.close()
        } catch (e: Exception) {
            Log.e("ChessNetwork", "Error closing connections", e)
        } finally {
            writer = null
            reader = null
            clientSocket = null
            serverSocket = null
            _connectionState.value = State.IDLE
        }
    }
}
