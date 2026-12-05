package com.aerodeck.network

/**
 * Outcome returned by [com.aerodeck.platform.ActionExecutor] on the host machine.
 */
data class ActionExecutionResult(
    val success: Boolean,
    val message: String,
)

/**
 * Summary of a connected client authenticated on the Desktop Host WebSocket server.
 */
data class ConnectedClientInfo(
    val id: String,
    val clientName: String,
    val platform: String,
    val remoteAddress: String,
    val connectedAtEpochMs: Long,
)

/**
 * Single row displayed in the Desktop Host's live execution log.
 */
data class ExecutionLogEntry(
    val id: String,
    val timestampMs: Long,
    val clientName: String,
    val tileLabel: String,
    val summary: String,
    val success: Boolean,
)

/**
 * Immutable state snapshot exposed by [com.aerodeck.platform.HostServerEngine].
 */
data class HostServerState(
    val isRunning: Boolean = false,
    val port: Int = 8765,
    val pin: String = "0000",
    val localAddresses: List<String> = emptyList(),
    val allowSystemCommands: Boolean = true,
    val connectedClients: List<ConnectedClientInfo> = emptyList(),
    val latestTelemetry: DeckPacket.TelemetryUpdate? = null,
    val executionLog: List<ExecutionLogEntry> = emptyList(),
    val errorMessage: String? = null,
)
