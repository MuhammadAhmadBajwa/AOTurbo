package com.aoturbo.app.core.device

import android.content.Context
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.aoturbo.app.domain.setup.DeviceReadiness
import com.aoturbo.app.domain.setup.SwitchState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Tells whether Wi-Fi, Developer options and Wireless debugging are on. It only reads: AOTurbo never
 * changes a system setting itself, the person does.
 */
class DeviceReadinessMonitor(context: Context) {
    private val resolver = context.contentResolver
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    fun read(): DeviceReadiness = DeviceReadiness(
        wifi = readWifi(),
        developerOptions = readGlobal(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
        wirelessDebugging = readGlobal(ADB_WIFI_ENABLED)
    )

    /** Starts with the state now, then sends every change while someone listens. */
    val changes: Flow<DeviceReadiness> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(read())
            }
        }
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(read().copy(wifi = SwitchState.ON))
            }

            override fun onLost(network: Network) {
                trySend(read().copy(wifi = SwitchState.OFF))
            }
        }

        trySend(read())
        for (key in listOf(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, ADB_WIFI_ENABLED)) {
            runCatching { resolver.registerContentObserver(Settings.Global.getUriFor(key), false, observer) }
        }
        val wifiOnly = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val isWatchingWifi = runCatching { connectivity?.registerNetworkCallback(wifiOnly, networkCallback) }.isSuccess

        awaitClose {
            resolver.unregisterContentObserver(observer)
            if (isWatchingWifi) runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
        }
    }.conflate().distinctUntilChanged()

    private fun readWifi(): SwitchState {
        val manager = connectivity ?: return SwitchState.UNKNOWN
        return try {
            @Suppress("DEPRECATION") // The callback above gives changes, this gives the state right now.
            val onWifi = manager.allNetworks.any { network ->
                manager.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            }
            if (onWifi) SwitchState.ON else SwitchState.OFF
        } catch (_: SecurityException) {
            SwitchState.UNKNOWN
        }
    }

    /** Newer Android versions may refuse to tell an app about a setting. Then the answer is "unknown". */
    private fun readGlobal(key: String): SwitchState = try {
        when (Settings.Global.getInt(resolver, key)) {
            0 -> SwitchState.OFF
            else -> SwitchState.ON
        }
    } catch (_: Settings.SettingNotFoundException) {
        // Never written means never switched on, except on versions that hide the value this way.
        if (Build.VERSION.SDK_INT > LAST_VERSION_THAT_TELLS) SwitchState.UNKNOWN else SwitchState.OFF
    } catch (_: SecurityException) {
        SwitchState.UNKNOWN
    }

    private companion object {
        /** `Settings.Global.ADB_WIFI_ENABLED`, readable but not part of the public API. */
        const val ADB_WIFI_ENABLED = "adb_wifi_enabled"

        /** Android 16. Later versions can keep these two values from apps. */
        const val LAST_VERSION_THAT_TELLS = 36
    }
}
