package com.aoturbo.app.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aoturbo.app.AOTurboApp
import com.aoturbo.app.R
import com.aoturbo.app.core.device.AppLauncher
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.OptimizationRun
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps a run alive when the person switches apps or locks the screen, and shows how far it is
 * in a quiet notification with a Stop button.
 */
class OptimizationForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notifications: NotificationManager by lazy { requireNotNull(getSystemService(NotificationManager::class.java)) }
    private var collectorStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val coordinator = (application as AOTurboApp).container.batchCoordinator

        when (intent?.action) {
            ACTION_CANCEL_BATCH -> {
                coordinator.cancelBatch()
                stopNow()
                return START_NOT_STICKY
            }

            ACTION_STOP_SERVICE -> {
                stopNow()
                return START_NOT_STICKY
            }
        }

        createChannel()
        startSpecialUseForeground(NOTIFICATION_ID, buildNotification(coordinator.run.value))

        if (!collectorStarted) {
            collectorStarted = true
            serviceScope.launch {
                coordinator.run.collectLatest { run ->
                    if (run.isRunning) {
                        notifications.notify(NOTIFICATION_ID, buildNotification(run))
                    } else if (run.isOver) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        if (run.phase != OptimizationRun.Phase.STOPPED) {
                            notifications.notify(COMPLETED_NOTIFICATION_ID, buildCompletedNotification(run))
                        }
                        stopSelf()
                    }
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun buildNotification(run: OptimizationRun): Notification {
        val done = run.doneCount
        val title = if (run.isCoolingDown) {
            getString(R.string.note_run_hot_title)
        } else {
            resources.getQuantityString(R.plurals.note_run_title, run.total, done, run.total)
        }
        val body = if (run.isCoolingDown) {
            resources.getQuantityString(R.plurals.note_run_hot_body, run.total, done, run.total)
        } else {
            getString(R.string.note_run_body, run.current?.appName.orEmpty(), run.batteryTempC)
        }
        val cancelIntent = Intent(this, OptimizationForegroundService::class.java)
            .setPackage(packageName)
            .setAction(ACTION_CANCEL_BATCH)
        val cancelPending = PendingIntent.getService(
            this,
            REQUEST_CANCEL,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return baseNotification(title, body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setProgress(run.total.coerceAtLeast(1), done, run.total <= 1)
            .setContentIntent(AppLauncher.openPendingIntent(this, REQUEST_OPEN_RUNNING))
            .addAction(R.drawable.ic_stop, getString(R.string.action_stop), cancelPending)
            .build()
    }

    private fun buildCompletedNotification(run: OptimizationRun): Notification {
        val done = run.doneCount
        val titleText = if (run.mode == CompileMode.SPEED) R.plurals.note_done_title else R.plurals.note_done_title_partial
        val title = resources.getQuantityString(titleText, done, done)
        val body = getString(
            if (run.phase == OptimizationRun.Phase.INTERRUPTED) R.string.note_done_lost_body else R.string.note_done_body
        )
        return baseNotification(title, body)
            .setAutoCancel(true)
            .setContentIntent(AppLauncher.openPendingIntent(this, REQUEST_OPEN_DONE))
            .build()
    }

    private fun baseNotification(title: String, body: String) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(getColor(R.color.ic_launcher_background))
        .setContentTitle(title)
        .setContentText(body)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)

    private fun createChannel() {
        // Creating a channel again only updates its name and description, for example after a language change.
        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_run_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = getString(R.string.channel_run_description) }
        )
    }

    private fun stopNow() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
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

        private const val REQUEST_OPEN_RUNNING = 10
        private const val REQUEST_CANCEL = 11
        private const val REQUEST_OPEN_DONE = 12
    }
}
