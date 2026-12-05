package com.aerodeck.network

import com.aerodeck.data.ProfileRepository
import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.DeckProfile
import com.aerodeck.domain.DeckTile
import com.aerodeck.domain.DeckValidator
import com.aerodeck.domain.GlassAccent
import com.aerodeck.domain.TileSpan
import com.aerodeck.domain.ValidationResult
import com.aerodeck.platform.HapticEngine
import com.aerodeck.platform.PlatformInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Visual acknowledgement flash displayed on the exact tile whose action completed on the host.
 */
data class AckFlash(
    val tileId: String,
    val success: Boolean,
    val message: String,
    val latencyMs: Long,
    val sequence: Long,
)

/**
 * Immutable UI state for the Client Deck screen.
 */
data class DeckUiState(
    val profiles: List<DeckProfile> = emptyList(),
    val activeProfileId: String = "",
    val editMode: Boolean = false,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val telemetry: DeckPacket.TelemetryUpdate? = null,
    val rttHistoryMs: List<Long> = emptyList(),
    val latestAck: AckFlash? = null,
    val statusBanner: String? = null,
) {
    val activeProfile: DeckProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
}

/**
 * Unidirectional events dispatched from Client Deck UI components to [DeckStateMachine].
 */
sealed interface DeckEvent {
    data class SelectProfile(
        val profileId: String,
    ) : DeckEvent

    data class TriggerTile(
        val tile: DeckTile,
    ) : DeckEvent

    data class ToggleEditMode(
        val enabled: Boolean,
    ) : DeckEvent

    data class SaveTile(
        val tile: DeckTile,
        val isNew: Boolean,
    ) : DeckEvent

    data class DeleteTile(
        val tileId: String,
    ) : DeckEvent

    data class CreateProfile(
        val name: String,
    ) : DeckEvent

    data class DeleteProfile(
        val profileId: String,
    ) : DeckEvent

    data class ImportProfilesJson(
        val json: String,
    ) : DeckEvent

    data object ResetFactoryPresets : DeckEvent

    data object ClearStatusBanner : DeckEvent
}

/**
 * Coordinates Client Deck profiles, live telemetry, ACK border flashes, and RTT sparkline history.
 */
