package com.aerodeck.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aerodeck.domain.AppRole
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.GlassAccent
import com.aerodeck.domain.GlassThemeMode
import com.aerodeck.platform.PlatformInfo
import com.aerodeck.ui.components.AeroIcons
import com.aerodeck.ui.components.LiquidGlassCard
import com.aerodeck.ui.components.LiquidGlassPill
import com.aerodeck.ui.theme.LocalGlassPalette
import com.aerodeck.ui.theme.toColor

/**
 * Dual-role entry screen letting the user choose Host, Client Deck, Judge Split, or Simulated Demo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleSelectorScreen(
    themeMode: GlassThemeMode,
    onToggleTheme: () -> Unit,
    onSelectRole: (AppRole) -> Unit,
    onLaunchSimulatedClient: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val wide = maxWidth >= 720.dp

        Column(
            modifier =
                Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = AeroIcons.forId(DeckIconId.LAYERS),
                        contentDescription = "AeroDeck Logo",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(34.dp),
                    )
                    Column {
                        Text(
                            text = "AeroDeck",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Wireless KMP Macro Deck & Telemetry Surface",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                LiquidGlassPill(
                    label = if (themeMode == GlassThemeMode.DARK_GLASS) "Light Frosted" else "Dark Glass",
                    onClick = onToggleTheme,
                )
            }

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (PlatformInfo.isDesktop) {
                        RoleOptionCard(
                            title = "Desktop Host Server",
                            badge = "PC / JVM",
                            description =
                                "Start the WebSocket & UDP LAN beacon server, display pairing QR + PIN, " +
                                    "stream real CPU/RAM telemetry, and execute desktop shortcuts & macros.",
                            iconId = DeckIconId.CPU,
                            accent = GlassAccent.CYAN,
                            onClick = { onSelectRole(AppRole.DESKTOP_HOST) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    RoleOptionCard(
                        title = "Client Deck",
                        badge = if (PlatformInfo.isDesktop) "Secondary Window" else "Touch Deck",
                        description =
                            "Auto-discover a Desktop Host on your Wi-Fi or pair by IP + PIN. " +
                                "Trigger macros with tactile Liquid Glass tiles and live telemetry.",
                        iconId = DeckIconId.ROCKET,
                        accent = GlassAccent.INDIGO,
                        onClick = { onSelectRole(AppRole.CLIENT_DECK) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (PlatformInfo.isDesktop) {
                        RoleOptionCard(
                            title = "Judge Mode: Host + Preview Client",
                            badge = "Single-PC Loopback",
                            description =
                                "Run the live Host Dashboard and an auto-paired Client Deck side-by-side " +
                                    "on 127.0.0.1 to evaluate every feature on one screen.",
                            iconId = DeckIconId.SPARKLES,
                            accent = GlassAccent.EMERALD,
                            onClick = { onSelectRole(AppRole.JUDGE_SPLIT) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    RoleOptionCard(
                        title = "Simulated Host Preview",
                        badge = "Offline Demo",
                        description =
                            "Evaluate the Liquid Glass macro grid, animated CPU/RAM gauges, RTT sparkline, " +
                                "tile editor, and Android haptics/tilt without a PC connected.",
                        iconId = DeckIconId.BOLT,
                        accent = GlassAccent.VIOLET,
                        onClick = onLaunchSimulatedClient,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                if (PlatformInfo.isDesktop) {
                    RoleOptionCard(
                        title = "Desktop Host Server",
                        badge = "PC / JVM",
                        description = "Broadcast on LAN, display QR + PIN, stream telemetry, and execute macros.",
                        iconId = DeckIconId.CPU,
                        accent = GlassAccent.CYAN,
                        onClick = { onSelectRole(AppRole.DESKTOP_HOST) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                RoleOptionCard(
                    title = "Client Deck",
                    badge = if (PlatformInfo.isDesktop) "Desktop Client" else "Mobile Touch",
                    description = "Discover LAN hosts or enter IP + PIN to control your PC wirelessly.",
                    iconId = DeckIconId.ROCKET,
                    accent = GlassAccent.INDIGO,
                    onClick = { onSelectRole(AppRole.CLIENT_DECK) },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (PlatformInfo.isDesktop) {
                    RoleOptionCard(
                        title = "Judge Mode: Host + Preview Client",
                        badge = "Single-PC Loopback",
                        description = "Side-by-side Host Server & auto-connected Client Deck on 127.0.0.1.",
                        iconId = DeckIconId.SPARKLES,
                        accent = GlassAccent.EMERALD,
                        onClick = { onSelectRole(AppRole.JUDGE_SPLIT) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                RoleOptionCard(
                    title = "Simulated Host Preview",
                    badge = "Offline Demo",
                    description = "Test Liquid Glass, tilt specular highlights, haptics, and live gauges offline.",
                    iconId = DeckIconId.BOLT,
                    accent = GlassAccent.VIOLET,
                    onClick = onLaunchSimulatedClient,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiquidGlassPill(
                    label = "Platform: ${PlatformInfo.platformName}",
                    onClick = {},
                )
                LiquidGlassPill(
                    label = "Device: ${PlatformInfo.deviceName}",
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    badge: String,
    description: String,
    iconId: DeckIconId,
    accent: GlassAccent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current
    val accentColor = accent.toColor(palette.isDark)

    LiquidGlassCard(
        modifier = modifier.clickable(onClick = onClick),
        cornerRadius = 26.dp,
        accentColor = accentColor,
        contentPadding = 20.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AeroIcons.forId(iconId),
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp),
                )
                LiquidGlassPill(
                    label = badge,
                    selected = true,
                    accentColor = accentColor,
                    onClick = onClick,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Launch ->",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
        }
    }
}
