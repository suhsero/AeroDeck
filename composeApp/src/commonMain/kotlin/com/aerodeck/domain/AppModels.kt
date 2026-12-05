package com.aerodeck.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Active operational role selected by the user at launch or in settings.
 */
@Serializable
enum class AppRole {
    UNSELECTED,
    DESKTOP_HOST,
    CLIENT_DECK,
    JUDGE_SPLIT,
}

/**
 * Visual surface theme for AeroDeck's Liquid Glass engine.
 */
@Serializable
enum class GlassThemeMode {
    DARK_GLASS,
    LIGHT_FROSTED,
}

/**
 * Grid span of a [DeckTile] inside the adaptive client deck grid.
 */
@Serializable
enum class TileSpan(
    val columns: Int,
) {
    SINGLE(1),
    WIDE(2),
}

/**
 * Curated icon identifiers rendered via vector paths in [com.aerodeck.ui.components.AeroIcons].
 */
@Serializable
enum class DeckIconId {
    TERMINAL,
    CODE,
    PLAY_PAUSE,
    NEXT_TRACK,
    PREV_TRACK,
    VOLUME_UP,
    VOLUME_DOWN,
    VOLUME_MUTE,
    COPY,
    PASTE,
    SEARCH,
    BUG,
    ROCKET,
    FOLDER,
    GLOBE,
    LOCK,
    WINDOW,
    LAYERS,
    MIC,
    CAMERA,
    SPARKLES,
    BOLT,
    CPU,
    REFRESH,
    SETTINGS,
    PLUS,
    CHECK,
    WARNING,
    CALCULATOR,
    NOTE,
    SHARE,
    ARROW_BACK,
}

/**
 * Accent tint applied to a Liquid Glass tile's specular aura and border highlight.
 */
@Serializable
enum class GlassAccent(
    val displayName: String,
    val argb: Long,
) {
    CYAN("Cyan", 0xFF38BDF8),
    INDIGO("Indigo", 0xFF818CF8),
    VIOLET("Violet", 0xFFA78BFA),
    EMERALD("Emerald", 0xFF34D399),
    AMBER("Amber", 0xFFFBBF24),
    ROSE("Rose", 0xFFFB7185),
    CORAL("Coral", 0xFFFB923C),
    ICE("Ice", 0xFFBAE6FD),
}

/**
 * Supported OS media and audio control operations.
 */
@Serializable
enum class MediaControlType(
    val displayName: String,
) {
    VOLUME_UP("Volume Up"),
    VOLUME_DOWN("Volume Down"),
    VOLUME_MUTE("Mute / Unmute"),
    PLAY_PAUSE("Play / Pause"),
    NEXT_TRACK("Next Track"),
    PREVIOUS_TRACK("Previous Track"),
}

/**
 * Keyboard modifier keys supported for desktop shortcuts.
 */
@Serializable
enum class KeyModifier(
    val label: String,
) {
    CTRL("Ctrl"),
    SHIFT("Shift"),
    ALT("Alt"),
    META("Win/Cmd"),
}

/**
 * Catalog entry for safe, host-allowlisted desktop commands.
 *
 * @property id Stable identifier referenced by [DeckAction.LaunchCommand].
 * @property label Human-readable title displayed in the UI.
 * @property description Short explanation shown in the editor and host logs.
 */
data class AllowlistedCommand(
    val id: String,
    val label: String,
    val description: String,
)

/**
 * Safe desktop applications that a client may request when host command execution is enabled.
 */
object AllowlistedCommands {
    val entries: List<AllowlistedCommand> =
        listOf(
            AllowlistedCommand(
                id = "terminal",
                label = "Terminal",
                description = "Opens the default system terminal window.",
            ),
            AllowlistedCommand(
                id = "calculator",
                label = "Calculator",
                description = "Launches the OS calculator utility.",
            ),
            AllowlistedCommand(
                id = "notepad",
                label = "Scratchpad / Editor",
                description = "Opens the system lightweight text editor.",
            ),
            AllowlistedCommand(
                id = "explorer",
                label = "File Manager",
                description = "Opens the native file explorer.",
            ),
            AllowlistedCommand(
                id = "task_manager",
                label = "Process Monitor",
                description = "Opens the OS process or task monitor.",
            ),
        )

