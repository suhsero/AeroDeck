package com.aerodeck.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aerodeck.domain.AllowlistedCommands
import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.DeckTile
import com.aerodeck.domain.DeckValidator
import com.aerodeck.domain.GlassAccent
import com.aerodeck.domain.KeyModifier
import com.aerodeck.domain.MediaControlType
import com.aerodeck.domain.TileSpan
import com.aerodeck.domain.ValidationResult
import com.aerodeck.platform.PlatformInfo
import com.aerodeck.ui.theme.LocalGlassPalette
import com.aerodeck.ui.theme.toColor

private enum class ActionEditorKind(
    val label: String,
) {
    HOTKEY("Hotkey"),
    SNIPPET("Snippet"),
    MEDIA("Media"),
    URL("Open URL"),
    COMMAND("Safe App"),
    MACRO("Macro"),
}

/**
 * In-app visual editor dialog for creating or modifying a [DeckTile] and its [DeckAction].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TileEditorDialog(
    initialTile: DeckTile?,
    onDismiss: () -> Unit,
    onSave: (DeckTile, Boolean) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val palette = LocalGlassPalette.current
    val isNew = initialTile == null

    var label by remember(initialTile) { mutableStateOf(initialTile?.label ?: "New Action") }
    var subtitle by remember(initialTile) { mutableStateOf(initialTile?.subtitle ?: "") }
    var iconId by remember(initialTile) { mutableStateOf(initialTile?.iconId ?: DeckIconId.BOLT) }
    var accent by remember(initialTile) { mutableStateOf(initialTile?.accent ?: GlassAccent.CYAN) }
    var span by remember(initialTile) { mutableStateOf(initialTile?.span ?: TileSpan.SINGLE) }

    val initialAction = initialTile?.action ?: DeckAction.Hotkey(listOf(KeyModifier.CTRL), "C")
    var actionKind by remember(initialTile) {
        mutableStateOf(
            when (initialAction) {
                is DeckAction.Hotkey -> ActionEditorKind.HOTKEY
                is DeckAction.TextSnippet -> ActionEditorKind.SNIPPET
                is DeckAction.MediaControl -> ActionEditorKind.MEDIA
                is DeckAction.OpenUrl -> ActionEditorKind.URL
                is DeckAction.LaunchCommand -> ActionEditorKind.COMMAND
                is DeckAction.Delay,
                is DeckAction.MacroSequence,
                -> ActionEditorKind.MACRO
            },
        )
    }

    var hotkeyModifiers by remember(initialTile) {
        mutableStateOf((initialAction as? DeckAction.Hotkey)?.modifiers ?: listOf(KeyModifier.CTRL))
    }
    var hotkeyKey by remember(initialTile) {
        mutableStateOf((initialAction as? DeckAction.Hotkey)?.key ?: "C")
    }
    var snippetText by remember(initialTile) {
        mutableStateOf((initialAction as? DeckAction.TextSnippet)?.text ?: "println(\"Hello AeroDeck!\")")
    }
    var snippetPressEnter by remember(initialTile) {
        mutableStateOf((initialAction as? DeckAction.TextSnippet)?.pressEnterAfter ?: false)
    }
    var mediaControl by remember(initialTile) {
        mutableStateOf((initialAction as? DeckAction.MediaControl)?.control ?: MediaControlType.PLAY_PAUSE)
    }
    var urlValue by remember(initialTile) {
        mutableStateOf((initialAction as? DeckAction.OpenUrl)?.url ?: "https://kotlinlang.org")
    }
    var commandId by remember(initialTile) {
        mutableStateOf(
            (initialAction as? DeckAction.LaunchCommand)?.commandId
                ?: AllowlistedCommands.entries.first().id,
        )
    }
    var macroText by remember(initialTile) {
        val macro = initialAction as? DeckAction.MacroSequence
        val firstSnippet =
            macro
                ?.steps
                ?.filterIsInstance<DeckAction.TextSnippet>()
                ?.firstOrNull()
                ?.text
                ?: "git status"
        mutableStateOf(firstSnippet)
    }
    var macroDelayMs by remember(initialTile) {
        val macro = initialAction as? DeckAction.MacroSequence
        val firstDelay =
            macro
                ?.steps
                ?.filterIsInstance<DeckAction.Delay>()
                ?.firstOrNull()
                ?.millis ?: 150L
        mutableStateOf(firstDelay.toString())
    }
    var macroPressEnter by remember(initialTile) { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier =
                Modifier
                    .widthIn(max = 520.dp)
                    .heightIn(max = 640.dp)
                    .fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = 18.dp,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isNew) "Create Glass Tile" else "Edit Glass Tile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Tile Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Tile Span",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPill(
                        label = "1x1 Compact",
                        selected = span == TileSpan.SINGLE,
                        onClick = { span = TileSpan.SINGLE },
                    )
                    LiquidGlassPill(
                        label = "2x1 Wide",
                        selected = span == TileSpan.WIDE,
                        onClick = { span = TileSpan.WIDE },
                    )
                }

                Text(
                    text = "Glass Accent Tint",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassAccent.entries.forEach { candidate ->
                        val color = candidate.toColor(palette.isDark)
                        Box(
                            modifier =
                                Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (accent == candidate) 2.5.dp else 1.dp,
                                        color = if (accent == candidate) Color.White else palette.glassBorderDim,
                                        shape = CircleShape,
                                    ).clickable { accent = candidate },
                        )
                    }
                }

                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeckIconId.entries.take(18).forEach { candidate ->
                        val selected = candidate == iconId
                        Box(
                            modifier =
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) {
                                            accent.toColor(palette.isDark).copy(alpha = 0.28f)
                                        } else {
                                            palette.glassFillTop
                                        },
                                    ).border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color =
                                            if (selected) {
                                                accent.toColor(
                                                    palette.isDark,
                                                )
                                            } else {
                                                palette.glassBorderDim
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                    ).clickable { iconId = candidate },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AeroIcons.forId(candidate),
                                contentDescription = candidate.name,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "Action Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionEditorKind.entries.forEach { kind ->
                        LiquidGlassPill(
                            label = kind.label,
                            selected = actionKind == kind,
                            onClick = { actionKind = kind },
                        )
                    }
                }

                when (actionKind) {
                    ActionEditorKind.HOTKEY -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KeyModifier.entries.forEach { mod ->
                                val active = mod in hotkeyModifiers
                                LiquidGlassPill(
                                    label = mod.label,
                                    selected = active,
                                    onClick = {
                                        hotkeyModifiers =
                                            if (active) {
                                                hotkeyModifiers - mod
                                            } else {
                                                hotkeyModifiers + mod
                                            }
                                    },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = hotkeyKey,
                            onValueChange = { hotkeyKey = it },
                            label = { Text("Primary Key (e.g. C, P, TAB, ENTER, F5)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    ActionEditorKind.SNIPPET -> {
                        OutlinedTextField(
                            value = snippetText,
                            onValueChange = { snippetText = it },
                            label = { Text("Text or Code Snippet") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = snippetPressEnter,
                                onCheckedChange = { snippetPressEnter = it },
                            )
                            Text(
                                text = "Press Enter after pasting",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    ActionEditorKind.MEDIA -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MediaControlType.entries.forEach { type ->
                                LiquidGlassPill(
                                    label = type.displayName,
                                    selected = mediaControl == type,
                                    onClick = { mediaControl = type },
                                )
                            }
                        }
                    }

                    ActionEditorKind.URL -> {
                        OutlinedTextField(
                            value = urlValue,
                            onValueChange = { urlValue = it },
                            label = { Text("URL (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    ActionEditorKind.COMMAND -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AllowlistedCommands.entries.forEach { entry ->
                                LiquidGlassPill(
                                    label = entry.label,
                                    selected = commandId == entry.id,
                                    onClick = { commandId = entry.id },
                                )
                            }
                        }
                    }

                    ActionEditorKind.MACRO -> {
                        OutlinedTextField(
                            value = macroText,
                            onValueChange = { macroText = it },
                            label = { Text("Step 1: Paste text") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = macroDelayMs,
                            onValueChange = { macroDelayMs = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Step 2: Delay (ms)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = macroPressEnter,
                                onCheckedChange = { macroPressEnter = it },
                            )
                            Text(
                                text = "Step 3: Press Enter",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.danger,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isNew && onDelete != null) {
                        LiquidGlassPill(
                            label = "Delete",
                            accentColor = palette.danger,
                            onClick = {
                                onDelete(initialTile.id)
                                onDismiss()
                            },
                        )
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassPill(
                            label = "Cancel",
                            onClick = onDismiss,
                        )
                        LiquidGlassPill(
                            label = "Save Tile",
                            selected = true,
                            accentColor = accent.toColor(palette.isDark),
                            onClick = {
                                val builtAction =
                                    when (actionKind) {
                                        ActionEditorKind.HOTKEY ->
                                            DeckAction.Hotkey(
                                                modifiers = hotkeyModifiers,
                                                key = hotkeyKey.trim().uppercase(),
                                            )
                                        ActionEditorKind.SNIPPET ->
                                            DeckAction.TextSnippet(
                                                text = snippetText,
                                                pressEnterAfter = snippetPressEnter,
                                            )
                                        ActionEditorKind.MEDIA -> DeckAction.MediaControl(mediaControl)
                                        ActionEditorKind.URL -> DeckAction.OpenUrl(urlValue.trim())
                                        ActionEditorKind.COMMAND ->
                                            DeckAction.LaunchCommand(
                                                commandId = commandId,
                                                displayLabel = AllowlistedCommands.find(commandId)?.label ?: commandId,
                                            )
                                        ActionEditorKind.MACRO -> {
                                            val delayMs = macroDelayMs.toLongOrNull() ?: 150L
                                            val steps =
                                                buildList {
                                                    add(DeckAction.TextSnippet(macroText, pressEnterAfter = false))
                                                    add(DeckAction.Delay(delayMs))
                                                    if (macroPressEnter) {
                                                        add(DeckAction.Hotkey(emptyList(), "ENTER"))
                                                    }
                                                }
                                            DeckAction.MacroSequence(steps)
                                        }
                                    }

                                val tile =
                                    DeckTile(
                                        id = initialTile?.id ?: "tile-${PlatformInfo.currentTimeMillis()}",
                                        label = label.trim(),
                                        subtitle = subtitle.trim(),
                                        iconId = iconId,
                                        accent = accent,
                                        span = span,
                                        action = builtAction,
                                    )

                                when (val validation = DeckValidator.validateTile(tile)) {
                                    ValidationResult.Valid -> {
                                        onSave(tile, isNew)
                                        onDismiss()
                                    }
                                    is ValidationResult.Invalid -> {
                                        errorMsg = validation.errors.firstOrNull()
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
