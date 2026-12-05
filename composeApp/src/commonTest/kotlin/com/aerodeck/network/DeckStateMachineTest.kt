package com.aerodeck.network

import com.aerodeck.data.ProfileRepository
import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.DeckTile
import com.aerodeck.domain.GlassAccent
import com.aerodeck.domain.KeyModifier
import com.aerodeck.domain.TileSpan
import com.aerodeck.platform.HapticEngine
import com.aerodeck.platform.KeyValueStorage
import com.aerodeck.platform.SystemTelemetryProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class InMemoryStorage : KeyValueStorage {
    private val map = mutableMapOf<String, String>()

    override fun readText(fileName: String): String? = map[fileName]

    override fun writeText(
        fileName: String,
        content: String,
    ) {
        map[fileName] = content
    }

    override fun delete(fileName: String) {
        map.remove(fileName)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeckStateMachineTest {
    @Test
    fun loadsFactoryPresetsAndSupportsTileCrudAndJsonImportExport() =
        runTest {
            val storage = InMemoryStorage()
            val repo = ProfileRepository(storage)
            val controller = DeckClientController(backgroundScope, SystemTelemetryProvider())
            val sm = DeckStateMachine(backgroundScope, repo, controller, HapticEngine())

            assertEquals(3, sm.state.value.profiles.size)
            val initialActive = sm.state.value.activeProfile
            assertNotNull(initialActive)

            val newTile =
                DeckTile(
                    id = "custom-tile-1",
                    label = "Build Project",
                    iconId = DeckIconId.BOLT,
                    accent = GlassAccent.EMERALD,
                    span = TileSpan.WIDE,
                    action = DeckAction.Hotkey(listOf(KeyModifier.CTRL), "F9"),
                )
            sm.onEvent(DeckEvent.SaveTile(newTile, isNew = true))
            advanceUntilIdle()
            assertTrue(
                sm.state.value.activeProfile!!
                    .tiles
                    .any { it.id == "custom-tile-1" },
            )

            val exported = sm.exportProfilesJson()
            sm.onEvent(DeckEvent.DeleteTile("custom-tile-1"))
            advanceUntilIdle()
            assertTrue(
                sm.state.value.activeProfile!!
                    .tiles
                    .none { it.id == "custom-tile-1" },
            )

            sm.onEvent(DeckEvent.ImportProfilesJson(exported))
            advanceUntilIdle()
            assertTrue(
                sm.state.value.activeProfile!!
                    .tiles
                    .any { it.id == "custom-tile-1" },
            )

            sm.onEvent(DeckEvent.ResetFactoryPresets)
            advanceUntilIdle()
            assertTrue(
                sm.state.value.activeProfile!!
                    .tiles
                    .none { it.id == "custom-tile-1" },
            )
            controller.close()
        }

    @Test
    fun simulatedHostProducesTelemetryRttAndAckFlash() =
        runTest {
            val repo = ProfileRepository(InMemoryStorage())
            val controller = DeckClientController(backgroundScope, SystemTelemetryProvider())
            val sm = DeckStateMachine(backgroundScope, repo, controller, HapticEngine())

            controller.connectSimulated()
            advanceTimeBy(1_200L)

            val stateAfterTelemetry = sm.state.value
            assertTrue(stateAfterTelemetry.connectionState is ConnectionState.Connected)
            assertNotNull(stateAfterTelemetry.telemetry)
            assertTrue(stateAfterTelemetry.rttHistoryMs.isNotEmpty())

            val firstTile = stateAfterTelemetry.activeProfile!!.tiles.first()
            sm.onEvent(DeckEvent.TriggerTile(firstTile))
            advanceTimeBy(50L)

            val ack = sm.state.value.latestAck
            assertNotNull(ack)
            assertEquals(firstTile.id, ack.tileId)
            assertTrue(ack.success)

            // ACK flash clears automatically after 1.2s
            advanceTimeBy(1_300L)
            assertNull(sm.state.value.latestAck)

            controller.close()
        }
}
