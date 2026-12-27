package com.aoturbo.app.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aoturbo.app.AOTurboApp
import com.aoturbo.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Keeps long batch ART optimizations alive safely when the user switches apps or locks the screen,
 * showing live progress, battery temperature, and a one-tap Stop button in the notification shade.
 */
class OptimizationForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val coordinator = (application as AOTurboApp).container.batchCoordinator

        when (intent?.action) {
            ACTION_CANCEL_BATCH -> {
                coordinator.cancelBatch()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_STOP_SERVICE -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        ensureChannel()
        val initial = buildNotification(coordinator.progress.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initial,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initial)
        }

        if (!collectorStarted) {
            collectorStarted = true
            serviceScope.launch {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                coordinator.progress.collectLatest { state ->
                    if (state.isRunning) {
                        nm.notify(NOTIFICATION_ID, buildNotification(state))
                    } else if (state.totalCount > 0) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        nm.notify(COMPLETED_NOTIFICATION_ID, buildCompletedNotification(state))
                        stopSelf()
                    }
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun buildNotification(state: BatchCompileProgress): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            setPackage(packageName)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, OptimizationForegroundService::class.java).apply {
            setPackage(packageName)
            action = ACTION_CANCEL_BATCH
        }
        val cancelPending = PendingIntent.getService(
            this,
            11,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (state.isThermalPaused) {
            "Thermal Guard — Cooling Down"
        } else if (state.totalCount > 0) {
            "Optimizing ${state.currentIndex} of ${state.totalCount}"
        } else {
            "AOTurbo Optimizing..."
        }

        val tempStr = String.format(Locale.US, "%.1f°C", state.batteryTempC)
        val body = if (state.currentAppName.isNotBlank()) {
            "${state.currentAppName} • $tempStr"
        } else {
            state.statusText.ifBlank { "Running offline ART optimizer • $tempStr" }
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setProgress(state.totalCount.coerceAtLeast(1), state.currentIndex, state.totalCount == 0)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", cancelPending)
            .build()
    }

    private fun buildCompletedNotification(state: BatchCompileProgress): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            setPackage(packageName)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            12,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.checkbox_on_background)
            .setContentTitle("AOTurbo Finished")
            .setContentText(state.statusText.ifBlank { "Optimization complete." })
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "App Optimization Progress",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live progress while AOTurbo optimizes apps in the background"
            }
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "aoturbo_optimization_progress"
        const val NOTIFICATION_ID = 2050
        const val COMPLETED_NOTIFICATION_ID = 2051
        const val ACTION_START = "com.aoturbo.app.ACTION_OPT_START"
        const val ACTION_CANCEL_BATCH = "com.aoturbo.app.ACTION_OPT_CANCEL"
        const val ACTION_STOP_SERVICE = "com.aoturbo.app.ACTION_OPT_STOP"
    }
}
