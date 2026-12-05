package com.aerodeck

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.aerodeck.data.ProfileRepository
import com.aerodeck.domain.AppRole
import com.aerodeck.domain.GlassThemeMode
import com.aerodeck.domain.PairingUri
import com.aerodeck.network.DeckClientController
import com.aerodeck.network.DeckStateMachine
import com.aerodeck.platform.ActionExecutor
import com.aerodeck.platform.HapticEngine
import com.aerodeck.platform.HostServerEngine
import com.aerodeck.platform.LanDiscoveryService
import com.aerodeck.platform.PlatformInfo
import com.aerodeck.platform.PlatformStorage
import com.aerodeck.platform.SystemTelemetryProvider
import com.aerodeck.platform.TiltLightProvider
import com.aerodeck.ui.components.AmbientMeshBackground
import com.aerodeck.ui.screens.ClientDeckScreen
import com.aerodeck.ui.screens.HostDashboardScreen
import com.aerodeck.ui.screens.JudgeSplitScreen
import com.aerodeck.ui.screens.RoleSelectorScreen
import com.aerodeck.ui.theme.AeroDeckTheme
import kotlinx.coroutines.delay

/**
 * Root shared AeroDeck composable managing role routing, theme switching, tilt/cursor light
 * tracking, deep-link QR pairing, and Desktop Host / Client Deck lifecycle.
 */
