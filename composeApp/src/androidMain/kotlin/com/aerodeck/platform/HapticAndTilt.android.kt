package com.aerodeck.platform

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

actual class HapticEngine {
    private val vibrator: Vibrator? by lazy {
        val ctx = AndroidPlatformContext.appContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    actual fun tap() {
        vibrateOneShot(18L, 110)
    }

    actual fun ackSuccess() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val effect =
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 18L, 45L, 26L),
                    intArrayOf(0, 140, 0, 220),
                    -1,
                )
            vib.vibrate(effect)
        }
    }

    actual fun error() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val effect =
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 45L, 40L, 45L, 40L, 70L),
                    intArrayOf(0, 210, 0, 210, 0, 255),
                    -1,
                )
            vib.vibrate(effect)
        }
    }

    private fun vibrateOneShot(
        durationMs: Long,
        amplitude: Int,
    ) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }
}

actual class TiltLightProvider : SensorEventListener {
    private val _lightVector = MutableStateFlow(LightVector())
    actual val lightVector: StateFlow<LightVector> = _lightVector.asStateFlow()

    private val sensorManager: SensorManager? by lazy {
        AndroidPlatformContext.appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    private var registered = false

    actual fun start() {
        if (registered) return
        val mgr = sensorManager ?: return
        val sensor =
            mgr.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                ?: return
        registered = mgr.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    actual fun stop() {
        if (!registered) return
        sensorManager?.unregisterListener(this)
        registered = false
    }

    actual fun updatePointerNormalized(
        x: Float,
        y: Float,
    ) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        val nx = (event.values.getOrNull(0) ?: 0f) / 9.81f
        val ny = (event.values.getOrNull(1) ?: 0f) / 9.81f
        val targetX = (-nx * 1.15f).coerceIn(-1f, 1f)
        val targetY = ((ny - 0.35f) * 1.15f).coerceIn(-1f, 1f)
        val prev = _lightVector.value
        _lightVector.value =
            LightVector(
                x = prev.x * 0.8f + targetX * 0.2f,
                y = prev.y * 0.8f + targetY * 0.2f,
            )
    }

    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int,
    ) = Unit
}
