package com.aerodeck.platform

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import com.aerodeck.network.DeckPacket

actual class SystemTelemetryProvider {
    actual fun sample(connectedClients: Int): DeckPacket.TelemetryUpdate {
        val activityManager =
            AndroidPlatformContext.appContext
                .getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val totalBytes = memInfo.totalMem.coerceAtLeast(1L)
        val availBytes = memInfo.availMem.coerceAtLeast(0L)
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val ramPercent =
            ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0)
                .toFloat()
                .coerceIn(0f, 100f)

        return DeckPacket.TelemetryUpdate(
            cpuPercent = 24f,
            ramPercent = ramPercent,
            ramUsedGb = usedBytes / BYTES_PER_GB,
            ramTotalGb = totalBytes / BYTES_PER_GB,
            hostName = "${Build.MANUFACTURER} ${Build.MODEL}",
            osName = "Android ${Build.VERSION.RELEASE}",
            uptimeSeconds = SystemClock.elapsedRealtime() / 1000L,
            connectedClients = connectedClients,
            timestampMs = System.currentTimeMillis(),
        )
    }

    companion object {
        private const val BYTES_PER_GB = 1024f * 1024f * 1024f
    }
}
