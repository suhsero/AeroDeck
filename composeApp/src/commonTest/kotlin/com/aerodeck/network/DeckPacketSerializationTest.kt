package com.aerodeck.network

import com.aerodeck.data.FactoryPresets
import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.KeyModifier
import com.aerodeck.domain.MediaControlType
import kotlin.test.Test
import kotlin.test.assertEquals

class DeckPacketSerializationTest {
    @Test
    fun roundTripAllDeckPacketSubtypes() {
        val sampleProfiles = FactoryPresets.defaultProfiles()
        val packets: List<DeckPacket> =
            listOf(
                DeckPacket.AuthRequest(
                    pin = "4829",
                    clientName = "Pixel 9",
                    clientPlatform = "Android 15",
                ),
                DeckPacket.AuthResponse(
                    accepted = true,
                    hostName = "WORKSTATION-01",
                    reason = "",
                    initialProfiles = sampleProfiles,
                ),
                DeckPacket.TriggerAction(
                    requestId = "req-1",
                    tileId = "dev-git-status",
                    tileLabel = "Git Status",
                    action =
                        DeckAction.MacroSequence(
                            steps =
                                listOf(
                                    DeckAction.TextSnippet("git status -sb", pressEnterAfter = false),
                                    DeckAction.Delay(150L),
                                    DeckAction.Hotkey(emptyList(), "ENTER"),
                                ),
                        ),
                    sentAtEpochMs = 1_700_000_000_000L,
                ),
                DeckPacket.ActionResult(
                    requestId = "req-1",
                    tileId = "dev-git-status",
                    success = true,
                    message = "Executed 3-step macro",
                    executedAtEpochMs = 1_700_000_000_025L,
                    clientSentAtEpochMs = 1_700_000_000_000L,
                ),
                DeckPacket.TelemetryUpdate(
                    cpuPercent = 42.5f,
                    ramPercent = 61.2f,
                    ramUsedGb = 19.6f,
                    ramTotalGb = 32.0f,
                    hostName = "WORKSTATION-01",
                    osName = "Windows 11 amd64",
                    uptimeSeconds = 4_200L,
                    connectedClients = 2,
                    timestampMs = 1_700_000_001_000L,
                ),
                DeckPacket.SyncProfiles(
                    profiles = sampleProfiles,
                    activeProfileId = sampleProfiles.first().id,
                ),
                DeckPacket.Ping(timestampMs = 1_700_000_002_000L),
                DeckPacket.Pong(
                    clientTimestampMs = 1_700_000_002_000L,
                    serverTimestampMs = 1_700_000_002_004L,
                ),
            )

        packets.forEach { original ->
            val json = AeroJson.encodeToString(DeckPacket.serializer(), original)
            val decoded = AeroJson.decodeFromString(DeckPacket.serializer(), json)
            assertEquals(original, decoded)
        }
    }

    @Test
    fun roundTripAllDeckActionSubtypes() {
        val actions: List<DeckAction> =
            listOf(
                DeckAction.Hotkey(listOf(KeyModifier.CTRL, KeyModifier.SHIFT), "P"),
                DeckAction.TextSnippet("val x = 42", pressEnterAfter = true),
                DeckAction.MediaControl(MediaControlType.VOLUME_UP),
                DeckAction.OpenUrl("https://kotlinlang.org"),
                DeckAction.LaunchCommand(commandId = "terminal", displayLabel = "Terminal"),
                DeckAction.Delay(250L),
                DeckAction.MacroSequence(
                    steps =
                        listOf(
                            DeckAction.Hotkey(listOf(KeyModifier.ALT), "TAB"),
                            DeckAction.Delay(120L),
                            DeckAction.MediaControl(MediaControlType.PLAY_PAUSE),
                        ),
                ),
            )

        actions.forEach { original ->
            val json = AeroJson.encodeToString(DeckAction.serializer(), original)
            val decoded = AeroJson.decodeFromString(DeckAction.serializer(), json)
            assertEquals(original, decoded)
        }
    }
}
