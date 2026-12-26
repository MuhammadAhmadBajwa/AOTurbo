package com.aoturbo.app.core.adb

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.aoturbo.app.core.security.LocalNetworkGuard
import com.aoturbo.app.ui.MainActivity

/**
 * Guides Android 11+ Wireless Debugging pairing via a Direct-Reply Notification
 * plus NsdManager mDNS auto-discovery (_adb-tls-pairing._tcp.), avoiding the need
 * for Split-Screen so Android's pairing modal stays open.
 */
object PairingNotificationHelper {
    const val CHANNEL_ID = "aoturbo_pairing_channel"
    const val NOTIFICATION_ID = 2042
    const val ACTION_REPLY = "com.aoturbo.app.ACTION_PAIR_REPLY"
    const val ACTION_CANCEL = "com.aoturbo.app.ACTION_PAIR_CANCEL"
    const val KEY_REPLY_TEXT = "key_pair_reply_text"

    @Volatile
    var discoveredPort: Int? = null
        private set

    @Volatile
    var discoveredHost: String? = null
        private set

    private const val MDNS_DISCOVERY_TIMEOUT_MS = 5 * 60 * 1000L // 5 min safety release
    private val stateLock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null

    private var nsdManager: NsdManager? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    fun startPairingHelper(context: Context) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        discoveredPort = null
        discoveredHost = null

        startMdnsPairingDiscovery(appCtx)
        showInputNotification(
            context = appCtx,
            title = "AOTurbo Pairing Ready",
            body = "Open Wireless debugging → Pair with pairing code, then pull down and reply 'port code' (or just 'code' once auto-detected)."
        )
    }

    fun stopPairingHelper(context: Context, dismissNotification: Boolean = true) {
        stopMdnsDiscovery()
        if (dismissNotification) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID)
        }
    }

    private fun startMdnsPairingDiscovery(context: Context) {
        synchronized(stateLock) {
            stopMdnsDiscoveryLocked()
            try {
                val wifiMgr = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wifiMgr?.createMulticastLock("aoturbo_pair_mdns")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            } catch (_: Throwable) {
            }

            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: run {
                stopMdnsDiscoveryLocked()
                return
            }
            nsdManager = mgr

            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    stopMdnsDiscovery()
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    try {
                        @Suppress("DEPRECATION")
                        mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(info: NsdServiceInfo) {
                                val port = info.port
                                @Suppress("DEPRECATION")
                                val host = info.host?.hostAddress
                                // Ignore mDNS pairing advertisements from any other device on the Wi-Fi LAN
                                if (port in 1..65535 && LocalNetworkGuard.isLocalDeviceHost(host)) {
                                    discoveredPort = port
                                    discoveredHost = host
                                    showInputNotification(
                                        context = context,
                                        title = "Pairing Port Found ($port)!",
                                        body = "Tap 'Enter Code' below and enter ONLY the 6-digit pairing code."
                                    )
                                }
                            }
                        })
                    } catch (_: Throwable) {
                    }
                }
            }
            discoveryListener = listener
            try {
                mgr.discoverServices("_adb-tls-pairing._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
                val autoStop = Runnable { stopMdnsDiscovery() }
                timeoutRunnable = autoStop
                mainHandler.postDelayed(autoStop, MDNS_DISCOVERY_TIMEOUT_MS)
            } catch (_: Throwable) {
                stopMdnsDiscoveryLocked()
            }
        }
    }

    private fun stopMdnsDiscovery() {
        synchronized(stateLock) {
            stopMdnsDiscoveryLocked()
        }
    }

    private fun stopMdnsDiscoveryLocked() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
        try {
            discoveryListener?.let { nsdManager?.stopServiceDiscovery(it) }
        } catch (_: Throwable) {
        } finally {
            discoveryListener = null
            nsdManager = null
        }
        try {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        } catch (_: Throwable) {
        } finally {
            multicastLock = null
        }
    }

    fun showInputNotification(context: Context, title: String, body: String) {
        ensureChannel(context)
        val hint = if (discoveredPort != null) {
            "6-digit code (port $discoveredPort detected)"
        } else {
            "port code (e.g. 37123 482910)"
        }

        val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel(hint)
            .build()

        val replyIntent = Intent(context, PairingReplyReceiver::class.java).apply {
            action = ACTION_REPLY
            setPackage(context.packageName)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(context, 1, replyIntent, replyFlags)

        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Enter Code",
            replyPendingIntent
        ).addRemoteInput(remoteInput).build()

        val cancelIntent = Intent(context, PairingReplyReceiver::class.java).apply {
            action = ACTION_CANCEL
            setPackage(context.packageName)
        }
        val cancelPendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setOngoing(true)
            .addAction(replyAction)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, notification)
    }

    fun showResultNotification(context: Context, success: Boolean, message: String) {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            setPackage(context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            3,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(
                if (success) android.R.drawable.checkbox_on_background
                else android.R.drawable.stat_notify_error
            )
            .setContentTitle(if (success) "Paired with AOTurbo!" else "Pairing Failed")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Wireless Debugging Pairing",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Enter Wireless Debugging pairing code directly from the notification shade"
            }
            nm.createNotificationChannel(ch)
        }
    }
}
