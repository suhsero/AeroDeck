package com.aerodeck.platform

import com.aerodeck.domain.AllowlistedCommands
import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.KeyModifier
import com.aerodeck.domain.MediaControlType
import com.aerodeck.domain.summaryLabel
import com.aerodeck.network.ActionExecutionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.awt.GraphicsEnvironment
import java.awt.Robot
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.event.KeyEvent
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.URI

actual class ActionExecutor {
    private val mutex = Mutex()
    private val osName = System.getProperty("os.name").lowercase()
    private val isMac = osName.contains("mac")
    private val isWindows = osName.contains("win")

    private val robot: Robot? by lazy {
        if (GraphicsEnvironment.isHeadless()) {
            null
        } else {
            runCatching { Robot().apply { autoDelay = 12 } }.getOrNull()
        }
    }

    private var winMediaProcess: Process? = null
    private var winMediaWriter: BufferedWriter? = null

    actual suspend fun execute(
        action: DeckAction,
        allowSystemCommands: Boolean,
    ): ActionExecutionResult =
        withContext(Dispatchers.IO) {
            runCatching {
                executeInternal(action, allowSystemCommands)
            }.getOrElse { err ->
                ActionExecutionResult(
                    success = false,
                    message = err.message ?: "Execution error",
                )
            }
        }

    actual fun close() {
        runCatching {
            winMediaWriter?.close()
            winMediaProcess?.destroy()
        }
        winMediaWriter = null
        winMediaProcess = null
    }

    private suspend fun executeInternal(
        action: DeckAction,
        allowSystemCommands: Boolean,
    ): ActionExecutionResult =
        when (action) {
            is DeckAction.Hotkey ->
                mutex.withLock {
                    val r = robot ?: return ActionExecutionResult(false, "Headless environment: Robot unavailable")
                    val modCodes = action.modifiers.map { it.toAwtKeyCode(isMac) }
                    val primaryCode =
                        resolveKeyCode(action.key)
                            ?: return ActionExecutionResult(false, "Unsupported key: ${action.key}")

                    modCodes.forEach { r.keyPress(it) }
                    r.keyPress(primaryCode)
                    r.keyRelease(primaryCode)
                    modCodes.asReversed().forEach { r.keyRelease(it) }
                    ActionExecutionResult(true, "Triggered ${action.summaryLabel()}")
                }

            is DeckAction.TextSnippet ->
                mutex.withLock {
                    val r = robot ?: return ActionExecutionResult(false, "Headless environment: Robot unavailable")
                    val clipboard = Toolkit.getDefaultToolkit().systemClipboard
                    clipboard.setContents(StringSelection(action.text), null)
                    delay(30L)
                    val pasteModifier = if (isMac) KeyEvent.VK_META else KeyEvent.VK_CONTROL
                    r.keyPress(pasteModifier)
                    r.keyPress(KeyEvent.VK_V)
                    r.keyRelease(KeyEvent.VK_V)
                    r.keyRelease(pasteModifier)
                    if (action.pressEnterAfter) {
                        delay(40L)
                        r.keyPress(KeyEvent.VK_ENTER)
                        r.keyRelease(KeyEvent.VK_ENTER)
                    }
                    ActionExecutionResult(true, "Pasted ${action.text.length} chars")
                }

            is DeckAction.MediaControl ->
                mutex.withLock {
                    dispatchMediaControl(action.control)
                }

            is DeckAction.OpenUrl -> {
                val trimmed = action.url.trim()
                val lower = trimmed.lowercase()
                if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
                    return ActionExecutionResult(false, "Blocked non-HTTP URL")
                }
                if (!Desktop.isDesktopSupported()) {
                    return ActionExecutionResult(false, "Desktop browse API unavailable")
                }
                Desktop.getDesktop().browse(URI(trimmed))
                ActionExecutionResult(true, "Opened $trimmed")
            }

            is DeckAction.LaunchCommand -> {
                if (!allowSystemCommands) {
                    return ActionExecutionResult(false, "Blocked by host: system commands disabled")
                }
                if (!AllowlistedCommands.isAllowed(action.commandId)) {
                    return ActionExecutionResult(false, "Command '${action.commandId}' is not allowlisted")
                }
                launchAllowlistedCommand(action.commandId)
            }

            is DeckAction.Delay -> {
                delay(action.millis.coerceIn(10L, 10_000L))
                ActionExecutionResult(true, "Waited ${action.millis}ms")
            }

            is DeckAction.MacroSequence -> {
                for (step in action.steps) {
                    val res = executeInternal(step, allowSystemCommands)
                    if (!res.success) return res
                }
                ActionExecutionResult(true, "Executed ${action.steps.size}-step macro")
            }
        }

    private fun dispatchMediaControl(control: MediaControlType): ActionExecutionResult =
        when {
            isWindows -> {
                val vk =
                    when (control) {
                        MediaControlType.VOLUME_MUTE -> 0xAD
                        MediaControlType.VOLUME_DOWN -> 0xAE
                        MediaControlType.VOLUME_UP -> 0xAF
                        MediaControlType.NEXT_TRACK -> 0xB0
                        MediaControlType.PREVIOUS_TRACK -> 0xB1
                        MediaControlType.PLAY_PAUSE -> 0xB3
                    }
                sendWindowsVirtualKey(vk)
                ActionExecutionResult(true, "Media: ${control.displayName}")
            }

            isMac -> {
                val script =
                    when (control) {
                        MediaControlType.VOLUME_UP ->
                            "set volume output volume ((output volume of (get volume settings)) + 6)"
                        MediaControlType.VOLUME_DOWN ->
                            "set volume output volume ((output volume of (get volume settings)) - 6)"
                        MediaControlType.VOLUME_MUTE ->
                            "set volume output muted (not (output muted of (get volume settings)))"
                        MediaControlType.PLAY_PAUSE ->
                            "tell application \"System Events\" to key code 16 using {command down}"
                        MediaControlType.NEXT_TRACK ->
                            "tell application \"Music\" to next track"
                        MediaControlType.PREVIOUS_TRACK ->
                            "tell application \"Music\" to previous track"
                    }
                ProcessBuilder("osascript", "-e", script).start()
                ActionExecutionResult(true, "Media: ${control.displayName}")
            }

            else -> {
                val cmd =
                    when (control) {
                        MediaControlType.VOLUME_UP -> listOf("pactl", "set-sink-volume", "@DEFAULT_SINK@", "+5%")
                        MediaControlType.VOLUME_DOWN -> listOf("pactl", "set-sink-volume", "@DEFAULT_SINK@", "-5%")
                        MediaControlType.VOLUME_MUTE -> listOf("pactl", "set-sink-mute", "@DEFAULT_SINK@", "toggle")
                        MediaControlType.PLAY_PAUSE -> listOf("playerctl", "play-pause")
                        MediaControlType.NEXT_TRACK -> listOf("playerctl", "next")
                        MediaControlType.PREVIOUS_TRACK -> listOf("playerctl", "previous")
                    }
                ProcessBuilder(cmd).start()
                ActionExecutionResult(true, "Media: ${control.displayName}")
            }
        }

    private fun sendWindowsVirtualKey(vkCode: Int) {
        val writer = ensureWindowsMediaWriter()
        writer.write("[AeroMediaKey]::Press($vkCode)")
        writer.newLine()
        writer.flush()
    }

    private fun ensureWindowsMediaWriter(): BufferedWriter {
        val existingProcess = winMediaProcess
        val existingWriter = winMediaWriter
        if (existingProcess != null && existingProcess.isAlive && existingWriter != null) {
            return existingWriter
        }
        val process =
            ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-NoLogo",
                "-ExecutionPolicy",
                "Bypass",
                "-Command",
                "-",
            ).redirectErrorStream(true).start()

        val writer = BufferedWriter(OutputStreamWriter(process.outputStream, Charsets.UTF_8))
        val csharpType =
            "Add-Type -TypeDefinition 'using System.Runtime.InteropServices; " +
                "public static class AeroMediaKey { " +
                "[DllImport(\"user32.dll\")] " +
                "public static extern void keybd_event(" +
                "byte bVk, byte bScan, uint dwFlags, System.UIntPtr dwExtraInfo); " +
                "public static void Press(byte vk) { keybd_event(vk, 0, 0, System.UIntPtr.Zero); " +
                "keybd_event(vk, 0, 2, System.UIntPtr.Zero); } }'"
        writer.write(csharpType)
        writer.newLine()
        writer.flush()

        winMediaProcess = process
        winMediaWriter = writer
        return writer
    }

    private fun launchAllowlistedCommand(commandId: String): ActionExecutionResult {
        val command: List<String> =
            when {
                isWindows ->
                    when (commandId) {
                        "terminal" -> listOf("cmd.exe", "/c", "start", "cmd.exe")
                        "calculator" -> listOf("cmd.exe", "/c", "start", "calc.exe")
                        "notepad" -> listOf("cmd.exe", "/c", "start", "notepad.exe")
                        "explorer" -> listOf("explorer.exe")
                        "task_manager" -> listOf("cmd.exe", "/c", "start", "taskmgr.exe")
                        else -> return ActionExecutionResult(false, "Unknown command: $commandId")
                    }

                isMac ->
                    when (commandId) {
                        "terminal" -> listOf("open", "-a", "Terminal")
                        "calculator" -> listOf("open", "-a", "Calculator")
                        "notepad" -> listOf("open", "-a", "TextEdit")
                        "explorer" -> listOf("open", ".")
                        "task_manager" -> listOf("open", "-a", "Activity Monitor")
                        else -> return ActionExecutionResult(false, "Unknown command: $commandId")
                    }

                else ->
                    when (commandId) {
                        "terminal" -> listOf("x-terminal-emulator")
                        "calculator" -> listOf("gnome-calculator")
                        "notepad" -> listOf("gedit")
                        "explorer" -> listOf("xdg-open", System.getProperty("user.home"))
                        "task_manager" -> listOf("gnome-system-monitor")
                        else -> return ActionExecutionResult(false, "Unknown command: $commandId")
                    }
            }

        ProcessBuilder(command).start()
        val label = AllowlistedCommands.find(commandId)?.label ?: commandId
        return ActionExecutionResult(true, "Launched $label")
    }

    private fun KeyModifier.toAwtKeyCode(isMacOs: Boolean): Int =
        when (this) {
            KeyModifier.CTRL -> KeyEvent.VK_CONTROL
            KeyModifier.SHIFT -> KeyEvent.VK_SHIFT
            KeyModifier.ALT -> KeyEvent.VK_ALT
            KeyModifier.META -> if (isMacOs) KeyEvent.VK_META else KeyEvent.VK_WINDOWS
        }

    private fun resolveKeyCode(rawKey: String): Int? {
        val key = rawKey.trim().uppercase()
        if (key.length == 1) {
            val ch = key[0]
            if (ch in 'A'..'Z' || ch in '0'..'9') {
                return ch.code
            }
        }
        return when (key) {
            "ENTER", "RETURN" -> KeyEvent.VK_ENTER
            "TAB" -> KeyEvent.VK_TAB
            "SPACE" -> KeyEvent.VK_SPACE
            "ESC", "ESCAPE" -> KeyEvent.VK_ESCAPE
            "BACKSPACE" -> KeyEvent.VK_BACK_SPACE
            "DELETE", "DEL" -> KeyEvent.VK_DELETE
            "UP" -> KeyEvent.VK_UP
            "DOWN" -> KeyEvent.VK_DOWN
            "LEFT" -> KeyEvent.VK_LEFT
            "RIGHT" -> KeyEvent.VK_RIGHT
            "HOME" -> KeyEvent.VK_HOME
            "END" -> KeyEvent.VK_END
            "PAGE_UP", "PGUP" -> KeyEvent.VK_PAGE_UP
            "PAGE_DOWN", "PGDN" -> KeyEvent.VK_PAGE_DOWN
            "F1" -> KeyEvent.VK_F1
            "F2" -> KeyEvent.VK_F2
            "F3" -> KeyEvent.VK_F3
            "F4" -> KeyEvent.VK_F4
            "F5" -> KeyEvent.VK_F5
            "F6" -> KeyEvent.VK_F6
            "F7" -> KeyEvent.VK_F7
            "F8" -> KeyEvent.VK_F8
            "F9" -> KeyEvent.VK_F9
            "F10" -> KeyEvent.VK_F10
            "F11" -> KeyEvent.VK_F11
            "F12" -> KeyEvent.VK_F12
            "/" -> KeyEvent.VK_SLASH
            "\\" -> KeyEvent.VK_BACK_SLASH
            "." -> KeyEvent.VK_PERIOD
            "," -> KeyEvent.VK_COMMA
            "-" -> KeyEvent.VK_MINUS
            "=" -> KeyEvent.VK_EQUALS
            else -> null
        }
    }
}
