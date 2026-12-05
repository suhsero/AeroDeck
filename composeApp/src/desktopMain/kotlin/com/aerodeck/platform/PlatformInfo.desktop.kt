package com.aerodeck.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

actual object PlatformInfo {
    actual val isDesktop: Boolean = true

    actual val platformName: String
        get() = System.getProperty("os.name") ?: "Desktop JVM"

    actual val deviceName: String
        get() = runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("Desktop")

    private val _pendingPairingUri = MutableStateFlow<String?>(null)
    actual val pendingPairingUri: StateFlow<String?> = _pendingPairingUri.asStateFlow()

    actual fun localIpAddresses(): List<String> {
        val found = linkedSetOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        found.add(addr.hostAddress)
                    }
                }
            }
        }
        return if (found.isEmpty()) listOf("127.0.0.1") else found.toList()
    }

    actual fun currentTimeMillis(): Long = System.currentTimeMillis()

    actual fun consumePendingPairingUri() {
        _pendingPairingUri.value = null
    }
}
