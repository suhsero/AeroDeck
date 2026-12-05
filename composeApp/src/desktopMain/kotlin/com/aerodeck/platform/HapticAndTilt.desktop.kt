package com.aerodeck.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

actual class HapticEngine {
    actual fun tap() = Unit

    actual fun ackSuccess() = Unit

    actual fun error() = Unit
}

actual class TiltLightProvider {
    private val _lightVector = MutableStateFlow(LightVector())
    actual val lightVector: StateFlow<LightVector> = _lightVector.asStateFlow()

    actual fun start() = Unit

    actual fun stop() = Unit

    actual fun updatePointerNormalized(
        x: Float,
        y: Float,
    ) {
        val clampedX = x.coerceIn(-1f, 1f)
        val clampedY = y.coerceIn(-1f, 1f)
        val prev = _lightVector.value
        _lightVector.value =
            LightVector(
                x = prev.x * 0.72f + clampedX * 0.28f,
                y = prev.y * 0.72f + clampedY * 0.28f,
            )
    }
}
