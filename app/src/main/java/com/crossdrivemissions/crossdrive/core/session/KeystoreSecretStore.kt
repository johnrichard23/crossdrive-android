package com.crossdrivemissions.crossdrive.core.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android Keystore AES/GCM/NoPadding secret store written under context.noBackupFilesDir.
 * Never falls back to unencrypted storage and never logs stored values (Constitution §7).
 */
class KeystoreSecretStore(
    appContext: Context,
    private val dispatchers: DispatcherProvider,
    private val json: Json = Json,
) : SecretStore {
    private val mutex = Mutex()
    private val storeFile = File(appContext.noBackupFilesDir, STORE_FILE_NAME)

    override suspend fun get(key: String): String? =
        withContext(dispatchers.io) {
            mutex.withLock {
                readAllLocked()[key]
            }
        }

    override suspend fun put(
        key: String,
        value: String,
    ) {
        withContext(dispatchers.io) {
            mutex.withLock {
                val updated = readAllLocked().toMutableMap()
                updated[key] = value
                writeAllLocked(updated)
            }
        }
    }

    override suspend fun remove(key: String) {
        withContext(dispatchers.io) {
            mutex.withLock {
                val updated = readAllLocked().toMutableMap()
                if (updated.remove(key) != null) {
                    if (updated.isEmpty()) {
                        storeFile.delete()
                    } else {
                        writeAllLocked(updated)
                    }
                }
            }
        }
    }

    override suspend fun clear() {
        withContext(dispatchers.io) {
            mutex.withLock {
                if (storeFile.exists()) {
                    storeFile.delete()
                }
            }
        }
    }

    private fun readAllLocked(): Map<String, String> =
        if (!storeFile.exists()) {
            emptyMap()
        } else {
            runCatching {
                val bytes = storeFile.readBytes()
                if (bytes.size <= GCM_IV_BYTES) {
                    emptyMap()
                } else {
                    val iv = bytes.copyOfRange(0, GCM_IV_BYTES)
                    val encrypted = bytes.copyOfRange(GCM_IV_BYTES, bytes.size)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(
                        Cipher.DECRYPT_MODE,
                        getOrCreateKey(),
                        GCMParameterSpec(GCM_TAG_BITS, iv),
                    )
                    val plain = cipher.doFinal(encrypted).decodeToString()
                    json.decodeFromString<Map<String, String>>(plain)
                }
            }.getOrElse {
                AppLog.warn(domain = "secret_store", code = "decrypt_reset")
                storeFile.delete()
                emptyMap()
            }
        }

    private fun writeAllLocked(values: Map<String, String>) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val payload = json.encodeToString(values).encodeToByteArray()
        val encrypted = cipher.doFinal(payload)
        val parent = storeFile.parentFile
        parent?.mkdirs()
        val tempFile = File(parent, "$STORE_FILE_NAME.tmp")
        var moved = false
        try {
            FileOutputStream(tempFile).use { stream ->
                stream.write(iv)
                stream.write(encrypted)
                stream.fd.sync()
            }
            try {
                Files.move(
                    tempFile.toPath(),
                    storeFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(
                    tempFile.toPath(),
                    storeFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }
            moved = true
        } finally {
            if (!moved) {
                tempFile.delete()
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec =
            KeyGenParameterSpec
                .Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "crossdrive_session_key"
        const val STORE_FILE_NAME = "cd_secrets.bin"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE_BITS = 256
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}
