package com.aerodeck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.DeckTile
import com.aerodeck.domain.DeckValidator
import com.aerodeck.domain.GlassThemeMode
import com.aerodeck.domain.PairingUri
import com.aerodeck.domain.TileSpan
import com.aerodeck.domain.ValidationResult
import com.aerodeck.network.ConnectionState
import com.aerodeck.network.DeckEvent
import com.aerodeck.network.DeckUiState
import com.aerodeck.network.DiscoveredHost
import com.aerodeck.ui.components.AeroIcons
import com.aerodeck.ui.components.LiquidGlassCard
import com.aerodeck.ui.components.LiquidGlassPill
import com.aerodeck.ui.components.LiquidGlassTile
import com.aerodeck.ui.components.ProfileJsonDialog
import com.aerodeck.ui.components.TelemetryBar
import com.aerodeck.ui.components.TileEditorDialog
import com.aerodeck.ui.theme.LocalGlassPalette

/**
 * Client Deck screen featuring LAN auto-discovery / manual PIN pairing when disconnected,
 * and the adaptive Liquid Glass macro grid + telemetry bar when connected or in Simulated mode.
 */
@Composable
fun ClientDeckScreen(
    uiState: DeckUiState,
    discoveredHosts: List<DiscoveredHost>,
    initialHostAddress: String,
    initialPort: Int,
    initialPin: String,
    themeMode: GlassThemeMode,
    onEvent: (DeckEvent) -> Unit,
    onExportJson: () -> String,
    onConnect: (address: String, port: Int, pin: String) -> Unit,
    onConnectSimulated: () -> Unit,
    onDisconnect: () -> Unit,
    onToggleTheme: () -> Unit,
    onBackToRoles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current

    var editingTile by remember { mutableStateOf<DeckTile?>(null) }
    var showCreateTileDialog by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var showCreateProfileDialog by remember { mutableStateOf(false) }

    val isReadyDeck =
        uiState.connectionState !is ConnectionState.Disconnected &&
            uiState.connectionState !is ConnectionState.Error

    if (!isReadyDeck) {
        ClientPairingView(
            connectionState = uiState.connectionState,
            discoveredHosts = discoveredHosts,
            initialHostAddress = initialHostAddress,
            initialPort = initialPort,
            initialPin = initialPin,
            themeMode = themeMode,
            onConnect = onConnect,
            onConnectSimulated = onConnectSimulated,
            onToggleTheme = onToggleTheme,
            onBackToRoles = onBackToRoles,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TelemetryBar(
            connectionState = uiState.connectionState,
            telemetry = uiState.telemetry,
            rttHistoryMs = uiState.rttHistoryMs,
            latestAck = uiState.latestAck,
            editMode = uiState.editMode,
            themeMode = themeMode,
            onToggleEditMode = { onEvent(DeckEvent.ToggleEditMode(!uiState.editMode)) },
            onOpenJsonTools = { showJsonDialog = true },
            onToggleTheme = onToggleTheme,
            onDisconnectOrBack = onDisconnect,
        )

        if (uiState.statusBanner != null) {
            LiquidGlassCard(
                cornerRadius = 18.dp,
                contentPadding = 12.dp,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onEvent(DeckEvent.ClearStatusBanner) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = uiState.statusBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Dismiss",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Profile Switcher Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(uiState.profiles, key = { it.id }) { profile ->
                val selected = profile.id == uiState.activeProfileId
                LiquidGlassPill(
                    label = profile.name,
                    selected = selected,
                    icon = {
                        Icon(
                            imageVector = AeroIcons.forId(profile.iconId),
                            contentDescription = profile.name,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    },
                    onClick = { onEvent(DeckEvent.SelectProfile(profile.id)) },
                )
            }
            item {
                LiquidGlassPill(
                    label = "+ Profile",
                    onClick = { showCreateProfileDialog = true },
                )
            }
        }

        val activeProfile = uiState.activeProfile
        if (uiState.editMode) {
            LiquidGlassCard(
                cornerRadius = 18.dp,
                accentColor = palette.accentPrimary,
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Edit Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Tap any tile to customize",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.profiles.size > 1 && activeProfile != null) {
                            LiquidGlassPill(
                                label = "Delete Profile",
                                accentColor = palette.danger,
                                onClick = { onEvent(DeckEvent.DeleteProfile(activeProfile.id)) },
                            )
                        }
                        LiquidGlassPill(
                            label = "Add Tile",
                            selected = true,
                            accentColor = palette.accentPrimary,
                            icon = {
                                Icon(
                                    imageVector = AeroIcons.forId(DeckIconId.PLUS),
                                    contentDescription = "Add Tile",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                            onClick = { showCreateTileDialog = true },
                        )
                    }
                }
            }
        }

        if (activeProfile != null) {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val columns =
                    when {
                        maxWidth >= 880.dp -> 4
                        maxWidth >= 560.dp -> 3
                        else -> 2
                    }
                val tileHeight = if (maxWidth >= 600.dp) 132.dp else 124.dp

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = activeProfile.tiles,
                        key = { it.id },
                        span = { tile ->
                            val spanCount = if (tile.span == TileSpan.WIDE && columns >= 2) 2 else 1
                            GridItemSpan(spanCount)
                        },
                    ) { tile ->
                        LiquidGlassTile(
                            tile = tile,
                            editMode = uiState.editMode,
                            ackFlash = uiState.latestAck,
                            onClick = {
                                if (uiState.editMode) {
                                    editingTile = tile
                                } else {
                                    onEvent(DeckEvent.TriggerTile(tile))
                                }
                            },
                            onLongClick = { editingTile = tile },
                            modifier = Modifier.height(tileHeight),
                        )
                    }

                    if (uiState.editMode) {
                        item(key = "add-tile-card") {
                            LiquidGlassCard(
                                cornerRadius = 24.dp,
                                accentColor = palette.accentPrimary,
                                contentPadding = 16.dp,
                                modifier =
                                    Modifier
                                        .height(tileHeight)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable { showCreateTileDialog = true },
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(palette.accentPrimary.copy(alpha = 0.24f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = AeroIcons.forId(DeckIconId.PLUS),
                                            contentDescription = "Add Tile",
                                            tint = palette.accentPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Text(
                                        text = "Add Tile",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(
                                        text = "Shortcut, snippet or macro",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingTile != null) {
        TileEditorDialog(
            initialTile = editingTile,
            onDismiss = { editingTile = null },
            onSave = { tile, isNew -> onEvent(DeckEvent.SaveTile(tile, isNew)) },
            onDelete = { tileId -> onEvent(DeckEvent.DeleteTile(tileId)) },
        )
    }

    if (showCreateTileDialog) {
        TileEditorDialog(
            initialTile = null,
            onDismiss = { showCreateTileDialog = false },
            onSave = { tile, isNew -> onEvent(DeckEvent.SaveTile(tile, isNew)) },
        )
    }

    if (showJsonDialog) {
        ProfileJsonDialog(
            initialJson = onExportJson(),
            onImportJson = { raw -> onEvent(DeckEvent.ImportProfilesJson(raw)) },
            onResetFactory = { onEvent(DeckEvent.ResetFactoryPresets) },
            onDismiss = { showJsonDialog = false },
        )
    }

    if (showCreateProfileDialog) {
        CreateProfileDialog(
            onCreate = { name -> onEvent(DeckEvent.CreateProfile(name)) },
            onDismiss = { showCreateProfileDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientPairingView(
    connectionState: ConnectionState,
    discoveredHosts: List<DiscoveredHost>,
    initialHostAddress: String,
    initialPort: Int,
    initialPin: String,
    themeMode: GlassThemeMode,
    onConnect: (String, Int, String) -> Unit,
    onConnectSimulated: () -> Unit,
    onToggleTheme: () -> Unit,
    onBackToRoles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current
    var hostAddress by remember(initialHostAddress) { mutableStateOf(initialHostAddress) }
    var portText by remember(initialPort) { mutableStateOf(initialPort.toString()) }
    var pinText by remember(initialPin) { mutableStateOf(initialPin) }
    var uriText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(discoveredHosts) {
        if (hostAddress == "127.0.0.1" && discoveredHosts.isNotEmpty()) {
            val first = discoveredHosts.first()
            hostAddress = first.address
            portText = first.port.toString()
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Connect Client Deck",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPill(
                        label = if (themeMode == GlassThemeMode.DARK_GLASS) "Light" else "Dark",
                        onClick = onToggleTheme,
                    )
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
                        onClick = onBackToRoles,
                    )
                }
            }

            if (connectionState is ConnectionState.Error) {
                LiquidGlassCard(cornerRadius = 20.dp, accentColor = palette.danger, contentPadding = 14.dp) {
                    Text(
                        text = connectionState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.danger,
                    )
                }
            }

            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Discovered LAN Hosts (UDP Auto-Discovery)",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    if (discoveredHosts.isEmpty()) {
                        Text(
                            text =
                                "Scanning local network on UDP :45678... " +
                                    "Ensure Desktop Host is running on the same Wi-Fi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    } else {
                        discoveredHosts.forEach { host ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.glassFillTop)
                                        .clickable {
                                            hostAddress = host.address
                                            portText = host.port.toString()
                                        }.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = host.hostName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "${host.address}:${host.port} · ${host.osName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                LiquidGlassPill(
                                    label = "Select",
                                    selected = hostAddress == host.address,
                                    onClick = {
                                        hostAddress = host.address
                                        portText = host.port.toString()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Host Address & 4-Digit PIN",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = hostAddress,
                            onValueChange = { hostAddress = it },
                            label = { Text("Host IP") },
                            singleLine = true,
                            modifier = Modifier.weight(2f),
                        )
                        OutlinedTextField(
                            value = portText,
                            onValueChange = { portText = it.filter { c -> c.isDigit() } },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OutlinedTextField(
                        value = pinText,
                        onValueChange = { next ->
                            if (next.length <= 4) pinText = next.filter { c -> c.isDigit() }
                        },
                        label = { Text("4-Digit Session PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = uriText,
                        onValueChange = { next ->
                            uriText = next
                            val parsed = PairingUri.parse(next)
                            if (parsed != null) {
                                hostAddress = parsed.host
                                portText = parsed.port.toString()
                                pinText = parsed.pin
                                validationError = null
                            }
                        },
                        label = { Text("Or paste aerodeck://connect?... pairing URI") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.danger,
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassPill(
                            label = "Connect to Host",
                            selected = true,
                            accentColor = palette.accentPrimary,
                            onClick = {
                                val port = portText.toIntOrNull() ?: -1
                                val portCheck = DeckValidator.validatePort(port)
                                val pinCheck = DeckValidator.validatePin(pinText)
                                when {
                                    hostAddress.isBlank() -> validationError = "Host IP cannot be blank."
                                    portCheck is ValidationResult.Invalid ->
                                        validationError = portCheck.errors.firstOrNull()
                                    pinCheck is ValidationResult.Invalid ->
                                        validationError = pinCheck.errors.firstOrNull()
                                    else -> {
                                        validationError = null
                                        onConnect(hostAddress.trim(), port, pinText)
                                    }
                                }
                            },
                        )

                        LiquidGlassPill(
                            label = "Try Simulated Host",
                            accentColor = palette.accentSecondary,
                            onClick = onConnectSimulated,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateProfileDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Deck Profile") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Profile Name (e.g. Streaming)") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name)
                        onDismiss()
                    }
                },
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
