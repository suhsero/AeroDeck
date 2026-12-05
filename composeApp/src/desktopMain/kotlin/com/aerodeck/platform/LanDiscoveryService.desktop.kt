package com.aerodeck.platform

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
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException

actual class LanDiscoveryService actual constructor(
    private val scope: CoroutineScope,
) {
    private val _discoveredHosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    actual val discoveredHosts: StateFlow<List<DiscoveredHost>> = _discoveredHosts.asStateFlow()

    private var scanJob: Job? = null
    private var advertiseJob: Job? = null

    actual fun startScanning() {
        if (scanJob?.isActive == true) return
        scanJob =
            scope.launch(Dispatchers.IO) {
                val hostsByKey = linkedMapOf<String, DiscoveredHost>()
                val socket =
                    runCatching {
                        DatagramSocket(DISCOVERY_PORT).apply {
                            broadcast = true
                            reuseAddress = true
                            soTimeout = 1_000
                        }
                    }.getOrNull() ?: return@launch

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
    ) {
        stopAdvertising()
        advertiseJob =
            scope.launch(Dispatchers.IO) {
                val beaconJson =
                    AeroJson.encodeToString(
                        LanBeacon.serializer(),
                        LanBeacon(hostName = hostName, port = port, osName = osName),
                    )
                val bytes = beaconJson.encodeToByteArray()
                val socket =
                    runCatching {
                        DatagramSocket().apply { broadcast = true }
                    }.getOrNull() ?: return@launch

                socket.use { udp ->
                    while (isActive) {
                        val targets = collectBroadcastAddresses()
                        targets.forEach { target ->
                            runCatching {
                                val packet = DatagramPacket(bytes, bytes.size, target, DISCOVERY_PORT)
                                udp.send(packet)
                            }
                        }
                        delay(1_500L)
                    }
                }
            }
    }

    actual fun stopAdvertising() {
        advertiseJob?.cancel()
        advertiseJob = null
    }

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

    private fun collectBroadcastAddresses(): List<InetAddress> {
        val result = linkedSetOf<InetAddress>()
        runCatching { result.add(InetAddress.getByName("255.255.255.255")) }
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                iface.interfaceAddresses.forEach { ifaceAddr ->
                    val broadcast = ifaceAddr.broadcast
                    if (broadcast is Inet4Address) {
                        result.add(broadcast)
                    }
                }
            }
        }
        return result.toList()
    }

    companion object {
        const val DISCOVERY_PORT = 45_678
        private const val STALE_TIMEOUT_MS = 6_000L
    }
}
