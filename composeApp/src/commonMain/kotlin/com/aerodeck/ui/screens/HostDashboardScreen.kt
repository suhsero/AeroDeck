package com.aerodeck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.GlassThemeMode
import com.aerodeck.domain.PairingPayload
import com.aerodeck.domain.PairingUri
import com.aerodeck.network.HostServerState
import com.aerodeck.ui.components.AeroIcons
import com.aerodeck.ui.components.LiquidGlassCard
import com.aerodeck.ui.components.LiquidGlassPill
import com.aerodeck.ui.components.QrCodeCard
import com.aerodeck.ui.components.TelemetryArcGauge
import com.aerodeck.ui.theme.LocalGlassPalette

/**
 * Desktop Host control dashboard showing LAN connection info, QR + PIN pairing,
 * real-time host telemetry, connected clients, security toggles, and execution logs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HostDashboardScreen(
    hostState: HostServerState,
    themeMode: GlassThemeMode,
    showBackButton: Boolean = true,
    compactMode: Boolean = false,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onRegeneratePin: () -> Unit,
    onToggleAllowCommands: (Boolean) -> Unit,
    onClearLog: () -> Unit,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val primaryAddress = hostState.localAddresses.firstOrNull() ?: "127.0.0.1"
    val pairingUri =
        PairingUri.build(
            PairingPayload(
                host = primaryAddress,
                port = hostState.port,
                pin = hostState.pin,
                hostName = hostState.latestTelemetry?.hostName,
            ),
        )

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (compactMode) 12.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LiquidGlassCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (hostState.isRunning) palette.success else palette.danger),
                    )
                    Column {
                        Text(
                            text = "Desktop Host Server",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Text(
                            text =
                                if (hostState.isRunning) {
                                    "Listening on ws://$primaryAddress:${hostState.port}/ws"
                                } else {
                                    "Server stopped"
                                },
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiquidGlassPill(
                        label = if (hostState.isRunning) "Stop Host" else "Start Host",
                        selected = true,
                        accentColor = if (hostState.isRunning) palette.danger else palette.success,
                        onClick = if (hostState.isRunning) onStopServer else onStartServer,
                    )
                    if (!compactMode) {
                        LiquidGlassPill(
                            label = if (themeMode == GlassThemeMode.DARK_GLASS) "Light" else "Dark",
                            onClick = onToggleTheme,
                        )
                    }
                    if (showBackButton) {
                        LiquidGlassPill(
                            label = "Roles",
                            icon = {
                                Icon(
                                    imageVector = AeroIcons.forId(DeckIconId.ARROW_BACK),
                                    contentDescription = "Back",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            },
                            onClick = onBack,
                        )
                    }
                }
            }
        }

        if (hostState.errorMessage != null) {
            LiquidGlassCard(
                cornerRadius = 20.dp,
                accentColor = palette.danger,
                contentPadding = 14.dp,
            ) {
                Text(
                    text = hostState.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.danger,
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LiquidGlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 24.dp,
                contentPadding = 18.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Session Pairing PIN",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                    Text(
                        text = hostState.pin,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 6.sp,
                        color = palette.accentPrimary,
                    )
                    Text(
                        text = "LAN IP(s): ${hostState.localAddresses.joinToString(", ")}  |  Port ${hostState.port}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiquidGlassPill(
                            label = "New PIN",
                            onClick = onRegeneratePin,
                        )
                        LiquidGlassPill(
                            label = "Copy Pairing URI",
                            onClick = { clipboard.setText(AnnotatedString(pairingUri)) },
                        )
                    }
                }
            }

            if (!compactMode) {
                QrCodeCard(
                    payloadUri = pairingUri,
                    caption = "Scan or open aerodeck://connect",
                    size = 144.dp,
                )
            }
        }

        LiquidGlassCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Host Telemetry & Security",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "${hostState.connectedClients.size} client(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelemetryArcGauge(
                        label = "Host CPU",
                        percent = hostState.latestTelemetry?.cpuPercent ?: 0f,
                        accentColor = palette.accentPrimary,
                    )
                    TelemetryArcGauge(
                        label = "Host RAM",
                        percent = hostState.latestTelemetry?.ramPercent ?: 0f,
                        accentColor = palette.accentSecondary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Allow Safe System App Launches",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Permits allowlisted launchers (Terminal, Files, Calculator, Monitor).",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                    }
                    Switch(
                        checked = hostState.allowSystemCommands,
                        onCheckedChange = onToggleAllowCommands,
                    )
                }

                if (hostState.connectedClients.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        hostState.connectedClients.forEach { client ->
                            LiquidGlassPill(
                                label = "${client.clientName} (${client.platform})",
                                selected = true,
                                accentColor = palette.success,
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }

        LiquidGlassCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live Execution Log",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    LiquidGlassPill(label = "Clear", onClick = onClearLog)
                }

                if (hostState.executionLog.isEmpty()) {
                    Text(
                        text = "No actions executed yet. Tap any tile on a paired Client Deck.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                } else {
                    LazyColumn(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(hostState.executionLog, key = { it.id }) { entry ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.glassFillTop)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.tileLabel}  ·  ${entry.clientName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = entry.summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (entry.success) "ACK" else "ERR",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (entry.success) palette.success else palette.danger,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
