package com.aerodeck.platform

import android.content.Context
import android.net.wifi.WifiManager
import com.aerodeck.network.AeroJson
import com.aerodeck.network.DiscoveredHost
import com.aerodeck.network.LanBeacon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.SocketTimeoutException

actual class LanDiscoveryService actual constructor(
    private val scope: CoroutineScope,
) {
    private val _discoveredHosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    actual val discoveredHosts: StateFlow<List<DiscoveredHost>> = _discoveredHosts.asStateFlow()

    private var scanJob: Job? = null

    actual fun startScanning() {
        if (scanJob?.isActive == true) return
        scanJob =
            scope.launch(Dispatchers.IO) {
                val wifiManager =
                    AndroidPlatformContext.appContext
                        .getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val multicastLock =
                    wifiManager?.createMulticastLock("aerodeck_lan_discovery")?.apply {
                        setReferenceCounted(false)
                        runCatching { acquire() }
                    }
                val hostsByKey = linkedMapOf<String, DiscoveredHost>()
                val socket =
                    runCatching {
                        DatagramSocket(DISCOVERY_PORT).apply {
                            broadcast = true
                            reuseAddress = true
                            soTimeout = 1_000
                        }
                    }.getOrNull()

                try {
                    if (socket == null) return@launch
                    socket.use { udp ->
                        val buffer = ByteArray(2048)
                        while (isActive) {
                            try {
                                val packet = DatagramPacket(buffer, buffer.size)
                                udp.receive(packet)
                                val payload = packet.data.decodeToString(0, packet.length)
                                val beacon =
                                    runCatching {
                                        AeroJson.decodeFromString(LanBeacon.serializer(), payload)
                                    }.getOrNull() ?: continue
                                val addr = packet.address.hostAddress ?: continue
                                val now = System.currentTimeMillis()
                                val key = "$addr:${beacon.port}"
                                hostsByKey[key] =
                                    DiscoveredHost(
                                        address = addr,
                                        port = beacon.port,
                                        hostName = beacon.hostName,
                                        osName = beacon.osName,
                                        lastSeenMs = now,
                                    )
                                pruneAndEmit(hostsByKey, now)
                            } catch (_: SocketTimeoutException) {
                                pruneAndEmit(hostsByKey, System.currentTimeMillis())
                            } catch (_: Throwable) {
                                delay(500L)
                            }
                        }
                    }
                } finally {
                    runCatching {
                        if (multicastLock?.isHeld == true) multicastLock.release()
                    }
                }
            }
    }

    actual fun stopScanning() {
        scanJob?.cancel()
        scanJob = null
    }

    actual fun startAdvertising(
        hostName: String,
        port: Int,
        osName: String,
    ) = Unit

    actual fun stopAdvertising() = Unit

    private fun pruneAndEmit(
        hostsByKey: MutableMap<String, DiscoveredHost>,
        nowMs: Long,
    ) {
        val iterator = hostsByKey.entries.iterator()
        while (iterator.hasNext()) {
            if (nowMs - iterator.next().value.lastSeenMs > STALE_TIMEOUT_MS) {
                iterator.remove()
            }
        }
        _discoveredHosts.value = hostsByKey.values.sortedBy { it.hostName }
    }

    companion object {
        const val DISCOVERY_PORT = 45_678
        private const val STALE_TIMEOUT_MS = 6_000L
    }
}
