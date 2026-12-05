package com.aerodeck.data

import com.aerodeck.domain.AppSettings
import com.aerodeck.domain.DeckProfile
import com.aerodeck.domain.DeckValidator
import com.aerodeck.domain.ValidationResult
import com.aerodeck.network.AeroJson
import com.aerodeck.network.AeroPrettyJson
import com.aerodeck.platform.KeyValueStorage
import kotlinx.serialization.builtins.ListSerializer

/**
 * Persists and validates AeroDeck profiles and user preferences using [KeyValueStorage].
 */
class ProfileRepository(
    private val storage: KeyValueStorage,
) {
    private val profilesSerializer = ListSerializer(DeckProfile.serializer())

    /**
     * Loads persisted profiles or seeds [FactoryPresets.defaultProfiles] if none exist yet.
     */
    fun loadProfiles(): List<DeckProfile> {
        val raw = storage.readText(PROFILES_FILE)
        if (raw.isNullOrBlank()) {
            val defaults = FactoryPresets.defaultProfiles()
            saveProfiles(defaults)
            return defaults
        }
        val decoded =
            runCatching {
                AeroJson.decodeFromString(profilesSerializer, raw)
            }.getOrNull()

        return if (decoded != null && DeckValidator.validateProfiles(decoded) is ValidationResult.Valid) {
            decoded
        } else {
            val defaults = FactoryPresets.defaultProfiles()
            saveProfiles(defaults)
            defaults
        }
    }

    /**
     * Saves [profiles] to local JSON storage.
     */
    fun saveProfiles(profiles: List<DeckProfile>) {
        val encoded = AeroPrettyJson.encodeToString(profilesSerializer, profiles)
        storage.writeText(PROFILES_FILE, encoded)
    }

    /**
     * Exports [profiles] as formatted JSON for sharing or backup.
     */
    fun exportProfilesJson(profiles: List<DeckProfile>): String =
        AeroPrettyJson.encodeToString(profilesSerializer, profiles)

    /**
     * Parses and validates an imported JSON profile bundle before saving it.
     */
    fun importProfilesJson(json: String): Result<List<DeckProfile>> =
        runCatching {
            val parsed = AeroJson.decodeFromString(profilesSerializer, json.trim())
            when (val validation = DeckValidator.validateProfiles(parsed)) {
                ValidationResult.Valid -> {
                    saveProfiles(parsed)
                    parsed
                }
                is ValidationResult.Invalid -> {
                    throw IllegalArgumentException(validation.errors.firstOrNull() ?: "Invalid profile JSON.")
                }
            }
        }

    /**
     * Restores factory default presets on disk and returns them.
     */
    fun resetToDefaults(): List<DeckProfile> {
        val defaults = FactoryPresets.defaultProfiles()
        saveProfiles(defaults)
        return defaults
    }

    /**
     * Loads persisted application settings or returns defaults.
     */
    fun loadSettings(): AppSettings {
        val raw = storage.readText(SETTINGS_FILE) ?: return AppSettings()
        return runCatching {
            AeroJson.decodeFromString(AppSettings.serializer(), raw)
        }.getOrDefault(AppSettings())
    }

    /**
     * Saves [settings] to local JSON storage.
     */
    fun saveSettings(settings: AppSettings) {
        val encoded = AeroPrettyJson.encodeToString(AppSettings.serializer(), settings)
        storage.writeText(SETTINGS_FILE, encoded)
    }

    companion object {
        private const val PROFILES_FILE = "profiles.json"
        private const val SETTINGS_FILE = "settings.json"
    }
}
