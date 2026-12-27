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

data class PairingEndpoint(val host: String?, val port: Int)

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
    var discoveredEndpoint: PairingEndpoint? = null
        private set

    private const val MDNS_DISCOVERY_TIMEOUT_MS = 5 * 60 * 1000L // 5 min safety release
    private const val MAX_MDNS_RESOLVE_QUEUE = 16
    private const val MAX_MDNS_RESOLVE_ATTEMPTS = 32

    private val stateLock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null

    private var sessionGeneration: Long = 0L
    private var isSessionActive: Boolean = false
    private var endpointConflictDetected: Boolean = false
    private val activeLocalServices = LinkedHashMap<String, PairingEndpoint>()

    private var nsdManager: NsdManager? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    fun currentSessionState(): Pair<Boolean, PairingEndpoint?> = synchronized(stateLock) {
        isSessionActive to discoveredEndpoint
    }

    fun startPairingHelper(context: Context) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        val myGen = synchronized(stateLock) {
            sessionGeneration++
            isSessionActive = true
            discoveredEndpoint = null
            endpointConflictDetected = false
            activeLocalServices.clear()
            sessionGeneration
        }

        startMdnsPairingDiscovery(appCtx, myGen)
        showInputNotification(
            context = appCtx,
            title = "AOTurbo Pairing Ready",
            body = "Open Wireless debugging → Pair with pairing code, then pull down and reply 'port code' (or just 'code' once auto-detected)."
        )
    }

    fun stopPairingHelper(context: Context, dismissNotification: Boolean = true) {
        val appCtx = context.applicationContext
        synchronized(stateLock) {
            isSessionActive = false
            sessionGeneration++
            discoveredEndpoint = null
            endpointConflictDetected = false
            activeLocalServices.clear()
            stopMdnsDiscoveryLocked()
        }
        cancelReplyPendingIntent(appCtx)
        if (dismissNotification) {
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID)
        }
    }

    private fun cancelReplyPendingIntent(context: Context) {
        val replyIntent = Intent(context, PairingReplyReceiver::class.java).apply {
            action = ACTION_REPLY
            setPackage(context.packageName)
        }
        val cancelFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_NO_CREATE
        }
        PendingIntent.getBroadcast(context, 1, replyIntent, cancelFlags)?.cancel()
    }

    private fun startMdnsPairingDiscovery(context: Context, myGen: Long) {
        synchronized(stateLock) {
            stopMdnsDiscoveryLocked()
            if (!isSessionActive || sessionGeneration != myGen) return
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

            val resolveQueue = ArrayDeque<Pair<NsdServiceInfo, Boolean>>()
            var resolveInFlight = false
            var totalResolveAttempts = 0
            lateinit var listener: NsdManager.DiscoveryListener

            fun drainNext() {
                val next = synchronized(stateLock) {
                    if (!isSessionActive ||
                        sessionGeneration != myGen ||
                        discoveryListener !== listener ||
                        resolveInFlight ||
                        resolveQueue.isEmpty() ||
                        totalResolveAttempts >= MAX_MDNS_RESOLVE_ATTEMPTS
                    ) {
                        return
                    }
                    resolveInFlight = true
                    totalResolveAttempts++
                    resolveQueue.removeFirst()
                }
                val (serviceInfo, isRetry) = next
                try {
                    @Suppress("DEPRECATION")
                    mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            synchronized(stateLock) {
                                resolveInFlight = false
                                if (isSessionActive &&
                                    sessionGeneration == myGen &&
                                    discoveryListener === listener &&
                                    errorCode == NsdManager.FAILURE_ALREADY_ACTIVE &&
                                    !isRetry &&
                                    totalResolveAttempts < MAX_MDNS_RESOLVE_ATTEMPTS &&
                                    resolveQueue.size < MAX_MDNS_RESOLVE_QUEUE
                                ) {
                                    resolveQueue.addLast(info to true)
                                }
                            }
                            drainNext()
                        }

                        override fun onServiceResolved(info: NsdServiceInfo) {
                            var notifyTitle: String? = null
                            var notifyBody: String? = null
                            val freshLocal = LocalNetworkGuard.getAllLocalAddresses()
                            synchronized(stateLock) {
                                resolveInFlight = false
                                if (!isSessionActive || sessionGeneration != myGen || discoveryListener !== listener) {
                                    return
                                }
                                if (!LocalAdbManager.isValidAdbMdnsServiceName(info.serviceName)) {
                                    // Ignore non-adb mDNS advertisements
                                } else {
                                    val port = info.port
                                    @Suppress("DEPRECATION")
                                    val host = info.host?.hostAddress
                                    // Ignore mDNS pairing advertisements from any other device on the Wi-Fi LAN
                                    if (port in 1..65535 && LocalNetworkGuard.isLocalDeviceHost(host, freshLocal)) {
                                        val safeHost = LocalNetworkGuard.canonicalConnectHost(host!!)
                                        val ep = PairingEndpoint(safeHost, port)
                                        activeLocalServices[info.serviceName] = ep
                                        val distinctEndpoints = activeLocalServices.values.toSet()
                                        if (distinctEndpoints.size > 1) {
                                            endpointConflictDetected = true
                                            discoveredEndpoint = null
                                            notifyTitle = "Multiple Pairing Services Detected"
                                            notifyBody = "Enter 'port code' manually for safety."
                                        } else if (!endpointConflictDetected && distinctEndpoints.size == 1) {
                                            discoveredEndpoint = ep
                                            notifyTitle = "Pairing Port Found ($port)!"
                                            notifyBody = "Tap 'Enter Code' below and enter ONLY the 6-digit pairing code."
                                        }
                                    }
                                }
                            }
                            if (notifyTitle != null && notifyBody != null) {
                                showInputNotification(
                                    context = context,
                                    title = notifyTitle!!,
                                    body = notifyBody!!
                                )
                            }
                            drainNext()
                        }
                    })
                } catch (_: Throwable) {
                    synchronized(stateLock) {
                        resolveInFlight = false
                    }
                    drainNext()
                }
            }

            listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    stopMdnsDiscovery()
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    var resetNotification = false
                    synchronized(stateLock) {
                        if (isSessionActive && sessionGeneration == myGen && discoveryListener === listener) {
                            val removed = activeLocalServices.remove(serviceInfo.serviceName)
                            if (removed != null && !endpointConflictDetected && activeLocalServices.isEmpty()) {
                                discoveredEndpoint = null
                                resetNotification = true
                            }
                        }
                    }
                    if (resetNotification) {
                        showInputNotification(
                            context = context,
                            title = "AOTurbo Pairing Ready",
                            body = "Open Wireless debugging → Pair with pairing code, then pull down and reply 'port code' (or just 'code' once auto-detected)."
                        )
                    }
                }

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (!LocalAdbManager.isValidAdbMdnsServiceName(serviceInfo.serviceName)) return
                    val shouldDrain = synchronized(stateLock) {
                        if (!isSessionActive ||
                            sessionGeneration != myGen ||
                            discoveryListener !== listener ||
                            resolveQueue.size >= MAX_MDNS_RESOLVE_QUEUE ||
                            totalResolveAttempts >= MAX_MDNS_RESOLVE_ATTEMPTS
                        ) {
                            false
                        } else {
                            resolveQueue.addLast(serviceInfo to false)
                            !resolveInFlight
                        }
                    }
                    if (shouldDrain) drainNext()
                }
            }
            discoveryListener = listener
            try {
                mgr.discoverServices("_adb-tls-pairing._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
                val autoStop = Runnable { stopPairingHelper(context.applicationContext, dismissNotification = true) }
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
        val detectedPort = discoveredEndpoint?.port
        val hint = if (detectedPort != null) {
            "6-digit code (port $detectedPort detected)"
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
            .setLocalOnly(true)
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
            .setLocalOnly(true)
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
