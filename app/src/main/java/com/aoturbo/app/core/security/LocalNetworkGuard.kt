package com.aoturbo.app.core.security

import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Enforces AOTurbo's strict offline / local-device-only guarantee:
 * rejects any host IP that does not belong to this device's own local network interfaces or loopback.
 */
object LocalNetworkGuard {
    private val loopbackHosts = setOf("127.0.0.1", "::1", "0:0:0:0:0:0:0:1", "localhost")

    fun getAllLocalAddresses(): Set<String> {
        val addrs = HashSet<String>(loopbackHosts)
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return addrs
            for (ni in interfaces) {
                if (!ni.isUp) continue
                for (addr in ni.inetAddresses) {
                    if (addr.isLinkLocalAddress) continue
                    val raw = addr.hostAddress ?: continue
                    val normalized = normalizeHostLiteral(raw)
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
        val normalized = normalizeHostLiteral(host)
        if (normalized.isEmpty() || isIpv6LinkLocal(normalized)) return false
        return normalized in localAddresses
    }

    /**
     * Normalizes a host literal (trims, strips optional IPv6 brackets, lowercases).
     * Rejects any host containing `%` (zone IDs or malformed suffixes) and never performs DNS resolution.
     */
    fun normalizeHostLiteral(host: String): String {
        var s = host.trim().lowercase()
        if (s.startsWith("[") && s.endsWith("]") && s.length > 2) {
            s = s.substring(1, s.length - 1)
        }
        if (s.contains('%')) return ""
        return s
    }

    private fun isIpv6LinkLocal(normalized: String): Boolean {
        if (!normalized.contains(':')) return false
        val firstHextet = normalized.substringBefore(':')
        return firstHextet.length == 4 &&
            (firstHextet.startsWith("fe8") ||
                firstHextet.startsWith("fe9") ||
                firstHextet.startsWith("fea") ||
                firstHextet.startsWith("feb"))
    }

    /**
     * Maps `"localhost"` directly to `"127.0.0.1"` to avoid trusting `/etc/hosts` on modified devices.
     */
    fun canonicalConnectHost(host: String): String {
        val normalized = normalizeHostLiteral(host)
        return if (normalized == "localhost") "127.0.0.1" else normalized
    }

    /**
     * Parses `port`, `ipv4:port`, or `[ipv6]:port` safely without breaking IPv6 colons.
     */
    fun parseHostAndPort(input: String): Pair<String?, Int?> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null to null
        if (trimmed.startsWith("[")) {
            val closeBracket = trimmed.indexOf(']')
            if (closeBracket <= 1) return null to null
            val host = trimmed.substring(1, closeBracket).trim().ifEmpty { null }
            val rest = trimmed.substring(closeBracket + 1)
            if (!rest.startsWith(":")) return host to null
            return host to rest.substring(1).trim().toIntOrNull()
        }
        val lastColon = trimmed.lastIndexOf(':')
        return if (lastColon > 0) {
            val host = trimmed.substring(0, lastColon).trim().ifEmpty { null }
            val port = trimmed.substring(lastColon + 1).trim().toIntOrNull()
            host to port
        } else {
            null to trimmed.toIntOrNull()
        }
    }
}
