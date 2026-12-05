package com.aerodeck.platform

import android.os.Build
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.NetworkInterface

actual object PlatformInfo {
    actual val isDesktop: Boolean = false

    actual val platformName: String
        get() = "Android ${Build.VERSION.RELEASE}"

    actual val deviceName: String
        get() = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

    actual val pendingPairingUri: StateFlow<String?> =
        AndroidPlatformContext.pendingPairingUri.asStateFlow()

    actual fun localIpAddresses(): List<String> {
        val found = linkedSetOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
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
        AndroidPlatformContext.pendingPairingUri.value = null
    }
}
