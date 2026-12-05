package com.aerodeck.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aerodeck.ui.theme.LocalGlassPalette

/**
 * Dialog for exporting, validating/importing profile JSON bundles, or restoring factory presets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileJsonDialog(
    initialJson: String,
    onImportJson: (String) -> Unit,
    onResetFactory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalGlassPalette.current

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var jsonText by remember(initialJson) { mutableStateOf(initialJson) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier =
                Modifier
                    .widthIn(max = 560.dp)
                    .heightIn(max = 620.dp)
                    .fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = 18.dp,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Profiles JSON Backup & Sync",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Copy your current profiles as JSON, paste an edited bundle to import, or reset presets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )

                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    label = { Text("profiles.json") },
                    minLines = 8,
                    maxLines = 14,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (feedback != null) {
                    Text(
                        text = feedback.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.success,
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiquidGlassPill(
                        label = "Copy JSON",
                        onClick = {
                            clipboard.setText(AnnotatedString(jsonText))
                            feedback = "Copied JSON to clipboard."
                        },
                    )
                    LiquidGlassPill(
                        label = "Paste Clipboard",
                        onClick = {
                            val pasted = clipboard.getText()?.text
                            if (!pasted.isNullOrBlank()) {
                                jsonText = pasted
                                feedback = "Pasted JSON from clipboard."
                            }
                        },
                    )
                    LiquidGlassPill(
                        label = "Factory Reset",
                        accentColor = palette.warning,
                        onClick = {
                            onResetFactory()
                            onDismiss()
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassPill(label = "Close", onClick = onDismiss)
                        LiquidGlassPill(
                            label = "Validate & Import",
                            selected = true,
                            onClick = {
                                onImportJson(jsonText)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}
