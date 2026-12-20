package com.aoturbo.app.core.adb

/**
 * Abstraction over local Android Wireless Debugging (ADB over TLS) transport.
 */
interface AdbClient {
    val isAdbConnected: Boolean

    fun getLocalWifiIp(): String?

    suspend fun pairLocal(port: Int, pairingCode: String, hostOverride: String? = null): Result<Unit>

    suspend fun autoConnectLocal(timeoutMs: Long = 8000L): Result<Unit>

    suspend fun connectManual(port: Int, hostOverride: String? = null): Result<String>

    suspend fun disconnectLocal()

    suspend fun runShell(command: String): Result<String>
}
