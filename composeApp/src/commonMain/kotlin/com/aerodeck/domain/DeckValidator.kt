package com.aerodeck.domain

/**
 * Result of validating a domain object or user input before persistence or execution.
 */
sealed interface ValidationResult {
    data object Valid : ValidationResult

    data class Invalid(
        val errors: List<String>,
    ) : ValidationResult
}

/**
 * Pure validation rules for profiles, tiles, actions, and connection parameters.
 */
object DeckValidator {
    const val MAX_MACRO_DEPTH = 2
    const val MAX_MACRO_STEPS = 20
    const val MIN_DELAY_MS = 10L
    const val MAX_DELAY_MS = 10_000L
    const val MIN_PORT = 1024
    const val MAX_PORT = 65_535
    const val PIN_LENGTH = 4

    /**
     * Validates a 4-digit numeric pairing PIN.
     */
    fun validatePin(pin: String): ValidationResult {
        val errors = mutableListOf<String>()
        if (pin.length != PIN_LENGTH || !pin.all { it.isDigit() }) {
            errors += "PIN must be exactly $PIN_LENGTH digits."
        }
        return errors.toResult()
    }

    /**
     * Validates a TCP/UDP port within the non-privileged user range (`1024..65535`).
     */
    fun validatePort(port: Int): ValidationResult {
        val errors = mutableListOf<String>()
        if (port !in MIN_PORT..MAX_PORT) {
            errors += "Port must be between $MIN_PORT and $MAX_PORT."
        }
        return errors.toResult()
    }

    /**
     * Validates a [DeckAction] recursively up to [MAX_MACRO_DEPTH] nesting levels.
     */
    fun validateAction(
        action: DeckAction,
        depth: Int = 0,
    ): ValidationResult {
        val errors = mutableListOf<String>()
        collectActionErrors(action, depth, errors)
        return errors.toResult()
    }

    /**
     * Validates a [DeckTile] including its label and assigned [DeckAction].
     */
    fun validateTile(tile: DeckTile): ValidationResult {
        val errors = mutableListOf<String>()
        if (tile.id.isBlank()) {
            errors += "Tile ID cannot be blank."
        }
        if (tile.label.isBlank()) {
            errors += "Tile label cannot be blank."
        } else if (tile.label.length > 32) {
            errors += "Tile label must be at most 32 characters."
        }
        collectActionErrors(tile.action, 0, errors)
        return errors.toResult()
    }

    /**
     * Validates a [DeckProfile], its tile IDs for uniqueness, and every contained tile.
     */
    fun validateProfile(profile: DeckProfile): ValidationResult {
        val errors = mutableListOf<String>()
        if (profile.id.isBlank()) {
            errors += "Profile ID cannot be blank."
        }
        if (profile.name.isBlank()) {
            errors += "Profile name cannot be blank."
        } else if (profile.name.length > 28) {
            errors += "Profile name must be at most 28 characters."
        }
        val tileIds = mutableSetOf<String>()
        profile.tiles.forEachIndexed { index, tile ->
            if (!tileIds.add(tile.id)) {
                errors += "Duplicate tile ID '${tile.id}' in profile '${profile.name}'."
            }
            val tileResult = validateTile(tile)
            if (tileResult is ValidationResult.Invalid) {
                tileResult.errors.forEach { err ->
                    errors += "Tile #${index + 1} (${tile.label.ifBlank { tile.id }}): $err"
                }
            }
        }
        return errors.toResult()
    }

    /**
     * Validates a non-empty list of [DeckProfile] objects and checks profile ID uniqueness.
     */
    fun validateProfiles(profiles: List<DeckProfile>): ValidationResult {
        val errors = mutableListOf<String>()
        if (profiles.isEmpty()) {
            errors += "At least one profile is required."
        }
        val profileIds = mutableSetOf<String>()
        profiles.forEach { profile ->
            if (!profileIds.add(profile.id)) {
                errors += "Duplicate profile ID '${profile.id}'."
            }
            val result = validateProfile(profile)
            if (result is ValidationResult.Invalid) {
                errors += result.errors
            }
        }
        return errors.toResult()
    }

    private fun collectActionErrors(
        action: DeckAction,
        depth: Int,
        errors: MutableList<String>,
    ) {
        when (action) {
            is DeckAction.Hotkey -> {
                if (action.key.isBlank()) {
                    errors += "Hotkey primary key cannot be blank."
                } else if (action.key.length > 16) {
                    errors += "Hotkey key name is too long."
                }
            }

            is DeckAction.TextSnippet -> {
                if (action.text.isEmpty()) {
                    errors += "Text snippet cannot be empty."
                } else if (action.text.length > 4000) {
                    errors += "Text snippet cannot exceed 4000 characters."
                }
            }

            is DeckAction.MediaControl -> Unit

            is DeckAction.OpenUrl -> {
                val normalized = action.url.trim().lowercase()
                val hasAllowedScheme = normalized.startsWith("https://") || normalized.startsWith("http://")
                if (!hasAllowedScheme || normalized.length <= 10 || normalized.contains(' ')) {
                    errors += "URL must be a valid http:// or https:// address."
                }
            }

            is DeckAction.LaunchCommand -> {
                if (!AllowlistedCommands.isAllowed(action.commandId)) {
                    errors += "Command '${action.commandId}' is not in the host allowlist."
                }
            }

            is DeckAction.Delay -> {
                if (action.millis !in MIN_DELAY_MS..MAX_DELAY_MS) {
                    errors += "Delay must be between ${MIN_DELAY_MS}ms and ${MAX_DELAY_MS}ms."
                }
            }

            is DeckAction.MacroSequence -> {
                if (depth >= MAX_MACRO_DEPTH) {
                    errors += "Macro nesting exceeds maximum depth of $MAX_MACRO_DEPTH."
                    return
                }
                if (action.steps.isEmpty()) {
                    errors += "Macro sequence must contain at least one step."
                } else if (action.steps.size > MAX_MACRO_STEPS) {
                    errors += "Macro sequence cannot exceed $MAX_MACRO_STEPS steps."
                }
                action.steps.forEach { step ->
                    collectActionErrors(step, depth + 1, errors)
                }
            }
        }
    }

    private fun List<String>.toResult(): ValidationResult =
        if (isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(this)
}
