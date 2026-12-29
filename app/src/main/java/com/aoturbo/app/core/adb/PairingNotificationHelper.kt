package com.aoturbo.app.core.adb

import android.app.Notification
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
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.aoturbo.app.R
import com.aoturbo.app.core.device.AppLauncher
import com.aoturbo.app.core.security.LocalNetworkGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PairingEndpoint(val host: String?, val port: Int)

/** What came of the pairing notification so far. Null while nothing has been typed. */
enum class PairingOutcome {
    PAIRED,

    /** Android did not accept the code. The person can type another one. */
    REFUSED,

    /** The person pressed Cancel, or nobody typed a code in time. */
    ENDED
}

/** What the pairing notification says. */
enum class PairingNote(@StringRes val title: Int, @StringRes val body: Int) {
    /** Android's code is not on screen yet. */
    WAITING(R.string.note_pair_waiting_title, R.string.note_pair_waiting_body),

    /** Android shows its code now, and the port was found. */
    TYPE_CODE(R.string.note_pair_code_title, R.string.note_pair_code_body),

    /** More than one pairing service answered from this phone, so the port has to be typed too. */
    TYPE_PORT_AND_CODE(R.string.note_pair_port_title, R.string.note_pair_port_body),
    NOT_A_CODE(R.string.note_pair_format_title, R.string.note_pair_format_body),
    WORKING(R.string.note_pair_working_title, R.string.note_pair_working_body),
    REFUSED(R.string.note_pair_refused_title, R.string.note_pair_refused_body)
}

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

    private val _outcome = MutableStateFlow<PairingOutcome?>(null)
    val outcome: StateFlow<PairingOutcome?> = _outcome.asStateFlow()

    @Volatile
    private var note: PairingNote = PairingNote.WAITING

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

        _outcome.value = null
        startMdnsPairingDiscovery(appCtx, myGen)
        showInputNotification(appCtx, PairingNote.WAITING)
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
            dismissNotification(appCtx)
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
                            var nextNote: PairingNote? = null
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
                                            nextNote = PairingNote.TYPE_PORT_AND_CODE
                                        } else if (!endpointConflictDetected && distinctEndpoints.size == 1) {
                                            discoveredEndpoint = ep
                                            nextNote = PairingNote.TYPE_CODE
                                        }
                                    }
                                }
                            }
                            nextNote?.let { showInputNotification(context, it) }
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
                        showInputNotification(context, PairingNote.WAITING)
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
                val autoStop = Runnable {
                    stopPairingHelper(context.applicationContext, dismissNotification = true)
                    reportOutcome(PairingOutcome.ENDED)
                }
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

    /** Tells the setup screens how it went. */
    internal fun reportOutcome(result: PairingOutcome) {
        _outcome.value = result
    }

    fun showInputNotification(context: Context, note: PairingNote) {
        this.note = note
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildInputNotification(context))
    }

    /** The notification as it should look now. The setup guide also runs its foreground service with it. */
    fun buildInputNotification(context: Context): Notification {
        ensureChannel(context)
        val title = context.getString(note.title)
        val body = context.getString(note.body)
        val hint = context.getString(
            if (discoveredEndpoint != null) R.string.note_pair_hint_code else R.string.note_pair_hint_port_and_code
        )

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
            R.drawable.ic_notification,
            context.getString(R.string.note_action_enter_code),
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

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.ic_launcher_background))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setLocalOnly(true)
            .setOngoing(true)
            .addAction(replyAction)
            .addAction(R.drawable.ic_close, context.getString(R.string.action_cancel), cancelPendingIntent)
            .build()
    }

    /** Shown after the phone accepted the code. The tap is the way back if AOTurbo can't open by itself. */
    fun showPairedNotification(context: Context) {
        ensureChannel(context)
        val body = context.getString(R.string.note_paired_body)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.ic_launcher_background))
            .setContentTitle(context.getString(R.string.note_paired_title))
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setLocalOnly(true)
            .setAutoCancel(true)
            .setContentIntent(AppLauncher.openPendingIntent(context, requestCode = 3))
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, notification)
    }

    fun dismissNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Creating a channel again only updates its name and description, for example after a language change.
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_pairing_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_pairing_description)
            }
        )
    }
}
