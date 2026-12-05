package com.aerodeck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.GlassThemeMode
import com.aerodeck.network.DeckEvent
import com.aerodeck.network.DeckUiState
import com.aerodeck.network.DiscoveredHost
import com.aerodeck.network.HostServerState
import com.aerodeck.ui.components.AeroIcons
import com.aerodeck.ui.components.LiquidGlassCard
import com.aerodeck.ui.components.LiquidGlassPill
import com.aerodeck.ui.theme.LocalGlassPalette

/**
 * Single-PC Judge Mode screen showing the live Desktop Host Dashboard on the left
 * and an auto-connected Client Deck on `127.0.0.1` on the right.
 */
@Composable
fun JudgeSplitScreen(
    hostState: HostServerState,
    deckUiState: DeckUiState,
    discoveredHosts: List<DiscoveredHost>,
    themeMode: GlassThemeMode,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onRegeneratePin: () -> Unit,
    onToggleAllowCommands: (Boolean) -> Unit,
    onClearLog: () -> Unit,
    onDeckEvent: (DeckEvent) -> Unit,
    onExportJson: () -> String,
    onConnectClient: (String, Int, String) -> Unit,
    onConnectSimulated: () -> Unit,
    onDisconnectClient: () -> Unit,
    onToggleTheme: () -> Unit,
    onBackToRoles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = AeroIcons.forId(DeckIconId.SPARKLES),
                        contentDescription = "Judge Split Mode",
                        tint = palette.success,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Judge Mode — Live Host + Loopback Preview Client (127.0.0.1:${hostState.port})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPill(
                        label = "Reconnect Loopback",
                        selected = true,
                        onClick = { onConnectClient("127.0.0.1", hostState.port, hostState.pin) },
                    )
                    LiquidGlassPill(
                        label = if (themeMode == GlassThemeMode.DARK_GLASS) "Light" else "Dark",
                        onClick = onToggleTheme,
                    )
                    LiquidGlassPill(
                        label = "Roles",
                        onClick = onBackToRoles,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HostDashboardScreen(
                hostState = hostState,
                themeMode = themeMode,
                showBackButton = false,
                compactMode = true,
                onStartServer = onStartServer,
                onStopServer = onStopServer,
                onRegeneratePin = onRegeneratePin,
                onToggleAllowCommands = onToggleAllowCommands,
                onClearLog = onClearLog,
                onToggleTheme = onToggleTheme,
                onBack = onBackToRoles,
                modifier = Modifier.weight(0.92f).fillMaxHeight(),
            )

            ClientDeckScreen(
                uiState = deckUiState,
                discoveredHosts = discoveredHosts,
                initialHostAddress = "127.0.0.1",
                initialPort = hostState.port,
                initialPin = hostState.pin,
                themeMode = themeMode,
                onEvent = onDeckEvent,
                onExportJson = onExportJson,
                onConnect = onConnectClient,
                onConnectSimulated = onConnectSimulated,
                onDisconnect = onDisconnectClient,
                onToggleTheme = onToggleTheme,
                onBackToRoles = onBackToRoles,
                modifier = Modifier.weight(1.08f).fillMaxHeight(),
            )
        }
    }
}
