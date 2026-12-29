package com.aoturbo.app.data.connection

import com.aoturbo.app.core.adb.AdbClient
import com.aoturbo.app.core.security.LocalNetworkGuard
import com.aoturbo.app.data.log.ActivityLog
import com.aoturbo.app.data.preferences.UserPreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class ConnectionState {
    DISCONNECTED,
    PAIRING,
    CONNECTING,
    CONNECTED,

    /** It was connected, and Android ended it: Wireless debugging went off, or Wi-Fi changed. */
    LOST
}

/** How an attempt to pair or connect ended. */
enum class ConnectionResult { CONNECTED, NOT_FOUND, CODE_REFUSED, PORT_INVALID }

/**
 * The one connection to the phone AOTurbo runs on, shared by every screen.
 * Which addresses are allowed is decided one layer down, in [LocalNetworkGuard] and the [AdbClient].
 */
class DeviceConnection(
    private val adbClient: AdbClient,
    private val preferences: UserPreferencesStore,
    private val log: ActivityLog
) {
    private val attempt = Mutex()
    private val _state = MutableStateFlow(ConnectionState.DISCONNECTED)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    val isConnected: Boolean get() = _state.value == ConnectionState.CONNECTED

    /** Pairs with the code that Android shows, then connects. The code is never logged or kept. */
    suspend fun pair(portText: String, code: String): ConnectionResult {
        val (host, port) = LocalNetworkGuard.parseHostAndPort(portText)
        if (port == null || port !in VALID_PORTS) return ConnectionResult.PORT_INVALID
        val result = attempt.withLock {
            _state.value = ConnectionState.PAIRING
            try {
                log.add("Pairing with this phone")
                adbClient.pairLocal(port, code, host)
            } finally {
                _state.value = ConnectionState.DISCONNECTED
            }
        }
        result.onFailure { error ->
            log.add("Pairing failed: ${error.messageWithout(code)}")
            return ConnectionResult.CODE_REFUSED
        }
        onPaired()
        return connect()
    }

    /** The phone accepted AOTurbo's key, either here or through the pairing notification. */
    fun onPaired() {
        log.add("Paired with this phone")
        preferences.setPaired(true)
    }

    /**
     * Finds Wireless debugging on this phone and connects.
     * @param quietly keeps the screens as they are until the connection stands.
     */
    suspend fun connect(quietly: Boolean = false): ConnectionResult = connectWith(quietly) {
        log.add("Looking for Wireless debugging on this phone")
        adbClient.autoConnectLocal(timeoutMs = SEARCH_TIMEOUT_MS)
    }

    /** For phones where the search finds nothing: the person types the port that Android shows. */
    suspend fun connectByPort(portText: String): ConnectionResult {
        val (host, port) = LocalNetworkGuard.parseHostAndPort(portText)
        if (port == null || port !in VALID_PORTS) return ConnectionResult.PORT_INVALID
        return connectWith(quietly = false) {
            log.add("Connecting by port")
            adbClient.connectManual(port, host).map { }
        }
    }

    suspend fun disconnect() = attempt.withLock {
        adbClient.disconnectLocal()
        _state.value = ConnectionState.DISCONNECTED
        log.add("Disconnected")
    }

    /**
     * Notices a connection that Android ended. Called when the app comes to the front and after
     * a command failed. Returns true while the connection stands.
     */
    fun checkAlive(): Boolean {
        if (isConnected && !adbClient.isAdbConnected) {
            _state.value = ConnectionState.LOST
            log.add("The connection was lost")
        }
        return isConnected
    }

    private suspend fun connectWith(quietly: Boolean, connect: suspend () -> Result<Unit>): ConnectionResult =
        attempt.withLock {
            if (adbClient.isAdbConnected) {
                _state.value = ConnectionState.CONNECTED
                return@withLock ConnectionResult.CONNECTED
            }
            val before = _state.value
            if (!quietly) _state.value = ConnectionState.CONNECTING
            val result = try {
                connect()
            } catch (e: CancellationException) {
                _state.value = before
                throw e
            }
            result.fold(
                onSuccess = {
                    log.add("Connected through Wireless debugging")
                    preferences.setPaired(true)
                    _state.value = ConnectionState.CONNECTED
                    ConnectionResult.CONNECTED
                },
                onFailure = { error ->
                    log.add("Could not connect: ${error.message ?: "no answer"}")
                    _state.value = if (quietly) before else ConnectionState.DISCONNECTED
                    ConnectionResult.NOT_FOUND
                }
            )
        }

    private fun Throwable.messageWithout(code: String): String {
        val raw = message ?: "no reason given"
        val clean = code.trim()
        return if (clean.isEmpty()) raw else raw.replace(clean, "******")
    }

    private companion object {
        val VALID_PORTS = 1..65_535
        const val SEARCH_TIMEOUT_MS = 8_000L
    }
}
