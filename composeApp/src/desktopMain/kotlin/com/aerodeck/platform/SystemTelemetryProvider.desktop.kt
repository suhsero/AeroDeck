package com.aerodeck.platform

import com.aerodeck.network.DeckPacket
import com.sun.management.OperatingSystemMXBean
import java.lang.management.ManagementFactory
import java.net.InetAddress

actual class SystemTelemetryProvider {
    private val osBean = ManagementFactory.getOperatingSystemMXBean() as? OperatingSystemMXBean
    private val runtimeBean = ManagementFactory.getRuntimeMXBean()
    private val hostName: String =
        runCatching { InetAddress.getLocalHost().hostName }
            .getOrDefault("AeroDeck-Host")
    private val osDisplay: String =
        "${System.getProperty("os.name")} ${System.getProperty("os.arch")}"

    actual fun sample(connectedClients: Int): DeckPacket.TelemetryUpdate {
        val rawCpu = osBean?.cpuLoad ?: -1.0
        val cpuPercent = if (rawCpu >= 0.0) (rawCpu * 100.0).toFloat().coerceIn(0f, 100f) else 0f

        val totalBytes = osBean?.totalMemorySize ?: Runtime.getRuntime().totalMemory()
        val freeBytes = osBean?.freeMemorySize ?: Runtime.getRuntime().freeMemory()
        val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)
        val totalGb = totalBytes / BYTES_PER_GB
        val usedGb = usedBytes / BYTES_PER_GB
        val ramPercent =
            if (totalBytes > 0L) {
                ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
            } else {
                0f
            }

        return DeckPacket.TelemetryUpdate(
            cpuPercent = cpuPercent,
            ramPercent = ramPercent,
            ramUsedGb = usedGb,
            ramTotalGb = totalGb,
            hostName = hostName,
            osName = osDisplay,
            uptimeSeconds = runtimeBean.uptime / 1000L,
            connectedClients = connectedClients,
            timestampMs = System.currentTimeMillis(),
        )
    }

    companion object {
        private const val BYTES_PER_GB = 1024f * 1024f * 1024f
    }
}
