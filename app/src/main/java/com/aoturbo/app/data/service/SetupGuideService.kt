package com.aoturbo.app.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aoturbo.app.AOTurboApp
import com.aoturbo.app.R
import com.aoturbo.app.core.adb.PairingNotificationHelper
import com.aoturbo.app.core.device.AppLauncher
import com.aoturbo.app.domain.setup.GuideGoal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Shows the next setup step on top of Android's settings, and keeps AOTurbo awake there so that it can
 * notice the change. It runs only while a [SetupGuide] is open. It does nothing on its own: it has no
 * action that another app could trigger, and it carries out no command.
 */
class SetupGuideService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notifications: NotificationManager by lazy { requireNotNull(getSystemService(NotificationManager::class.java)) }
    private var collectorStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val coordinator = (application as AOTurboApp).container.setupGuide
        createChannel()

        // Android expects this call after every start, also when the guide has ended in the meantime.
        val guide = coordinator.guide.value
        startSpecialUseForeground(notificationIdFor(guide), notificationFor(guide))
        if (guide == null) {
            stopNow()
            return START_NOT_STICKY
        }

        if (!collectorStarted) {
            collectorStarted = true
            serviceScope.launch {
                coordinator.guide.collectLatest { current ->
                    when {
                        current == null -> stopNow()
                        current.isReached -> showReached(current)
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    /** The step is done. If AOTurbo cannot open by itself, a tap on this notification does it. */
    private fun showReached(guide: SetupGuide) {
        stopForeground(STOP_FOREGROUND_DETACH)
        // The pairing receiver has already put "Paired" in place of the code question.
        if (guide.goal != GuideGoal.PAIR) notifications.notify(NOTIFICATION_ID, notificationFor(guide))
        stopSelf()
    }

    private fun stopNow() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notificationIdFor(guide: SetupGuide?): Int =
        if (guide?.goal == GuideGoal.PAIR) PairingNotificationHelper.NOTIFICATION_ID else NOTIFICATION_ID

    private fun notificationFor(guide: SetupGuide?): Notification = when {
        guide == null -> build(GuideText(getString(R.string.app_name), ""), isOver = true)
        // While pairing, the notification is the one that takes the code. It keeps its own safety rules.
        guide.goal == GuideGoal.PAIR -> PairingNotificationHelper.buildInputNotification(this)
        else -> build(SetupGuideTexts.of(this, guide), isOver = guide.isReached)
    }

    private fun build(text: GuideText, isOver: Boolean) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(getColor(R.color.ic_launcher_background))
        .setContentTitle(text.title)
        .setContentText(text.body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setLocalOnly(true)
        .setOngoing(!isOver)
        .setAutoCancel(isOver)
        .setContentIntent(AppLauncher.openPendingIntent(this, REQUEST_OPEN))
        .build()

    private fun createChannel() {
        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_guide_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.channel_guide_description)
                setSound(null, null)
                enableVibration(false)
            }
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "aoturbo_setup_guide"
        private const val NOTIFICATION_ID = 2060
        private const val REQUEST_OPEN = 20

        fun dismissNotification(context: Context) {
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
    }
}
