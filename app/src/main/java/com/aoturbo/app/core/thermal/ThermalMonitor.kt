package com.aoturbo.app.core.thermal

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager

data class ThermalSnapshot(
    val batteryTempC: Float,
    val thermalStatus: Int
) {
    val isOverheating: Boolean
        get() = batteryTempC >= DEFAULT_PAUSE_TEMP_C ||
            thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE

    companion object {
        const val DEFAULT_PAUSE_TEMP_C = 41.0f
    }
}

/**
 * Universal Android 11+ thermal monitor combining battery temperature and PowerManager thermal status.
 */
class ThermalMonitor(private val context: Context) {
    fun readSnapshot(): ThermalSnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tenths / 10f

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val status = try {
            pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
        } catch (_: Throwable) {
            PowerManager.THERMAL_STATUS_NONE
        }

        return ThermalSnapshot(batteryTempC = tempC, thermalStatus = status)
    }
}