@Composable
fun AeroDeckApp(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val storage = remember { PlatformStorage() }
    val repository = remember { ProfileRepository(storage) }
    val actionExecutor = remember { ActionExecutor() }
    val telemetryProvider = remember { SystemTelemetryProvider() }
    val haptics = remember { HapticEngine() }
    val tiltLightProvider = remember { TiltLightProvider() }
    val discoveryService = remember { LanDiscoveryService(scope) }
    val hostEngine =
        remember {
            HostServerEngine(
                scope = scope,
                repository = repository,
                actionExecutor = actionExecutor,
                telemetryProvider = telemetryProvider,
                discoveryService = discoveryService,
            )
        }
    val clientController = remember { DeckClientController(scope, telemetryProvider) }
    val stateMachine =
        remember {
            DeckStateMachine(
                scope = scope,
                repository = repository,
                clientController = clientController,
                haptics = haptics,
            )
        }

    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var activeRole by remember {
        mutableStateOf(
            when (settings.lastRole) {
                AppRole.DESKTOP_HOST, AppRole.JUDGE_SPLIT ->
                    if (PlatformInfo.isDesktop) settings.lastRole else AppRole.UNSELECTED
                else -> settings.lastRole
            },
        )
    }

    val lightVector by tiltLightProvider.lightVector.collectAsState()
    val hostState by hostEngine.state.collectAsState()
    val deckUiState by stateMachine.state.collectAsState()
    val discoveredHosts by discoveryService.discoveredHosts.collectAsState()
    val pendingPairingUri by PlatformInfo.pendingPairingUri.collectAsState()

    var rootSize by remember { mutableStateOf(IntSize(1, 1)) }

    DisposableEffect(Unit) {
        tiltLightProvider.start()
        onDispose {
            tiltLightProvider.stop()
            discoveryService.stopScanning()
            hostEngine.stop()
            clientController.close()
            actionExecutor.close()
        }
    }

    // Handle role-specific background services cleanly.
    LaunchedEffect(activeRole) {
        when (activeRole) {
            AppRole.DESKTOP_HOST -> {
                discoveryService.stopScanning()
                hostEngine.start(settings.hostPort)
                hostEngine.setAllowSystemCommands(settings.allowSystemCommands)
            }

            AppRole.CLIENT_DECK -> {
                discoveryService.startScanning()
            }

            AppRole.JUDGE_SPLIT -> {
                discoveryService.stopScanning()
                hostEngine.start(settings.hostPort)
                hostEngine.setAllowSystemCommands(settings.allowSystemCommands)
                delay(350L)
                clientController.connect(
                    address = "127.0.0.1",
                    port = settings.hostPort,
                    pin = hostEngine.state.value.pin,
                )
            }

            AppRole.UNSELECTED -> {
                discoveryService.stopScanning()
            }
        }
    }

    // Handle incoming aerodeck://connect?... deep links (e.g., from scanning the Host QR code).
    LaunchedEffect(pendingPairingUri) {
        val raw = pendingPairingUri ?: return@LaunchedEffect
        val parsed = PairingUri.parse(raw)
        PlatformInfo.consumePendingPairingUri()
        if (parsed != null) {
            settings =
                settings.copy(
                    lastRole = AppRole.CLIENT_DECK,
                    lastHostAddress = parsed.host,
                    lastHostPort = parsed.port,
                    lastPin = parsed.pin,
                )
            repository.saveSettings(settings)
            activeRole = AppRole.CLIENT_DECK
            clientController.connect(parsed.host, parsed.port, parsed.pin)
        }
    }

    fun updateRole(role: AppRole) {
        if (role != AppRole.DESKTOP_HOST && role != AppRole.JUDGE_SPLIT) {
            hostEngine.stop()
        }
        if (role == AppRole.UNSELECTED) {
            clientController.disconnect()
        }
        activeRole = role
        settings = settings.copy(lastRole = role)
        repository.saveSettings(settings)
    }

    fun toggleTheme() {
        val next =
            if (settings.themeMode == GlassThemeMode.DARK_GLASS) {
                GlassThemeMode.LIGHT_FROSTED
            } else {
                GlassThemeMode.DARK_GLASS
            }
        settings = settings.copy(themeMode = next)
        repository.saveSettings(settings)
    }

    fun connectToHost(
        address: String,
        port: Int,
        pin: String,
    ) {
        settings =
            settings.copy(
                lastHostAddress = address,
                lastHostPort = port,
                lastPin = pin,
            )
        repository.saveSettings(settings)
        clientController.connect(address, port, pin)
    }

    AeroDeckTheme(
        mode = settings.themeMode,
        lightVector = lightVector,
    ) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .onSizeChanged { rootSize = it }
                    .pointerInput(rootSize) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (PlatformInfo.isDesktop &&
                                    (event.type == PointerEventType.Move || event.type == PointerEventType.Enter)
                                ) {
                                    val pos = event.changes.firstOrNull()?.position
                                    if (pos != null && rootSize.width > 0 && rootSize.height > 0) {
                                        val nx = (pos.x / rootSize.width.toFloat()) * 2f - 1f
                                        val ny = (pos.y / rootSize.height.toFloat()) * 2f - 1f
                                        tiltLightProvider.updatePointerNormalized(nx, ny)
                                    }
                                }
                            }
                        }
                    },
        ) {
            AmbientMeshBackground {
                when (activeRole) {
                    AppRole.UNSELECTED ->
                        RoleSelectorScreen(
                            themeMode = settings.themeMode,
                            onToggleTheme = ::toggleTheme,
                            onSelectRole = ::updateRole,
                            onLaunchSimulatedClient = {
                                updateRole(AppRole.CLIENT_DECK)
                                clientController.connectSimulated()
                            },
                        )

                    AppRole.DESKTOP_HOST ->
                        HostDashboardScreen(
                            hostState = hostState,
                            themeMode = settings.themeMode,
                            onStartServer = { hostEngine.start(settings.hostPort) },
                            onStopServer = { hostEngine.stop() },
                            onRegeneratePin = { hostEngine.regeneratePin() },
                            onToggleAllowCommands = { allowed ->
                                settings = settings.copy(allowSystemCommands = allowed)
                                repository.saveSettings(settings)
                                hostEngine.setAllowSystemCommands(allowed)
                            },
                            onClearLog = { hostEngine.clearLog() },
                            onToggleTheme = ::toggleTheme,
                            onBack = { updateRole(AppRole.UNSELECTED) },
                        )

                    AppRole.CLIENT_DECK ->
                        ClientDeckScreen(
                            uiState = deckUiState,
                            discoveredHosts = discoveredHosts,
                            initialHostAddress = settings.lastHostAddress,
                            initialPort = settings.lastHostPort,
                            initialPin = settings.lastPin,
                            themeMode = settings.themeMode,
                            onEvent = stateMachine::onEvent,
                            onExportJson = stateMachine::exportProfilesJson,
                            onConnect = ::connectToHost,
                            onConnectSimulated = { clientController.connectSimulated() },
                            onDisconnect = { clientController.disconnect() },
                            onToggleTheme = ::toggleTheme,
                            onBackToRoles = { updateRole(AppRole.UNSELECTED) },
                        )

                    AppRole.JUDGE_SPLIT ->
                        JudgeSplitScreen(
                            hostState = hostState,
                            deckUiState = deckUiState,
                            discoveredHosts = discoveredHosts,
                            themeMode = settings.themeMode,
                            onStartServer = { hostEngine.start(settings.hostPort) },
                            onStopServer = { hostEngine.stop() },
                            onRegeneratePin = { hostEngine.regeneratePin() },
                            onToggleAllowCommands = { allowed ->
                                settings = settings.copy(allowSystemCommands = allowed)
                                repository.saveSettings(settings)
                                hostEngine.setAllowSystemCommands(allowed)
                            },
                            onClearLog = { hostEngine.clearLog() },
                            onDeckEvent = stateMachine::onEvent,
                            onExportJson = stateMachine::exportProfilesJson,
                            onConnectClient = ::connectToHost,
                            onConnectSimulated = { clientController.connectSimulated() },
                            onDisconnectClient = { clientController.disconnect() },
                            onToggleTheme = ::toggleTheme,
                            onBackToRoles = { updateRole(AppRole.UNSELECTED) },
                        )
                }
            }
        }
    }
}
