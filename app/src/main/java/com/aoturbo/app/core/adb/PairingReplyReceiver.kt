package com.aoturbo.app.core.adb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.aoturbo.app.AOTurboApp
import com.aoturbo.app.core.security.LocalNetworkGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class PairingReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PairingNotificationHelper.ACTION_CANCEL -> {
                PairingNotificationHelper.stopPairingHelper(context, dismissNotification = true)
            }

            PairingNotificationHelper.ACTION_REPLY -> {
                val (active, endpoint) = PairingNotificationHelper.currentSessionState()
                if (!active) return
                if (!pairingInFlight.compareAndSet(false, true)) return

                val input = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(PairingNotificationHelper.KEY_REPLY_TEXT)
                    ?.toString()
                    ?.trim()
                    .orEmpty()

                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val parsed = parsePairingInput(
                            raw = input,
                            autoHost = endpoint?.host,
                            autoPort = endpoint?.port
                        )
                        if (parsed == null) {
                            PairingNotificationHelper.showInputNotification(
                                context = context,
                                title = "Invalid Format — Try Again",
                                body = "Enter 'port code' (e.g. 37123 482910), or just the 6-digit code if port was auto-detected."
                            )
                            return@launch
                        }

                        val (host, port, code) = parsed
                        PairingNotificationHelper.showInputNotification(
                            context = context,
                            title = "Pairing on port $port...",
                            body = "Completing TLSv1.3 SPAKE2 handshake..."
                        )

                        val app = context.applicationContext as? AOTurboApp ?: return@launch
                        val adb = app.container.adbClient
                        val res = adb.pairLocal(port, code, host)
                        if (res.isSuccess) {
                            PairingNotificationHelper.stopPairingHelper(context, dismissNotification = false)
                            PairingNotificationHelper.showResultNotification(
                                context = context,
                                success = true,
                                message = "Paired on port $port! Tap to return to AOTurbo and connect."
                            )
                        } else {
                            val rawErr = res.exceptionOrNull()?.message ?: "Handshake failed"
                            // Never echo back the 6-digit pairing code in a notification
                            val safeErr = rawErr.replace(code, "******").take(140)
                            PairingNotificationHelper.showInputNotification(
                                context = context,
                                title = "Pairing Failed — Try Again",
                                body = "$safeErr. Re-check port & 6-digit code (format: 'port code')."
                            )
                        }
                    } finally {
                        pairingInFlight.set(false)
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        private val pairingInFlight = AtomicBoolean(false)

        internal fun parsePairingInput(
            raw: String,
            autoHost: String?,
            autoPort: Int?
        ): Triple<String?, Int, String>? {
            val tokens = raw.split(Regex("[\\s,]+")).filter { it.isNotBlank() }
            if (tokens.isEmpty()) return null

            if (tokens.size == 1) {
                val single = tokens[0]
                if (single.length == 6 && single.all { it.isDigit() }) {
                    val port = autoPort ?: return null
                    return Triple(autoHost, port, single)
                }
                if (single.contains(":")) {
                    val p = single.split(":")
                    if (p.size == 2) {
                        val port = p[0].toIntOrNull() ?: return null
                        val code = p[1]
                        if (port in 1..65535 && code.length == 6 && code.all { it.isDigit() }) {
                            return Triple(null, port, code)
                        }
                    }
                }
                return null
            }

            val first = tokens[0]
            val second = tokens[1]
            val (host, port) = LocalNetworkGuard.parseHostAndPort(first)
            if (port == null || port !in 1..65535) return null
            if (second.length != 6 || !second.all { it.isDigit() }) return null
            return Triple(host, port, second)
        }
    }
}