    private val byId: Map<String, AllowlistedCommand> = entries.associateBy { it.id }

    fun find(commandId: String): AllowlistedCommand? = byId[commandId]

    fun isAllowed(commandId: String): Boolean = commandId in byId
}

/**
 * Polymorphic action model executed by the Desktop Host on behalf of a Client Deck tile.
 */
@Serializable
sealed interface DeckAction {
    /**
     * Triggers a keyboard shortcut combination such as `Ctrl+Shift+P`.
     */
    @Serializable
    @SerialName("hotkey")
    data class Hotkey(
        val modifiers: List<KeyModifier>,
        val key: String,
    ) : DeckAction

    /**
     * Copies [text] to the host clipboard and triggers a native paste shortcut.
     */
    @Serializable
    @SerialName("text_snippet")
    data class TextSnippet(
        val text: String,
        val pressEnterAfter: Boolean = false,
    ) : DeckAction

    /**
     * Dispatches an OS-level media or volume control event.
     */
    @Serializable
    @SerialName("media_control")
    data class MediaControl(
        val control: MediaControlType,
    ) : DeckAction

    /**
     * Opens an HTTP or HTTPS URL in the host's default browser.
     */
    @Serializable
    @SerialName("open_url")
    data class OpenUrl(
        val url: String,
    ) : DeckAction

    /**
     * Launches a host-allowlisted utility identified by [commandId].
     */
    @Serializable
    @SerialName("launch_command")
    data class LaunchCommand(
        val commandId: String,
        val displayLabel: String,
    ) : DeckAction

    /**
     * Pauses macro execution for [millis] milliseconds.
     */
    @Serializable
    @SerialName("delay")
    data class Delay(
        val millis: Long,
    ) : DeckAction

    /**
     * Executes an ordered sequence of [steps] on the host.
     */
    @Serializable
    @SerialName("macro_sequence")
    data class MacroSequence(
        val steps: List<DeckAction>,
    ) : DeckAction
}

/**
 * Single interactive glass tile inside a [DeckProfile].
 */
@Serializable
data class DeckTile(
    val id: String,
    val label: String,
    val subtitle: String = "",
    val iconId: DeckIconId,
    val accent: GlassAccent = GlassAccent.CYAN,
    val span: TileSpan = TileSpan.SINGLE,
    val action: DeckAction,
)

/**
 * Named collection of [DeckTile] items representing one page of the macro deck.
 */
@Serializable
data class DeckProfile(
    val id: String,
    val name: String,
    val iconId: DeckIconId = DeckIconId.LAYERS,
    val tiles: List<DeckTile>,
)

/**
 * Persisted application settings shared across platforms.
 */
@Serializable
data class AppSettings(
    val lastRole: AppRole = AppRole.UNSELECTED,
    val themeMode: GlassThemeMode = GlassThemeMode.DARK_GLASS,
    val lastHostAddress: String = "127.0.0.1",
    val lastHostPort: Int = 8765,
    val lastPin: String = "",
    val hostPort: Int = 8765,
    val allowSystemCommands: Boolean = true,
)

/**
 * Produces a concise human-readable summary of a [DeckAction] for tile subtitles or logs.
 */
fun DeckAction.summaryLabel(): String =
    when (this) {
        is DeckAction.Hotkey -> {
            val prefix = modifiers.joinToString("+") { it.label }
            if (prefix.isBlank()) key.uppercase() else "$prefix+${key.uppercase()}"
        }
        is DeckAction.TextSnippet -> {
            val trimmed = text.replace("\n", " ").trim()
            val preview = if (trimmed.length > 22) "${trimmed.take(22)}..." else trimmed
            "Paste \"$preview\""
        }
        is DeckAction.MediaControl -> control.displayName
        is DeckAction.OpenUrl -> url.removePrefix("https://").removePrefix("http://").take(26)
        is DeckAction.LaunchCommand -> displayLabel.ifBlank { commandId }
        is DeckAction.Delay -> "Wait ${millis}ms"
        is DeckAction.MacroSequence -> "${steps.size}-step macro"
    }