class DeckStateMachine(
    private val scope: CoroutineScope,
    private val repository: ProfileRepository,
    private val clientController: DeckClientController,
    private val haptics: HapticEngine,
) {
    private val initialProfiles = repository.loadProfiles()
    private val _state =
        MutableStateFlow(
            DeckUiState(
                profiles = initialProfiles,
                activeProfileId = initialProfiles.firstOrNull()?.id.orEmpty(),
            ),
        )
    val state: StateFlow<DeckUiState> = _state.asStateFlow()

    private var ackSequence = 0L
    private var ackClearJob: Job? = null

    init {
        scope.launch {
            clientController.connectionState.collect { conn ->
                _state.update { it.copy(connectionState = conn) }
            }
        }
        scope.launch {
            clientController.latestRttMs.collect { rtt ->
                if (rtt != null) {
                    _state.update { current ->
                        val updated = (current.rttHistoryMs + rtt).takeLast(MAX_RTT_SAMPLES)
                        current.copy(rttHistoryMs = updated)
                    }
                }
            }
        }
        scope.launch {
            clientController.incomingPackets.collect { packet ->
                handleIncomingPacket(packet)
            }
        }
    }

    /**
     * Dispatches a UI [DeckEvent] to update state, persist profiles, or trigger host execution.
     */
    fun onEvent(event: DeckEvent) {
        when (event) {
            is DeckEvent.SelectProfile -> {
                _state.update { it.copy(activeProfileId = event.profileId) }
            }

            is DeckEvent.ToggleEditMode -> {
                _state.update { it.copy(editMode = event.enabled) }
            }

            is DeckEvent.TriggerTile -> {
                haptics.tap()
                clientController.triggerAction(
                    tileId = event.tile.id,
                    tileLabel = event.tile.label,
                    action = event.tile.action,
                )
            }

            is DeckEvent.SaveTile -> saveTile(event.tile, event.isNew)

            is DeckEvent.DeleteTile -> deleteTile(event.tileId)

            is DeckEvent.CreateProfile -> createProfile(event.name)

            is DeckEvent.DeleteProfile -> deleteProfile(event.profileId)

            is DeckEvent.ImportProfilesJson -> {
                val result = repository.importProfilesJson(event.json)
                result
                    .onSuccess { imported ->
                        _state.update {
                            it.copy(
                                profiles = imported,
                                activeProfileId = imported.firstOrNull()?.id.orEmpty(),
                                statusBanner = "Imported ${imported.size} profile(s) from JSON.",
                            )
                        }
                        syncIfConnected()
                    }.onFailure { err ->
                        _state.update {
                            it.copy(statusBanner = "Import failed: ${err.message}")
                        }
                    }
            }

            DeckEvent.ResetFactoryPresets -> {
                val defaults = repository.resetToDefaults()
                _state.update {
                    it.copy(
                        profiles = defaults,
                        activeProfileId = defaults.firstOrNull()?.id.orEmpty(),
                        statusBanner = "Restored factory default presets.",
                    )
                }
                syncIfConnected()
            }

            DeckEvent.ClearStatusBanner -> {
                _state.update { it.copy(statusBanner = null) }
            }
        }
    }

    fun exportProfilesJson(): String = repository.exportProfilesJson(_state.value.profiles)

    private fun saveTile(
        tile: DeckTile,
        isNew: Boolean,
    ) {
        val validation = DeckValidator.validateTile(tile)
        if (validation is ValidationResult.Invalid) {
            _state.update {
                it.copy(statusBanner = validation.errors.firstOrNull() ?: "Invalid tile.")
            }
            return
        }
        val currentProfile = _state.value.activeProfile ?: return
        val updatedTiles =
            if (isNew) {
                currentProfile.tiles + tile
            } else {
                currentProfile.tiles.map { existing -> if (existing.id == tile.id) tile else existing }
            }
        updateProfileTiles(currentProfile.id, updatedTiles)
    }

    private fun deleteTile(tileId: String) {
        val currentProfile = _state.value.activeProfile ?: return
        val updatedTiles = currentProfile.tiles.filterNot { it.id == tileId }
        updateProfileTiles(currentProfile.id, updatedTiles)
    }

    private fun updateProfileTiles(
        profileId: String,
        tiles: List<DeckTile>,
    ) {
        val updatedProfiles =
            _state.value.profiles.map { profile ->
                if (profile.id == profileId) profile.copy(tiles = tiles) else profile
            }
        repository.saveProfiles(updatedProfiles)
        _state.update { it.copy(profiles = updatedProfiles) }
        syncIfConnected()
    }

    private fun createProfile(rawName: String) {
        val cleanName = rawName.trim().take(28)
        if (cleanName.isEmpty()) return
        val newId = "profile-${PlatformInfo.currentTimeMillis()}"
        val starterTile =
            DeckTile(
                id = "tile-${PlatformInfo.currentTimeMillis()}",
                label = "Quick Copy",
                subtitle = "Ctrl+C",
                iconId = DeckIconId.COPY,
                accent = GlassAccent.CYAN,
                span = TileSpan.SINGLE,
                action =
                    DeckAction.Hotkey(
                        modifiers = listOf(com.aerodeck.domain.KeyModifier.CTRL),
                        key = "C",
                    ),
            )
        val created =
            DeckProfile(
                id = newId,
                name = cleanName,
                iconId = DeckIconId.LAYERS,
                tiles = listOf(starterTile),
            )
        val updated = _state.value.profiles + created
        repository.saveProfiles(updated)
        _state.update {
            it.copy(
                profiles = updated,
                activeProfileId = newId,
                statusBanner = "Created profile \"$cleanName\".",
            )
        }
        syncIfConnected()
    }

    private fun deleteProfile(profileId: String) {
        if (_state.value.profiles.size <= 1) {
            _state.update { it.copy(statusBanner = "At least one profile must remain.") }
            return
        }
        val updated = _state.value.profiles.filterNot { it.id == profileId }
        repository.saveProfiles(updated)
        _state.update { current ->
            val nextActive =
                if (current.activeProfileId == profileId) {
                    updated.firstOrNull()?.id.orEmpty()
                } else {
                    current.activeProfileId
                }
            current.copy(profiles = updated, activeProfileId = nextActive)
        }
        syncIfConnected()
    }

    private fun syncIfConnected() {
        val current = _state.value
        if (current.connectionState is ConnectionState.Connected) {
            clientController.syncProfiles(current.profiles, current.activeProfileId)
        }
    }

    private fun handleIncomingPacket(packet: DeckPacket) {
        when (packet) {
            is DeckPacket.TelemetryUpdate -> {
                _state.update { it.copy(telemetry = packet) }
            }

            is DeckPacket.ActionResult -> {
                if (packet.success) haptics.ackSuccess() else haptics.error()
                val latency =
                    (PlatformInfo.currentTimeMillis() - packet.clientSentAtEpochMs)
                        .coerceAtLeast(1L)
                val seq = ++ackSequence
                _state.update {
                    it.copy(
                        latestAck =
                            AckFlash(
                                tileId = packet.tileId,
                                success = packet.success,
                                message = packet.message,
                                latencyMs = latency,
                                sequence = seq,
                            ),
                    )
                }
                ackClearJob?.cancel()
                ackClearJob =
                    scope.launch {
                        delay(1_200L)
                        _state.update { current ->
                            if (current.latestAck?.sequence == seq) current.copy(latestAck = null) else current
                        }
                    }
            }

            is DeckPacket.AuthResponse -> {
                if (packet.initialProfiles.isNotEmpty() &&
                    DeckValidator.validateProfiles(packet.initialProfiles) is ValidationResult.Valid
                ) {
                    repository.saveProfiles(packet.initialProfiles)
                    _state.update { current ->
                        val active =
                            current.activeProfileId
                                .takeIf { id -> packet.initialProfiles.any { it.id == id } }
                                ?: packet.initialProfiles.first().id
                        current.copy(profiles = packet.initialProfiles, activeProfileId = active)
                    }
                }
            }

            is DeckPacket.SyncProfiles -> {
                if (DeckValidator.validateProfiles(packet.profiles) is ValidationResult.Valid) {
                    repository.saveProfiles(packet.profiles)
                    _state.update {
                        it.copy(
                            profiles = packet.profiles,
                            activeProfileId =
                                packet.activeProfileId
                                    .takeIf { id -> packet.profiles.any { p -> p.id == id } }
                                    ?: packet.profiles
                                        .firstOrNull()
                                        ?.id
                                        .orEmpty(),
                        )
                    }
                }
            }

            else -> Unit
        }
    }

    companion object {
        private const val MAX_RTT_SAMPLES = 24
    }
}
