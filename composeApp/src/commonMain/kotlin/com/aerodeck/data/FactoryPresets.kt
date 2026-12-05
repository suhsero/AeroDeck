package com.aerodeck.data

import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.DeckProfile
import com.aerodeck.domain.DeckTile
import com.aerodeck.domain.GlassAccent
import com.aerodeck.domain.KeyModifier
import com.aerodeck.domain.MediaControlType
import com.aerodeck.domain.TileSpan

/**
 * Curated factory profiles preloaded on first launch so AeroDeck is immediately demo-ready.
 */
object FactoryPresets {
    fun defaultProfiles(): List<DeckProfile> =
        listOf(
            developerProfile(),
            mediaAudioProfile(),
            systemProfile(),
        )

    private fun developerProfile(): DeckProfile =
        DeckProfile(
            id = "dev-studio",
            name = "Developer",
            iconId = DeckIconId.CODE,
            tiles =
                listOf(
                    DeckTile(
                        id = "dev-cmd-palette",
                        label = "Command Palette",
                        subtitle = "Ctrl+Shift+P",
                        iconId = DeckIconId.SEARCH,
                        accent = GlassAccent.CYAN,
                        span = TileSpan.WIDE,
                        action =
                            DeckAction.Hotkey(
                                modifiers = listOf(KeyModifier.CTRL, KeyModifier.SHIFT),
                                key = "P",
                            ),
                    ),
                    DeckTile(
                        id = "dev-copy",
                        label = "Copy",
                        subtitle = "Ctrl+C",
                        iconId = DeckIconId.COPY,
                        accent = GlassAccent.INDIGO,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.Hotkey(
                                modifiers = listOf(KeyModifier.CTRL),
                                key = "C",
                            ),
                    ),
                    DeckTile(
                        id = "dev-paste",
                        label = "Paste",
                        subtitle = "Ctrl+V",
                        iconId = DeckIconId.PASTE,
                        accent = GlassAccent.VIOLET,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.Hotkey(
                                modifiers = listOf(KeyModifier.CTRL),
                                key = "V",
                            ),
                    ),
                    DeckTile(
                        id = "dev-kt-flow",
                        label = "StateFlow Snippet",
                        subtitle = "Paste Kotlin",
                        iconId = DeckIconId.SPARKLES,
                        accent = GlassAccent.EMERALD,
                        span = TileSpan.WIDE,
                        action =
                            DeckAction.TextSnippet(
                                text =
                                    "private val _state = MutableStateFlow(UiState())\n" +
                                        "val state: StateFlow<UiState> = _state.asStateFlow()",
                                pressEnterAfter = false,
                            ),
                    ),
                    DeckTile(
                        id = "dev-git-status",
                        label = "Git Status Macro",
                        subtitle = "Macro -> Enter",
                        iconId = DeckIconId.TERMINAL,
                        accent = GlassAccent.AMBER,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.MacroSequence(
                                steps =
                                    listOf(
                                        DeckAction.TextSnippet("git status -sb", pressEnterAfter = false),
                                        DeckAction.Delay(120L),
                                        DeckAction.Hotkey(modifiers = emptyList(), key = "ENTER"),
                                    ),
                            ),
                    ),
                    DeckTile(
                        id = "dev-kotlin-docs",
                        label = "Kotlin Docs",
                        subtitle = "kotlinlang.org",
                        iconId = DeckIconId.GLOBE,
                        accent = GlassAccent.ICE,
                        span = TileSpan.SINGLE,
                        action = DeckAction.OpenUrl("https://kotlinlang.org/docs/multiplatform.html"),
                    ),
                ),
        )

