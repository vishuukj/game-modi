package com.example.multiplayer

/**
 * Defines server-authoritative Socket.IO multiplayer packet contracts and room state.
 * Because no live Node.js/Socket.IO server is configured inside this standalone Android
 * build environment, the client honestly reports Offline Development Mode and never
 * simulates fake online opponents or fake matchmaking.
 */
enum class ConnectionStatus(val label: String) {
    OFFLINE_DEV_MODE("OFFLINE DEV MODE"),
    CONNECTING("CONNECTING..."),
    UNREACHABLE("SERVER UNREACHABLE"),
}

data class RoomState(
    val roomCode: String = "",
    val isHost: Boolean = false,
    val isPrivate: Boolean = true,
    val playerReady: Boolean = false,
    val selectedCharId: String = "goldcrest",
    val serverUrl: String = "wss://localhost:3001",
    val status: ConnectionStatus = ConnectionStatus.OFFLINE_DEV_MODE,
    val statusDetail: String = "No Socket.IO backend connected. Create/preview room codes locally or launch Local 2P / VS AI.",
)

object RoomCodeGenerator {
    private const val CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    fun generate(): String = (1..6).map { CHARS.random() }.joinToString("")
}
