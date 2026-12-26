package com.aoturbo.app.core.security

import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Enforces AOTurbo's strict offline / local-device-only guarantee:
 * rejects any host IP that does not belong to this device's own local network interfaces or loopback.
 */
object LocalNetworkGuard {
    private val loopbackHosts = setOf("127.0.0.1", "::1", "localhost")

    fun getAllLocalAddresses(): Set<String> {
        val addrs = HashSet<String>(loopbackHosts)
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return addrs
            for (ni in interfaces) {
                if (!ni.isUp) continue
                for (addr in ni.inetAddresses) {
                    val raw = addr.hostAddress ?: continue
                    val normalized = stripZoneId(raw)
                    if (normalized.isNotEmpty()) {
                        addrs.add(normalized)
                    }
                }
            }
        } catch (_: Throwable) {
            // Retain loopback addresses at minimum
        }
        return addrs
    }

    fun getPreferredLocalWifiIp(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            var fallback: String? = null
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                for (addr in ni.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ni.name.startsWith("wlan", ignoreCase = true)) return ip
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback
        } catch (_: Throwable) {
            null
        }
    }

    fun isLocalDeviceHost(
        host: String?,
        localAddresses: Set<String> = getAllLocalAddresses()
    ): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = stripZoneId(host.trim().lowercase())
        return normalized in localAddresses
    }

    private fun stripZoneId(ip: String): String {
        val idx = ip.indexOf('%')
        return if (idx >= 0) ip.substring(0, idx) else ip
    }
}
