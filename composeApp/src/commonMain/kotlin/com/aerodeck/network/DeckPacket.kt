package com.aerodeck.network

import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.DeckProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Shared JSON serializer configured for polymorphic [DeckPacket] and [DeckAction] frames.
 */
val AeroJson: Json =
    Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

/**
 * Pretty-printed JSON serializer used when exporting or editing profile configurations.
 */
val AeroPrettyJson: Json =
    Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

/**
 * Typed bidirectional WebSocket wire protocol shared between Desktop Host and Client Deck.
 */
@Serializable
sealed interface DeckPacket {
    @Serializable
    @SerialName("auth_request")
    data class AuthRequest(
        val pin: String,
        val clientName: String,
        val clientPlatform: String,
    ) : DeckPacket

    @Serializable
    @SerialName("auth_response")
    data class AuthResponse(
        val accepted: Boolean,
        val hostName: String = "",
        val reason: String = "",
        val initialProfiles: List<DeckProfile> = emptyList(),
    ) : DeckPacket

    @Serializable
    @SerialName("trigger_action")
    data class TriggerAction(
        val requestId: String,
        val tileId: String,
        val tileLabel: String,
        val action: DeckAction,
        val sentAtEpochMs: Long,
    ) : DeckPacket

    @Serializable
    @SerialName("action_result")
    data class ActionResult(
        val requestId: String,
        val tileId: String,
        val success: Boolean,
        val message: String,
        val executedAtEpochMs: Long,
        val clientSentAtEpochMs: Long,
    ) : DeckPacket

    @Serializable
    @SerialName("telemetry_update")
    data class TelemetryUpdate(
        val cpuPercent: Float,
        val ramPercent: Float,
        val ramUsedGb: Float,
        val ramTotalGb: Float,
        val hostName: String,
        val osName: String,
        val uptimeSeconds: Long,
        val connectedClients: Int,
        val timestampMs: Long,
    ) : DeckPacket

    @Serializable
    @SerialName("sync_profiles")
    data class SyncProfiles(
        val profiles: List<DeckProfile>,
        val activeProfileId: String,
    ) : DeckPacket

    @Serializable
    @SerialName("ping")
    data class Ping(
        val timestampMs: Long,
    ) : DeckPacket

    @Serializable
    @SerialName("pong")
    data class Pong(
        val clientTimestampMs: Long,
        val serverTimestampMs: Long,
    ) : DeckPacket
}

/**
 * UDP LAN broadcast payload emitted periodically by a running Desktop Host.
 */
@Serializable
data class LanBeacon(
    val hostName: String,
    val port: Int,
    val osName: String,
    val protocolVersion: Int = 1,
)

/**
 * Host entry discovered on the local network via UDP broadcast.
 */
@Serializable
data class DiscoveredHost(
    val address: String,
    val port: Int,
    val hostName: String,
    val osName: String,
    val lastSeenMs: Long,
)
