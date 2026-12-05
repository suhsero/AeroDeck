package com.aerodeck.domain

import com.aerodeck.data.FactoryPresets
import kotlin.test.Test
import kotlin.test.assertIs

class DeckValidatorTest {
    @Test
    fun factoryPresetsPassValidation() {
        val result = DeckValidator.validateProfiles(FactoryPresets.defaultProfiles())
        assertIs<ValidationResult.Valid>(result)
    }

    @Test
    fun pinAndPortValidationRules() {
        assertIs<ValidationResult.Valid>(DeckValidator.validatePin("0192"))
        assertIs<ValidationResult.Invalid>(DeckValidator.validatePin("123"))
        assertIs<ValidationResult.Invalid>(DeckValidator.validatePin("12a4"))

        assertIs<ValidationResult.Valid>(DeckValidator.validatePort(8765))
        assertIs<ValidationResult.Invalid>(DeckValidator.validatePort(80))
        assertIs<ValidationResult.Invalid>(DeckValidator.validatePort(70_000))
    }

    @Test
    fun rejectsUnsafeUrlAndNonAllowlistedCommand() {
        val badFileUrl = DeckAction.OpenUrl("file:///etc/passwd")
        assertIs<ValidationResult.Invalid>(DeckValidator.validateAction(badFileUrl))

        val jsUrl = DeckAction.OpenUrl("javascript:alert(1)")
        assertIs<ValidationResult.Invalid>(DeckValidator.validateAction(jsUrl))

        val validUrl = DeckAction.OpenUrl("https://kotlinlang.org")
        assertIs<ValidationResult.Valid>(DeckValidator.validateAction(validUrl))

        val badCmd = DeckAction.LaunchCommand(commandId = "rm_rf", displayLabel = "Danger")
        assertIs<ValidationResult.Invalid>(DeckValidator.validateAction(badCmd))

        val goodCmd = DeckAction.LaunchCommand(commandId = "terminal", displayLabel = "Terminal")
        assertIs<ValidationResult.Valid>(DeckValidator.validateAction(goodCmd))
    }

    @Test
    fun enforcesMacroDepthStepLimitAndDelayBounds() {
        val tooShortDelay = DeckAction.Delay(2L)
        assertIs<ValidationResult.Invalid>(DeckValidator.validateAction(tooShortDelay))

        val emptyMacro = DeckAction.MacroSequence(emptyList())
        assertIs<ValidationResult.Invalid>(DeckValidator.validateAction(emptyMacro))

        val tooManySteps =
            DeckAction.MacroSequence(
                steps = List(DeckValidator.MAX_MACRO_STEPS + 1) { DeckAction.Delay(50L) },
            )
        assertIs<ValidationResult.Invalid>(DeckValidator.validateAction(tooManySteps))

        val deepMacro =
            DeckAction.MacroSequence(
                steps =
                    listOf(
                        DeckAction.MacroSequence(
                            steps =
                                listOf(
                                    DeckAction.MacroSequence(
                                        steps = listOf(DeckAction.Delay(50L)),
                                    ),
                                ),
                        ),
                    ),
            )
        assertIs<ValidationResult.Invalid>(DeckValidator.validateAction(deepMacro))
    }

    @Test
    fun rejectsDuplicateTileIdsInProfile() {
        val tile =
            DeckTile(
                id = "dup-id",
                label = "Copy",
                iconId = DeckIconId.COPY,
                action = DeckAction.Hotkey(listOf(KeyModifier.CTRL), "C"),
            )
        val profile =
            DeckProfile(
                id = "p1",
                name = "Test",
                tiles = listOf(tile, tile.copy(label = "Copy 2")),
            )
        assertIs<ValidationResult.Invalid>(DeckValidator.validateProfile(profile))
    }
}
