package com.aerodeck.platform

import com.aerodeck.data.ProfileRepository
import com.aerodeck.domain.DeckValidator
import com.aerodeck.domain.ValidationResult
import com.aerodeck.domain.summaryLabel
import com.aerodeck.network.AeroJson
import com.aerodeck.network.ConnectedClientInfo
import com.aerodeck.network.DeckPacket
import com.aerodeck.network.ExecutionLogEntry
import com.aerodeck.network.HostServerState
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

actual class HostServerEngine actual constructor(
    private val scope: CoroutineScope,
    private val repository: ProfileRepository,
    private val actionExecutor: ActionExecutor,
    private val telemetryProvider: SystemTelemetryProvider,
    private val discoveryService: LanDiscoveryService,
) {
    private val random = SecureRandom()
    private val sessions = ConcurrentHashMap<String, ClientSession>()

    private val _state =
        MutableStateFlow(
            HostServerState(
                pin = generatePin(),
                localAddresses = PlatformInfo.localIpAddresses(),
            ),
        )
    actual val state: StateFlow<HostServerState> = _state.asStateFlow()

    private var server: EmbeddedServer<*, *>? = null
    private var telemetryJob: Job? = null
    private var clientSeq = 0L
    private var logSeq = 0L

    private data class ClientSession(
        val info: ConnectedClientInfo,
        val wsSession: DefaultWebSocketServerSession,
    )

    actual fun start(port: Int) {
        stop()
        val addresses = PlatformInfo.localIpAddresses()
        val pin = _state.value.pin.takeIf { it.length == 4 } ?: generatePin()
        _state.update {
            it.copy(
                isRunning = true,
                port = port,
                pin = pin,
                localAddresses = addresses,
                errorMessage = null,
            )
        }

        scope.launch(Dispatchers.IO) {
            runCatching {
                val engine =
                    embeddedServer(CIO, host = "0.0.0.0", port = port) {
                        install(WebSockets)
                        routing {
                            webSocket("/ws") {
                                handleClientSocket(this)
                            }
                        }
                    }
                engine.start(wait = false)
                server = engine

                val hostSample = telemetryProvider.sample(0)
                discoveryService.startAdvertising(
                    hostName = hostSample.hostName,
                    port = port,
                    osName = hostSample.osName,
                )

                telemetryJob?.cancel()
                telemetryJob =
                    launch {
                        while (isActive) {
                            val snapshot = telemetryProvider.sample(sessions.size)
                            _state.update { it.copy(latestTelemetry = snapshot) }
                            broadcastPacket(snapshot)
                            delay(1_000L)
                        }
                    }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isRunning = false,
                        errorMessage = err.message ?: "Failed to start host server on port $port",
                    )
                }
            }
        }
    }

    actual fun stop() {
        telemetryJob?.cancel()
        telemetryJob = null
        discoveryService.stopAdvertising()
        sessions.clear()
        runCatching { server?.stop(250, 500) }
        server = null
        _state.update {
            it.copy(
                isRunning = false,
                connectedClients = emptyList(),
            )
        }
    }

    actual fun regeneratePin() {
        _state.update { it.copy(pin = generatePin()) }
    }

    actual fun setAllowSystemCommands(allowed: Boolean) {
        _state.update { it.copy(allowSystemCommands = allowed) }
    }

    actual fun clearLog() {
        _state.update { it.copy(executionLog = emptyList()) }
    }

    private suspend fun handleClientSocket(session: DefaultWebSocketServerSession) {
        var clientId: String? = null
        var authenticatedClient: ConnectedClientInfo? = null
        try {
            for (frame in session.incoming) {
                if (frame !is Frame.Text) continue
                val packet =
                    runCatching {
                        AeroJson.decodeFromString(DeckPacket.serializer(), frame.readText())
                    }.getOrNull() ?: continue

                if (authenticatedClient == null) {
                    if (packet is DeckPacket.AuthRequest) {
                        if (packet.pin != _state.value.pin) {
                            val rejected =
                                DeckPacket.AuthResponse(
                                    accepted = false,
                                    reason = "Invalid 4-digit PIN",
                                )
                            session.send(Frame.Text(AeroJson.encodeToString(DeckPacket.serializer(), rejected)))
                            session.close()
                            return
                        }
                        val id = "client-${++clientSeq}"
                        val info =
                            ConnectedClientInfo(
                                id = id,
                                clientName = packet.clientName.ifBlank { "AeroDeck Client" },
                                platform = packet.clientPlatform.ifBlank { "Unknown" },
                                remoteAddress = "LAN",
                                connectedAtEpochMs = System.currentTimeMillis(),
                            )
                        clientId = id
                        authenticatedClient = info
                        sessions[id] = ClientSession(info = info, wsSession = session)
                        syncClientList()

                        val hostSample = telemetryProvider.sample(sessions.size)
                        val accepted =
                            DeckPacket.AuthResponse(
                                accepted = true,
                                hostName = hostSample.hostName,
                                initialProfiles = repository.loadProfiles(),
                            )
                        session.send(Frame.Text(AeroJson.encodeToString(DeckPacket.serializer(), accepted)))
                        session.send(Frame.Text(AeroJson.encodeToString(DeckPacket.serializer(), hostSample)))
                    }
                    continue
                }

                when (packet) {
                    is DeckPacket.TriggerAction -> {
                        val execResult =
                            actionExecutor.execute(
                                action = packet.action,
                                allowSystemCommands = _state.value.allowSystemCommands,
                            )
                        val response =
                            DeckPacket.ActionResult(
                                requestId = packet.requestId,
                                tileId = packet.tileId,
                                success = execResult.success,
                                message = execResult.message,
                                executedAtEpochMs = System.currentTimeMillis(),
                                clientSentAtEpochMs = packet.sentAtEpochMs,
                            )
                        session.send(Frame.Text(AeroJson.encodeToString(DeckPacket.serializer(), response)))
                        appendLog(
                            ExecutionLogEntry(
                                id = "log-${++logSeq}",
                                timestampMs = System.currentTimeMillis(),
                                clientName = authenticatedClient.clientName,
                                tileLabel = packet.tileLabel,
                                summary = "${packet.action.summaryLabel()} -> ${execResult.message}",
                                success = execResult.success,
                            ),
                        )
                    }

                    is DeckPacket.SyncProfiles -> {
                        if (DeckValidator.validateProfiles(packet.profiles) is ValidationResult.Valid) {
                            repository.saveProfiles(packet.profiles)
                            broadcastPacket(packet, excludeClientId = clientId)
                            appendLog(
                                ExecutionLogEntry(
                                    id = "log-${++logSeq}",
                                    timestampMs = System.currentTimeMillis(),
                                    clientName = authenticatedClient.clientName,
                                    tileLabel = "Profile Sync",
                                    summary = "Saved ${packet.profiles.size} profile(s)",
                                    success = true,
                                ),
                            )
                        }
                    }

                    is DeckPacket.Ping -> {
                        val pong =
                            DeckPacket.Pong(
                                clientTimestampMs = packet.timestampMs,
                                serverTimestampMs = System.currentTimeMillis(),
                            )
                        session.send(Frame.Text(AeroJson.encodeToString(DeckPacket.serializer(), pong)))
                    }

                    else -> Unit
                }
            }
        } finally {
            if (clientId != null) {
                sessions.remove(clientId)
                syncClientList()
            }
        }
    }

    private suspend fun broadcastPacket(
        packet: DeckPacket,
        excludeClientId: String? = null,
    ) {
        if (sessions.isEmpty()) return
        val encoded = AeroJson.encodeToString(DeckPacket.serializer(), packet)
        sessions.forEach { (id, client) ->
            if (id != excludeClientId) {
                runCatching {
                    client.wsSession.send(Frame.Text(encoded))
                }
            }
        }
    }

    private fun syncClientList() {
        _state.update {
            it.copy(connectedClients = sessions.values.map { s -> s.info }.sortedBy { c -> c.connectedAtEpochMs })
        }
    }

    private fun appendLog(entry: ExecutionLogEntry) {
        _state.update { current ->
            val updated = (listOf(entry) + current.executionLog).take(MAX_LOG_ENTRIES)
            current.copy(executionLog = updated)
        }
    }

    private fun generatePin(): String = (1000 + random.nextInt(9000)).toString()

    companion object {
        private const val MAX_LOG_ENTRIES = 60
    }
}
