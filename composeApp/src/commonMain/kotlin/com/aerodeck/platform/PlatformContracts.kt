package com.aerodeck.platform

import com.aerodeck.data.ProfileRepository
import com.aerodeck.domain.DeckAction
import com.aerodeck.network.ActionExecutionResult
import com.aerodeck.network.DeckPacket
import com.aerodeck.network.DiscoveredHost
import com.aerodeck.network.HostServerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Normalized 2D specular light vector (`-1f..1f` on each axis) used by Liquid Glass surfaces.
 */
data class LightVector(
    val x: Float = -0.35f,
    val y: Float = -0.45f,
)

/**
 * Storage contract for reading and writing UTF-8 configuration files.
 */
interface KeyValueStorage {
    fun readText(fileName: String): String?

    fun writeText(
        fileName: String,
        content: String,
    )

    fun delete(fileName: String)
}

/**
 * Lightweight local file persistence in the platform's native app-data directory.
 */
expect class PlatformStorage() : KeyValueStorage {
    override fun readText(fileName: String): String?

    override fun writeText(
        fileName: String,
        content: String,
    )

    override fun delete(fileName: String)
}

/**
 * Executes [DeckAction] commands on the target platform (Desktop Host uses AWT Robot, clipboard,
 * OS media keys, and allowlisted processes; Android provides a local feedback stub).
 */
expect class ActionExecutor() {
    suspend fun execute(
        action: DeckAction,
        allowSystemCommands: Boolean,
    ): ActionExecutionResult

    fun close()
}

/**
 * Samples host CPU, RAM, and system metadata for live telemetry streaming.
 */
expect class SystemTelemetryProvider() {
    fun sample(connectedClients: Int): DeckPacket.TelemetryUpdate
}

/**
 * Provides tactile haptic feedback on mobile devices and safe no-op on desktop.
 */
expect class HapticEngine() {
    fun tap()

    fun ackSuccess()

    fun error()
}

/**
 * Produces a normalized [LightVector] from device tilt sensors on Android or mouse hover on Desktop.
 */
expect class TiltLightProvider() {
    val lightVector: StateFlow<LightVector>

    fun start()

    fun stop()

    fun updatePointerNormalized(
        x: Float,
        y: Float,
    )
}

/**
 * Handles zero-config LAN host discovery and advertisement over UDP broadcast.
 */
expect class LanDiscoveryService(
    scope: CoroutineScope,
) {
    val discoveredHosts: StateFlow<List<DiscoveredHost>>

    fun startScanning()

    fun stopScanning()

    fun startAdvertising(
        hostName: String,
        port: Int,
        osName: String,
    )

    fun stopAdvertising()
}

/**
 * Embedded WebSocket host server engine (active on Desktop JVM, stubbed on Android).
 */
expect class HostServerEngine(
    scope: CoroutineScope,
    repository: ProfileRepository,
    actionExecutor: ActionExecutor,
    telemetryProvider: SystemTelemetryProvider,
    discoveryService: LanDiscoveryService,
) {
    val state: StateFlow<HostServerState>

    fun start(port: Int)

    fun stop()

    fun regeneratePin()

    fun setAllowSystemCommands(allowed: Boolean)

    fun clearLog()
}

/**
 * Platform metadata, network interface inspection, time source, and incoming pairing URI relay.
 */
expect object PlatformInfo {
    val isDesktop: Boolean
    val platformName: String
    val deviceName: String

    fun localIpAddresses(): List<String>

    fun currentTimeMillis(): Long

    val pendingPairingUri: StateFlow<String?>

    fun consumePendingPairingUri()
}
