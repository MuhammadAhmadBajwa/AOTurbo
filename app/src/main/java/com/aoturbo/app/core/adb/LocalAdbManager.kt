package com.aoturbo.app.core.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.aoturbo.app.core.security.KeystoreVault
import com.aoturbo.app.core.security.LocalNetworkGuard
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.conscrypt.Conscrypt
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Security
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.UUID

/**
 * Direct local Android 11+ Wireless Debugging manager powered by libadb-android.
 * Security hardening:
 * - Persists its RSA-2048 private key encrypted at rest via Android Keystore (AES-256-GCM).
 * - Enforces LocalNetworkGuard on all pairing, manual connect, and mDNS auto-connect paths
 *   so AOTurbo can never connect to an external server or rogue device on a shared Wi-Fi LAN.
 */
class LocalAdbManager(
    private val appContext: Context
) : AbsAdbConnectionManager(), AdbClient {

    private val shellMutex = Mutex()
    private val encryptedKeyFile = File(appContext.filesDir, "aoturbo_adb_private.pk8.enc")
    private val legacyPlaintextKeyFile = File(appContext.filesDir, "aoturbo_adb_private.pk8")
    private val certFile = File(appContext.filesDir, "aoturbo_adb_cert.der")

    private val cachedPrivateKey: PrivateKey
    private val cachedCertificate: Certificate

    init {
        ensureSecurityProviders()
        setApi(Build.VERSION.SDK_INT)

        val (key, cert) = loadOrCreateCredentials()
        cachedPrivateKey = key
        cachedCertificate = cert
    }

    override val isAdbConnected: Boolean
        get() = super.isConnected()

    override fun getPrivateKey(): PrivateKey = cachedPrivateKey

    override fun getCertificate(): Certificate = cachedCertificate

    override fun getDeviceName(): String = "AOTurbo"

    private fun ensureSecurityProviders() {
        try {
            if (Security.getProvider("Conscrypt") == null) {
                Security.insertProviderAt(Conscrypt.newProvider(), 1)
            }
        } catch (_: Throwable) {
            // System TLS provider fallback
        }
        try {
            if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
                Security.addProvider(BouncyCastleProvider())
            }
        } catch (_: Throwable) {
            // Already registered
        }
    }

    private fun loadOrCreateCredentials(): Pair<PrivateKey, Certificate> {
        // 1. Seamless migration from legacy plaintext private key -> Keystore-encrypted blob
        if (!encryptedKeyFile.exists() && legacyPlaintextKeyFile.exists() && certFile.exists()) {
            var rawKey: ByteArray? = null
            try {
                rawKey = legacyPlaintextKeyFile.readBytes()
                val privateKey = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(rawKey))
                val cert = CertificateFactory.getInstance("X.509")
                    .generateCertificate(ByteArrayInputStream(certFile.readBytes()))
                KeystoreVault.encryptToFile(encryptedKeyFile, rawKey)
                KeystoreVault.hardenFilePermissions(certFile)
                KeystoreVault.secureDelete(legacyPlaintextKeyFile)
                return privateKey to cert
            } catch (_: Throwable) {
                KeystoreVault.secureDelete(legacyPlaintextKeyFile)
                encryptedKeyFile.delete()
                certFile.delete()
            } finally {
                rawKey?.fill(0)
            }
        }

        // 2. Load Keystore-encrypted RSA private key
        if (encryptedKeyFile.exists() && certFile.exists()) {
            var decrypted: ByteArray? = null
            try {
                decrypted = KeystoreVault.decryptFromFile(encryptedKeyFile)
                val privateKey = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(decrypted))
                val cert = CertificateFactory.getInstance("X.509")
                    .generateCertificate(ByteArrayInputStream(certFile.readBytes()))
                if (legacyPlaintextKeyFile.exists()) {
                    KeystoreVault.secureDelete(legacyPlaintextKeyFile)
                }
                return privateKey to cert
            } catch (_: Throwable) {
                encryptedKeyFile.delete()
                certFile.delete()
            } finally {
                decrypted?.fill(0)
            }
        }

        // 3. Generate fresh RSA-2048 keypair & 10-year self-signed X.509 certificate
        val keyPair = KeyPairGenerator.getInstance("RSA").apply {
            initialize(2048)
        }.generateKeyPair()

        val now = System.currentTimeMillis()
        val subject = X500Name("CN=AOTurbo")
        val certBuilder = JcaX509v3CertificateBuilder(
            subject,
            BigInteger.valueOf(now),
            Date(now - 86_400_000L),
            Date(now + 10L * 365L * 86_400_000L),
            subject,
            keyPair.public
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(keyPair.private)
        val cert = JcaX509CertificateConverter().getCertificate(certBuilder.build(signer))

        val encodedKey = keyPair.private.encoded
        try {
            KeystoreVault.encryptToFile(encryptedKeyFile, encodedKey)
        } finally {
            encodedKey.fill(0)
        }
        KeystoreVault.secureDelete(legacyPlaintextKeyFile)

        certFile.writeBytes(cert.encoded)
        KeystoreVault.hardenFilePermissions(certFile)

        return keyPair.private to cert
    }

    override fun getLocalWifiIp(): String? = LocalNetworkGuard.getPreferredLocalWifiIp()

    override suspend fun pairLocal(
        port: Int,
        pairingCode: String,
        hostOverride: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanCode = pairingCode.trim()
            require(port in 1..65535) { "Invalid pairing port: $port" }
            require(cleanCode.length == 6 && cleanCode.all { it.isDigit() }) {
                "Pairing code must be 6 digits"
            }
            val candidates = buildLocalOnlyHostCandidates(hostOverride)
            var lastErr: Throwable? = null
            for (host in candidates) {
                try {
                    if (pair(host, port, cleanCode)) return@runCatching
                } catch (t: Throwable) {
                    lastErr = t
                }
            }
            throw lastErr ?: IllegalStateException(
                "Pairing failed on local port $port."
            )
        }
    }

    override suspend fun autoConnectLocal(timeoutMs: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (isConnected) return@runCatching
                val discovered = discoverLocalConnectEndpoint(timeoutMs)
                    ?: throw IllegalStateException(
                        "Could not auto-discover local Wireless Debugging. Make sure Wireless Debugging is ON, or enter the Connect Port manually."
                    )

                val (host, port) = discovered
                if (!LocalNetworkGuard.isLocalDeviceHost(host)) {
                    throw SecurityException(
                        "Blocked non-local host: AOTurbo only connects to this device."
                    )
                }
                val safeHost = LocalNetworkGuard.canonicalConnectHost(host)
                val ok = connect(safeHost, port)
                if (!ok && !isConnected) {
                    throw IllegalStateException("Local Wireless Debugging connection failed on port $port. Pair first if not paired.")
                }
            }
        }

    override suspend fun connectManual(port: Int, hostOverride: String?): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(port in 1..65535) { "Invalid connect port: $port" }
                if (isConnected) {
                    try {
                        disconnect()
                    } catch (_: Throwable) {
                    }
                }
                val candidates = buildLocalOnlyHostCandidates(hostOverride)
                var lastErr: Throwable? = null
                for (host in candidates) {
                    try {
                        val ok = connect(host, port)
                        if (ok || isConnected) return@runCatching "$host:$port"
                    } catch (t: Throwable) {
                        lastErr = t
                    }
                }
                throw lastErr ?: IllegalStateException(
                    "Could not connect locally on port $port."
                )
            }
        }

    override suspend fun disconnectLocal() = withContext(Dispatchers.IO) {
        try {
            disconnect()
        } catch (_: Throwable) {
        }
    }

    override suspend fun runShell(command: String): Result<String> = withContext(Dispatchers.IO) {
        shellMutex.withLock {
            runCatching {
                if (!isConnected) {
                    throw IllegalStateException("Not connected to local ADB daemon")
                }
                withTimeout(SHELL_COMMAND_TIMEOUT_MS) {
                    // Frame every shell command with a random per-command EOF sentinel to avoid
                    // libadb-android 3.1.1's AdbStream mPendingClose deadlock on fast commands where
                    // adbd sends CLSE while the final WRTE chunk is still queued.
                    val sentinel = "__AOTURBO_EOF_${UUID.randomUUID().toString().replace("-", "")}__"
                    val sentinelBytes = sentinel.toByteArray(Charsets.UTF_8)
                    val wrappedCmd = "{ $command; }; printf '\\n%s\\n' '$sentinel'"
                    val stream = openStream("shell:$wrappedCmd")
                    val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                        if (cause != null) {
                            runCatching { stream.close() }
                        }
                    }
                    try {
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var tail = ByteArray(0)
                        var totalBytes = 0
                        stream.openInputStream().use { input ->
                            try {
                                while (true) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    totalBytes += read
                                    if (totalBytes > MAX_SHELL_OUTPUT_BYTES) {
                                        throw IOException("Shell output exceeded safety limit")
                                    }
                                    out.write(buf, 0, read)
                                    val combined = ByteArray(tail.size + read)
                                    System.arraycopy(tail, 0, combined, 0, tail.size)
                                    System.arraycopy(buf, 0, combined, tail.size, read)
                                    if (containsBytes(combined, sentinelBytes)) {
                                        break
                                    }
                                    val keep = minOf(combined.size, sentinelBytes.size + 4)
                                    tail = combined.copyOfRange(combined.size - keep, combined.size)
                                }
                            } catch (e: IOException) {
                                val isNormalEof = stream.isClosed ||
                                    e.message?.contains("closed", ignoreCase = true) == true
                                if (!isNormalEof) throw e
                            }
                        }
                        stripTrailingSentinel(out.toString(Charsets.UTF_8.name()), sentinel)
                    } finally {
                        cancelHandle?.dispose()
                        try {
                            stream.close()
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
        }
    }

    private fun containsBytes(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }

    private fun stripTrailingSentinel(raw: String, sentinel: String): String {
        val idx = raw.lastIndexOf(sentinel)
        if (idx < 0) return raw
        val cutAt = if (idx > 0 && raw[idx - 1] == '\n') idx - 1 else idx
        return raw.substring(0, cutAt)
    }

    /**
     * Discovers `_adb-tls-connect._tcp.` via mDNS while strictly rejecting non-`adb-` services,
     * non-local responders, and ambiguous multiple local endpoints.
     */
    private suspend fun discoverLocalConnectEndpoint(timeoutMs: Long): Pair<String, Int>? {
        val nsd = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return null
        val wifiMgr = appContext.applicationContext
            .getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = try {
            wifiMgr?.createMulticastLock("aoturbo_adb_mdns")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Throwable) {
            null
        }

        val resolveLock = Any()
        val resolveQueue = ArrayDeque<Pair<NsdServiceInfo, Boolean>>() // (info, isRetry)
        var resolveInFlight = false
        var totalResolveAttempts = 0
        var discoveryStopped = false
        val discoveredEndpoints = LinkedHashSet<Pair<String, Int>>()
        val firstFound = CompletableDeferred<Boolean>()
        val conflictFound = CompletableDeferred<Boolean>()

        fun drainNext() {
            val next = synchronized(resolveLock) {
                if (discoveryStopped || resolveInFlight || resolveQueue.isEmpty() || totalResolveAttempts >= MAX_MDNS_RESOLVE_ATTEMPTS) {
                    return
                }
                resolveInFlight = true
                totalResolveAttempts++
                resolveQueue.removeFirst()
            }
            val (serviceInfo, isRetry) = next
            try {
                @Suppress("DEPRECATION")
                nsd.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                        synchronized(resolveLock) {
                            resolveInFlight = false
                            if (!discoveryStopped &&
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
                        @Suppress("DEPRECATION")
                        val host = info.host?.hostAddress
                        val port = info.port
                        val freshLocal = LocalNetworkGuard.getAllLocalAddresses()
                        var isMultiple = false
                        var isFirst = false
                        synchronized(resolveLock) {
                            resolveInFlight = false
                            if (!discoveryStopped &&
                                isValidAdbMdnsServiceName(info.serviceName) &&
                                port in 1..65535 &&
                                LocalNetworkGuard.isLocalDeviceHost(host, freshLocal)
                            ) {
                                val safeHost = LocalNetworkGuard.canonicalConnectHost(host!!)
                                discoveredEndpoints.add(safeHost to port)
                                if (discoveredEndpoints.size == 1) {
                                    isFirst = true
                                } else if (discoveredEndpoints.size > 1) {
                                    isMultiple = true
                                }
                            }
                        }
                        if (isFirst) firstFound.complete(true)
                        if (isMultiple) conflictFound.complete(true)
                        drainNext()
                    }
                })
            } catch (_: Throwable) {
                synchronized(resolveLock) {
                    resolveInFlight = false
                }
                drainNext()
            }
        }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                firstFound.complete(false)
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!isValidAdbMdnsServiceName(serviceInfo.serviceName)) return
                val shouldDrain = synchronized(resolveLock) {
                    if (discoveryStopped || resolveQueue.size >= MAX_MDNS_RESOLVE_QUEUE || totalResolveAttempts >= MAX_MDNS_RESOLVE_ATTEMPTS) {
                        false
                    } else {
                        resolveQueue.addLast(serviceInfo to false)
                        !resolveInFlight
                    }
                }
                if (shouldDrain) drainNext()
            }
        }

        return try {
            val startMs = System.currentTimeMillis()
            nsd.discoverServices("_adb-tls-connect._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
            val gotFirst = withTimeoutOrNull(timeoutMs) { firstFound.await() } == true
            if (!gotFirst) return null

            val remainingMs = (timeoutMs - (System.currentTimeMillis() - startMs)).coerceAtLeast(0L)
            val windowMs = minOf(MDNS_CONFLICT_WINDOW_MS, remainingMs)
            if (windowMs > 0L) {
                withTimeoutOrNull(windowMs) { conflictFound.await() }
            }

            val snapshot = synchronized(resolveLock) {
                discoveredEndpoints.toList()
            }
            if (snapshot.size > 1) {
                throw IllegalStateException(
                    "Multiple local Wireless Debugging services detected. Enter the Connect Port manually."
                )
            }
            snapshot.singleOrNull()
        } catch (se: IllegalStateException) {
            throw se
        } catch (_: Throwable) {
            null
        } finally {
            synchronized(resolveLock) {
                discoveryStopped = true
                resolveQueue.clear()
            }
            try {
                nsd.stopServiceDiscovery(listener)
            } catch (_: Throwable) {
            }
            try {
                if (lock?.isHeld == true) lock.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun buildLocalOnlyHostCandidates(hostOverride: String?): List<String> {
        val localAddresses = LocalNetworkGuard.getAllLocalAddresses()
        val trimmed = hostOverride?.trim().orEmpty()
        if (trimmed.isNotEmpty()) {
            if (!LocalNetworkGuard.isLocalDeviceHost(trimmed, localAddresses)) {
                throw SecurityException(
                    "Blocked non-local host: AOTurbo only connects to this device."
                )
            }
            return listOf(LocalNetworkGuard.canonicalConnectHost(trimmed))
        }
        val list = LinkedHashSet<String>()
        LocalNetworkGuard.getPreferredLocalWifiIp()?.let { list.add(it) }
        list.add("127.0.0.1")
        return list.toList()
    }

    companion object {
        private const val SHELL_COMMAND_TIMEOUT_MS = 180_000L
        private const val MAX_SHELL_OUTPUT_BYTES = 16 * 1024 * 1024 // 16 MB safety ceiling
        private const val MAX_MDNS_RESOLVE_QUEUE = 16
        private const val MAX_MDNS_RESOLVE_ATTEMPTS = 32
        private const val MDNS_CONFLICT_WINDOW_MS = 350L

        internal fun isValidAdbMdnsServiceName(serviceName: String?): Boolean =
            !serviceName.isNullOrBlank() &&
                serviceName.startsWith("adb-") &&
                serviceName.length in 5..128
    }
}