    private fun mediaAudioProfile(): DeckProfile =
        DeckProfile(
            id = "media-audio",
            name = "Media & Audio",
            iconId = DeckIconId.PLAY_PAUSE,
            tiles =
                listOf(
                    DeckTile(
                        id = "media-play-pause",
                        label = "Play / Pause",
                        subtitle = "Global Media",
                        iconId = DeckIconId.PLAY_PAUSE,
                        accent = GlassAccent.EMERALD,
                        span = TileSpan.WIDE,
                        action = DeckAction.MediaControl(MediaControlType.PLAY_PAUSE),
                    ),
                    DeckTile(
                        id = "media-prev",
                        label = "Previous",
                        subtitle = "Track",
                        iconId = DeckIconId.PREV_TRACK,
                        accent = GlassAccent.INDIGO,
                        span = TileSpan.SINGLE,
                        action = DeckAction.MediaControl(MediaControlType.PREVIOUS_TRACK),
                    ),
                    DeckTile(
                        id = "media-next",
                        label = "Next",
                        subtitle = "Track",
                        iconId = DeckIconId.NEXT_TRACK,
                        accent = GlassAccent.CYAN,
                        span = TileSpan.SINGLE,
                        action = DeckAction.MediaControl(MediaControlType.NEXT_TRACK),
                    ),
                    DeckTile(
                        id = "media-vol-down",
                        label = "Vol -",
                        subtitle = "System Audio",
                        iconId = DeckIconId.VOLUME_DOWN,
                        accent = GlassAccent.VIOLET,
                        span = TileSpan.SINGLE,
                        action = DeckAction.MediaControl(MediaControlType.VOLUME_DOWN),
                    ),
                    DeckTile(
                        id = "media-vol-up",
                        label = "Vol +",
                        subtitle = "System Audio",
                        iconId = DeckIconId.VOLUME_UP,
                        accent = GlassAccent.AMBER,
                        span = TileSpan.SINGLE,
                        action = DeckAction.MediaControl(MediaControlType.VOLUME_UP),
                    ),
                    DeckTile(
                        id = "media-mute",
                        label = "Mute Audio",
                        subtitle = "Toggle Output",
                        iconId = DeckIconId.VOLUME_MUTE,
                        accent = GlassAccent.ROSE,
                        span = TileSpan.WIDE,
                        action = DeckAction.MediaControl(MediaControlType.VOLUME_MUTE),
                    ),
                ),
        )

    private fun systemProfile(): DeckProfile =
        DeckProfile(
            id = "system-ops",
            name = "System",
            iconId = DeckIconId.CPU,
            tiles =
                listOf(
                    DeckTile(
                        id = "sys-terminal",
                        label = "Terminal",
                        subtitle = "Safe Launch",
                        iconId = DeckIconId.TERMINAL,
                        accent = GlassAccent.CYAN,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.LaunchCommand(
                                commandId = "terminal",
                                displayLabel = "Terminal",
                            ),
                    ),
                    DeckTile(
                        id = "sys-explorer",
                        label = "Files",
                        subtitle = "File Manager",
                        iconId = DeckIconId.FOLDER,
                        accent = GlassAccent.AMBER,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.LaunchCommand(
                                commandId = "explorer",
                                displayLabel = "File Manager",
                            ),
                    ),
                    DeckTile(
                        id = "sys-calc",
                        label = "Calculator",
                        subtitle = "Utility",
                        iconId = DeckIconId.CALCULATOR,
                        accent = GlassAccent.EMERALD,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.LaunchCommand(
                                commandId = "calculator",
                                displayLabel = "Calculator",
                            ),
                    ),
                    DeckTile(
                        id = "sys-task-mgr",
                        label = "Task Monitor",
                        subtitle = "Diagnostics",
                        iconId = DeckIconId.CPU,
                        accent = GlassAccent.CORAL,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.LaunchCommand(
                                commandId = "task_manager",
                                displayLabel = "Process Monitor",
                            ),
                    ),
                    DeckTile(
                        id = "sys-app-switch",
                        label = "Switch Window",
                        subtitle = "Alt+Tab",
                        iconId = DeckIconId.WINDOW,
                        accent = GlassAccent.INDIGO,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.Hotkey(
                                modifiers = listOf(KeyModifier.ALT),
                                key = "TAB",
                            ),
                    ),
                    DeckTile(
                        id = "sys-desktop",
                        label = "Show Desktop",
                        subtitle = "Win+D",
                        iconId = DeckIconId.LAYERS,
                        accent = GlassAccent.VIOLET,
                        span = TileSpan.SINGLE,
                        action =
                            DeckAction.Hotkey(
                                modifiers = listOf(KeyModifier.META),
                                key = "D",
                            ),
                    ),
                ),
        )
}
