package com.aoturbo.app.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileOutputStream
import java.security.InvalidKeyException
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive local key material at rest using a hardware-backed Android Keystore
 * AES-256-GCM key. Binary format: [12-byte GCM IV || ciphertext + 128-bit auth tag].
 */
object KeystoreVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "aoturbo_adb_key_wrapper_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    @Synchronized
    fun encryptToFile(file: File, plaintext: ByteArray) {
        val cipher = initEncryptCipherWithRecovery()
        val iv = cipher.iv
        require(iv.size == IV_BYTES) { "Unexpected GCM IV length: ${iv.size}" }
        val ciphertext = cipher.doFinal(plaintext)

        val blob = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, blob, 0, iv.size)
        System.arraycopy(ciphertext, 0, blob, iv.size, ciphertext.size)

        // Atomic write via sibling temp file to avoid corrupting credentials on mid-write crash
        val tempFile = File(file.parentFile, "${file.name}.tmp")
        try {
            FileOutputStream(tempFile).use { fos ->
                fos.write(blob)
                fos.fd.sync()
            }
            hardenFilePermissions(tempFile)
            if (!tempFile.renameTo(file)) {
                file.writeBytes(blob)
                tempFile.delete()
            }
            hardenFilePermissions(file)
        } finally {
            blob.fill(0)
            if (tempFile.exists()) tempFile.delete()
        }
    }

    @Synchronized
    fun decryptFromFile(file: File): ByteArray {
        val blob = file.readBytes()
        require(blob.size > IV_BYTES + 16) { "Encrypted key blob is truncated" }
        val iv = blob.copyOfRange(0, IV_BYTES)
        val ciphertext = blob.copyOfRange(IV_BYTES, blob.size)

        val key = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun hardenFilePermissions(file: File) {
        try {
            file.setReadable(false, false)
            file.setWritable(false, false)
            file.setExecutable(false, false)
            file.setReadable(true, true)
            file.setWritable(true, true)
        } catch (_: Throwable) {
            // App-private filesDir already enforces UID isolation
        }
    }

    fun secureDelete(file: File) {
        if (!file.exists()) return
        try {
            val len = file.length().toInt().coerceIn(0, 65_536)
            if (len > 0) {
                file.writeBytes(ByteArray(len))
            }
        } catch (_: Throwable) {
        } finally {
            file.delete()
        }
    }

    /**
     * Recovers automatically if the Android Keystore entry was permanently invalidated
     * (e.g. after an OEM firmware upgrade or credential storage reset) by rotating the wrapper key.
     */
    private fun initEncryptCipherWithRecovery(): Cipher {
        return try {
            val key = getOrCreateMasterKey()
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, key)
            }
        } catch (e: Exception) {
            if (e is InvalidKeyException || e is KeyStoreException || e is UnrecoverableKeyException) {
                deleteMasterKeySilently()
                val freshKey = getOrCreateMasterKey()
                Cipher.getInstance(TRANSFORMATION).apply {
                    init(Cipher.ENCRYPT_MODE, freshKey)
                }
            } else {
                throw e
            }
        }
    }

    private fun deleteMasterKeySilently() {
        try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(MASTER_KEY_ALIAS)) {
                ks.deleteEntry(MASTER_KEY_ALIAS)
            }
        } catch (_: Throwable) {
        }
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(MASTER_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }
}
