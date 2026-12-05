package com.aerodeck.platform

import com.aerodeck.data.ProfileRepository
import com.aerodeck.network.HostServerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

actual class HostServerEngine actual constructor(
    private val scope: CoroutineScope,
    private val repository: ProfileRepository,
    private val actionExecutor: ActionExecutor,
    private val telemetryProvider: SystemTelemetryProvider,
    private val discoveryService: LanDiscoveryService,
) {
    private val _state =
        MutableStateFlow(
            HostServerState(
                isRunning = false,
                errorMessage = "Host mode runs on Desktop JVM.",
            ),
        )
    actual val state: StateFlow<HostServerState> = _state.asStateFlow()

    actual fun start(port: Int) = Unit

    actual fun stop() = Unit

    actual fun regeneratePin() = Unit

    actual fun setAllowSystemCommands(allowed: Boolean) = Unit

    actual fun clearLog() = Unit
}
