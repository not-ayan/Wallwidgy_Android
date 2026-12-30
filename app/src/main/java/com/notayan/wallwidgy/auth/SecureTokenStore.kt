package com.notayan.wallwidgy.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal interface AuthTokenStorage {
    fun loadSession(): PersistedAuthSession?
    fun saveSession(session: PersistedAuthSession)
    fun clearSession()
    fun loadPendingPkce(): PendingPkceAuth?
    fun savePendingPkce(pending: PendingPkceAuth)
    fun clearPendingPkce()
}

/**
 * Hardware-backed Android Keystore (AES-256-GCM) encrypted storage for OAuth tokens and PKCE state.
 */
internal class KeystoreAuthTokenStore(context: Context) : AuthTokenStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun loadSession(): PersistedAuthSession? {
        val raw = prefs.getString(KEY_SESSION, null) ?: return null
        val decrypted = decryptString(raw) ?: run {
            prefs.edit().remove(KEY_SESSION).apply()
            return null
        }
        return runCatching {
            json.decodeFromString(PersistedAuthSession.serializer(), decrypted)
        }.getOrNull()
    }

    override fun saveSession(session: PersistedAuthSession) {
        val serialized = json.encodeToString(PersistedAuthSession.serializer(), session)
        val encrypted = encryptString(serialized)
        if (encrypted != null) {
            prefs.edit().putString(KEY_SESSION, encrypted).commit()
        }
    }

    override fun clearSession() {
        prefs.edit().remove(KEY_SESSION).commit()
    }

    override fun loadPendingPkce(): PendingPkceAuth? {
        val raw = prefs.getString(KEY_PENDING_PKCE, null) ?: return null
        val decrypted = decryptString(raw) ?: run {
            prefs.edit().remove(KEY_PENDING_PKCE).apply()
            return null
        }
        return runCatching {
            json.decodeFromString(PendingPkceAuth.serializer(), decrypted)
        }.getOrNull()
    }

    override fun savePendingPkce(pending: PendingPkceAuth) {
        val serialized = json.encodeToString(PendingPkceAuth.serializer(), pending)
        val encrypted = encryptString(serialized)
        if (encrypted != null) {
            prefs.edit().putString(KEY_PENDING_PKCE, encrypted).commit()
        }
    }

    override fun clearPendingPkce() {
        prefs.edit().remove(KEY_PENDING_PKCE).commit()
    }

    fun loadGeminiApiKey(): String {
        val raw = prefs.getString(KEY_GEMINI_API_KEY, null) ?: return ""
        return decryptString(raw).orEmpty()
    }

    fun saveGeminiApiKey(key: String) {
        val cleaned = key.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_GEMINI_API_KEY).commit()
        } else {
            val encrypted = encryptString(cleaned)
            if (encrypted != null) {
                prefs.edit().putString(KEY_GEMINI_API_KEY, encrypted).commit()
            }
        }
    }

    @Synchronized
    private fun recreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            runCatching { keyStore.deleteEntry(KEY_ALIAS) }
        }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return recreateKey()
    }

    private fun encryptWithKey(key: SecretKey, plaintext: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun encryptString(plaintext: String): String? =
        runCatching { encryptWithKey(getOrCreateKey(), plaintext) }
            .recoverCatching {
                // Recover once if the Android Keystore key was permanently invalidated after lock-screen changes.
                encryptWithKey(recreateKey(), plaintext)
            }
            .getOrNull()

    private fun decryptString(encoded: String): String? = runCatching {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size < 16) return@runCatching null
        val ivLen = combined[0].toInt() and 0xFF
        if (ivLen !in 12..16 || combined.size <= 1 + ivLen) return@runCatching null
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherBytes)
        String(plainBytes, Charsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "wallwidgy_auth_aes_v1"
        private const val PREFS_NAME = "wallwidgy_auth_keystore"
        private const val KEY_SESSION = "enc_session"
        private const val KEY_PENDING_PKCE = "enc_pending_pkce"
        private const val KEY_GEMINI_API_KEY = "enc_gemini_api_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
