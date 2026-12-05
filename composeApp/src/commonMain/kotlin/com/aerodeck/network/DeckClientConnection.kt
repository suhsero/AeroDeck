package com.aerodeck.network

import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.DeckProfile
import com.aerodeck.domain.summaryLabel
import com.aerodeck.platform.PlatformInfo
import com.aerodeck.platform.SystemTelemetryProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Connection lifecycle state for a Client Deck session.
 */
sealed interface ConnectionState {
    data object Disconnected : ConnectionState

    data class Connecting(
        val address: String,
        val port: Int,
    ) : ConnectionState

    data class Authenticating(
        val address: String,
        val port: Int,
    ) : ConnectionState

    data class Connected(
        val hostName: String,
        val address: String,
        val port: Int,
        val simulated: Boolean = false,
    ) : ConnectionState

    data class Reconnecting(
        val address: String,
        val port: Int,
        val attempt: Int,
        val nextDelayMs: Long,
    ) : ConnectionState

    data class Error(
        val message: String,
    ) : ConnectionState
}

/**
 * Manages the Client Deck WebSocket connection, exponential backoff reconnects,
 * 2-second RTT heartbeat pings, and an offline Simulated Host demo loop.
 */
class DeckClientController(
    private val scope: CoroutineScope,
    private val telemetryProvider: SystemTelemetryProvider,
) {
    private val httpClient =
        HttpClient(CIO) {
            install(WebSockets)
        }

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<DeckPacket>(extraBufferCapacity = 64)
    val incomingPackets: SharedFlow<DeckPacket> = _incomingPackets.asSharedFlow()

    private val _latestRttMs = MutableStateFlow<Long?>(null)
    val latestRttMs: StateFlow<Long?> = _latestRttMs.asStateFlow()

    private var connectionJob: Job? = null
    private var activeSession: DefaultClientWebSocketSession? = null
    private var simulatedMode: Boolean = false
    private var requestCounter: Long = 0L

    /**
     * Connects to a real Desktop Host WebSocket endpoint and maintains auto-reconnect with backoff.
     */
    fun connect(
        address: String,
        port: Int,
        pin: String,
    ) {
        disconnect()
        simulatedMode = false
        val cleanAddress = address.trim()
        connectionJob =
            scope.launch {
                var attempt = 0
                while (isActive) {
                    attempt++
                    _connectionState.value = ConnectionState.Connecting(cleanAddress, port)
                    try {
                        runWebSocketSession(cleanAddress, port, pin)
                        if (!isActive) break
                        attempt = 0
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (err: Throwable) {
                        val msg = err.message ?: "Connection failed"
                        if (msg.contains("Rejected", ignoreCase = true) ||
                            msg.contains("Invalid PIN", ignoreCase = true)
                        ) {
                            _connectionState.value = ConnectionState.Error(msg)
                            break
                        }
                        val backoffMs = minOf(15_000L, 1_000L shl minOf(attempt - 1, 4))
                        _connectionState.value =
                            ConnectionState.Reconnecting(
                                address = cleanAddress,
                                port = port,
                                attempt = attempt,
                                nextDelayMs = backoffMs,
                            )
                        delay(backoffMs)
                    }
                }
            }
    }

    /**
     * Starts an offline Simulated Host session so judges can test Liquid Glass, haptics,
     * tilt lighting, macro editing, and live telemetry gauges without a PC host.
     */
    fun connectSimulated() {
        disconnect()
        simulatedMode = true
        _connectionState.value =
            ConnectionState.Connected(
                hostName = "Simulated Studio PC",
                address = "demo.local",
                port = 8765,
                simulated = true,
            )
        connectionJob =
            scope.launch {
                var tick = 0
                while (isActive) {
                    val base = telemetryProvider.sample(connectedClients = 1)
                    val wave = sin(tick * 0.45 * PI / 3.0).toFloat()
                    val simCpu = (base.cpuPercent.takeIf { it > 1f } ?: 28f) + wave * 14f
                    val simRam = (base.ramPercent.takeIf { it > 1f } ?: 54f) + wave * 4f
                    val clampedCpu = simCpu.coerceIn(6f, 94f)
                    val clampedRam = simRam.coerceIn(18f, 92f)
                    val rtt = (12L + ((wave + 1f) * 5f).toLong()).coerceIn(6L, 28L)
                    _latestRttMs.value = rtt
                    _incomingPackets.emit(
                        base.copy(
                            cpuPercent = clampedCpu,
                            ramPercent = clampedRam,
                            hostName = "Simulated Studio PC",
                            osName = "${PlatformInfo.platformName} Demo",
                            uptimeSeconds = (tick + 120).toLong(),
                            connectedClients = 1,
                            timestampMs = PlatformInfo.currentTimeMillis(),
                        ),
                    )
                    tick++
                    delay(1_000L)
                }
            }
    }

    /**
     * Disconnects any active WebSocket or Simulated Host session.
     */
    fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        simulatedMode = false
        activeSession = null
        _latestRttMs.value = null
        _connectionState.value = ConnectionState.Disconnected
    }

    /**
     * Sends a [DeckPacket.TriggerAction] to the connected host (or simulates instant ACK in demo mode).
     */
    fun triggerAction(
        tileId: String,
        tileLabel: String,
        action: DeckAction,
    ) {
        val sentAt = PlatformInfo.currentTimeMillis()
        val requestId = "req-${++requestCounter}-$sentAt"
        if (simulatedMode) {
            scope.launch {
                val latency = 9L + (requestCounter % 9L)
                delay(latency)
                _latestRttMs.value = latency
                _incomingPackets.emit(
                    DeckPacket.ActionResult(
                        requestId = requestId,
                        tileId = tileId,
                        success = true,
                        message = "Simulated: ${action.summaryLabel()}",
                        executedAtEpochMs = PlatformInfo.currentTimeMillis(),
                        clientSentAtEpochMs = sentAt,
                    ),
                )
            }
            return
        }

        val packet =
            DeckPacket.TriggerAction(
                requestId = requestId,
                tileId = tileId,
                tileLabel = tileLabel,
                action = action,
                sentAtEpochMs = sentAt,
            )
        sendPacket(packet)
    }

    /**
     * Broadcasts updated profile definitions to the connected host for persistence and sync.
     */
    fun syncProfiles(
        profiles: List<DeckProfile>,
        activeProfileId: String,
    ) {
        if (simulatedMode) return
        sendPacket(
            DeckPacket.SyncProfiles(
                profiles = profiles,
                activeProfileId = activeProfileId,
            ),
        )
    }

    fun close() {
        disconnect()
        httpClient.close()
    }

    private fun sendPacket(packet: DeckPacket) {
        val session = activeSession ?: return
        scope.launch {
            runCatching {
                val encoded = AeroJson.encodeToString(DeckPacket.serializer(), packet)
                session.send(Frame.Text(encoded))
            }
        }
    }

    private suspend fun runWebSocketSession(
        address: String,
        port: Int,
        pin: String,
    ) {
        httpClient.webSocket(host = address, port = port, path = "/ws") {
            activeSession = this
            _connectionState.value = ConnectionState.Authenticating(address, port)

            val authPacket =
                DeckPacket.AuthRequest(
                    pin = pin,
                    clientName = PlatformInfo.deviceName,
                    clientPlatform = PlatformInfo.platformName,
                )
            send(Frame.Text(AeroJson.encodeToString(DeckPacket.serializer(), authPacket)))

            var heartbeatJob: Job? = null
            try {
                for (frame in incoming) {
                    if (frame !is Frame.Text) continue
                    val packet =
                        runCatching {
                            AeroJson.decodeFromString(DeckPacket.serializer(), frame.readText())
                        }.getOrNull() ?: continue

                    when (packet) {
                        is DeckPacket.AuthResponse -> {
                            if (!packet.accepted) {
                                close()
                                throw IllegalStateException("Rejected: ${packet.reason.ifBlank { "Invalid PIN" }}")
                            }
                            _connectionState.value =
                                ConnectionState.Connected(
                                    hostName = packet.hostName.ifBlank { address },
                                    address = address,
                                    port = port,
                                    simulated = false,
                                )
                            _incomingPackets.emit(packet)
                            heartbeatJob?.cancel()
                            heartbeatJob =
                                launch {
                                    while (isActive) {
                                        delay(2_000L)
                                        val ping = DeckPacket.Ping(PlatformInfo.currentTimeMillis())
                                        send(Frame.Text(AeroJson.encodeToString(DeckPacket.serializer(), ping)))
                                    }
                                }
                        }

                        is DeckPacket.Pong -> {
                            val rtt =
                                (PlatformInfo.currentTimeMillis() - packet.clientTimestampMs)
                                    .coerceAtLeast(1L)
                            _latestRttMs.value = rtt
                        }

                        is DeckPacket.ActionResult -> {
                            val rtt =
                                (PlatformInfo.currentTimeMillis() - packet.clientSentAtEpochMs)
                                    .coerceAtLeast(1L)
                            _latestRttMs.value = rtt
                            _incomingPackets.emit(packet)
                        }

                        else -> _incomingPackets.emit(packet)
                    }
                }
            } finally {
                heartbeatJob?.cancel()
                activeSession = null
            }
        }
    }
}
