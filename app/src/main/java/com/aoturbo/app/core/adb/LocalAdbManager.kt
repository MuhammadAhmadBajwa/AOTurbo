package com.aoturbo.app.core.adb

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Security
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date

/**
 * Direct local Android 11+ Wireless Debugging manager powered by libadb-android.
 * Persists its own RSA-2048 keypair and X.509 certificate in app-private storage so
 * the user pairs once without requiring root or external broker apps.
 */
class LocalAdbManager(
    private val appContext: Context
) : AbsAdbConnectionManager(), AdbClient {

    private val shellMutex = Mutex()
    private val privateKeyFile = File(appContext.filesDir, "aoturbo_adb_private.pk8")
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
        if (privateKeyFile.exists() && certFile.exists()) {
            try {
                val keySpec = PKCS8EncodedKeySpec(privateKeyFile.readBytes())
                val privateKey = KeyFactory.getInstance("RSA").generatePrivate(keySpec)
                val cert = CertificateFactory.getInstance("X.509")
                    .generateCertificate(ByteArrayInputStream(certFile.readBytes()))
                return privateKey to cert
            } catch (_: Throwable) {
                privateKeyFile.delete()
                certFile.delete()
            }
        }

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

        privateKeyFile.writeBytes(keyPair.private.encoded)
        certFile.writeBytes(cert.encoded)

        return keyPair.private to cert
    }

    override fun getLocalWifiIp(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            var fallback: String? = null
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                for (addr in ni.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ni.name.startsWith("wlan", ignoreCase = true)) return ip
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback
        } catch (_: Throwable) {
            null
        }
    }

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
            val candidates = buildHostCandidates(hostOverride)
            var lastErr: Throwable? = null
            for (host in candidates) {
                try {
                    if (pair(host, port, cleanCode)) return@runCatching
                } catch (t: Throwable) {
                    lastErr = t
                }
            }
            throw lastErr ?: IllegalStateException(
                "Pairing failed on ${candidates.joinToString()}:$port"
            )
        }
    }

    override suspend fun autoConnectLocal(timeoutMs: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (isConnected) return@runCatching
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
                try {
                    val ok = autoConnect(appContext, timeoutMs)
                    if (!ok && !isConnected) {
                        val ipHint = getLocalWifiIp() ?: "127.0.0.1"
                        throw IllegalStateException(
                            "mDNS auto-discover timed out. Enter the Connect Port from Wireless Debugging (IP: $ipHint)."
                        )
                    }
                } finally {
                    try {
                        if (lock?.isHeld == true) lock.release()
                    } catch (_: Throwable) {
                    }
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
                val candidates = buildHostCandidates(hostOverride)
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
                    "Could not connect to ${candidates.joinToString()} on port $port."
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
                val stream = openStream("shell:$command")
                try {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    stream.openInputStream().use { input ->
                        try {
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                out.write(buf, 0, read)
                            }
                        } catch (e: IOException) {
                            // libadb-android throws IOException("Stream closed") on normal EOF (CLSE)
                            val isNormalEof = stream.isClosed ||
                                e.message?.contains("closed", ignoreCase = true) == true
                            if (!isNormalEof) throw e
                        }
                    }
                    out.toString(Charsets.UTF_8.name())
                } finally {
                    try {
                        stream.close()
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }

    private fun buildHostCandidates(hostOverride: String?): List<String> {
        val list = LinkedHashSet<String>()
        hostOverride?.trim()?.takeIf { it.isNotEmpty() }?.let { list.add(it) }
        getLocalWifiIp()?.let { list.add(it) }
        list.add("127.0.0.1")
        return list.toList()
    }
}
