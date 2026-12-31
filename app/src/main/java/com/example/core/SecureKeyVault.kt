package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "SecureKeyVault"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "jarvis_ai_key_vault_aes256"
private const val PREFS_NAME = "jarvis_secure_vault"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_LENGTH = 128

data class StoredApiKeyMeta(
    val id: String,
    val label: String,
    val service: String,
    val maskedPreview: String,
    val isActive: Boolean
)

/**
 * Hardware/AndroidKeyStore-backed AES-256-GCM vault for optional user-supplied API keys.
 * Default Gemini inference uses keyless Firebase AI Logic with App Check attestation.
 */
class SecureKeyVault(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(payload: String): String? = runCatching {
        val parts = payload.split(":")
        if (parts.size != 2) return null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val data = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
        String(cipher.doFinal(data), Charsets.UTF_8)
    }.onFailure {
        Log.e(TAG, "Failed to decrypt key entry", it)
    }.getOrNull()

    fun saveKey(id: String, label: String, service: String, rawKey: String, setActive: Boolean = true) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return
        runCatching {
            val encrypted = encrypt(trimmed)
            val ids = getStoredIds().toMutableSet().apply { add(id) }
            val editor = prefs.edit()
                .putStringSet("key_ids", ids)
                .putString("enc_$id", encrypted)
                .putString("label_$id", label.trim().ifEmpty { service })
                .putString("service_$id", service)
                .putString("mask_$id", maskKey(trimmed))
            if (setActive) {
                editor.putString("active_$service", id)
            }
            editor.apply()
        }.onFailure {
            Log.e(TAG, "Failed to save encrypted key", it)
        }
    }

    fun getDecryptedKey(id: String): String? {
        val encrypted = prefs.getString("enc_$id", null) ?: return null
        return decrypt(encrypted)
    }

    fun getActiveKeyForService(service: String): String? {
        val activeId = prefs.getString("active_$service", null) ?: return null
        return getDecryptedKey(activeId)
    }

    fun setActiveKey(service: String, id: String?) {
        val editor = prefs.edit()
        if (id == null) {
            editor.remove("active_$service")
        } else {
            editor.putString("active_$service", id)
        }
        editor.apply()
    }

    fun removeKey(id: String) {
        val ids = getStoredIds().toMutableSet().apply { remove(id) }
        val service = prefs.getString("service_$id", null)
        val editor = prefs.edit()
            .putStringSet("key_ids", ids)
            .remove("enc_$id")
            .remove("label_$id")
            .remove("service_$id")
            .remove("mask_$id")
        if (service != null && prefs.getString("active_$service", null) == id) {
            editor.remove("active_$service")
        }
        editor.apply()
    }

    fun listKeys(): List<StoredApiKeyMeta> {
        return getStoredIds().mapNotNull { id ->
            val service = prefs.getString("service_$id", null) ?: return@mapNotNull null
            val label = prefs.getString("label_$id", service) ?: service
            val mask = prefs.getString("mask_$id", "••••") ?: "••••"
            val isActive = prefs.getString("active_$service", null) == id
            StoredApiKeyMeta(
                id = id,
                label = label,
                service = service,
                maskedPreview = mask,
                isActive = isActive
            )
        }.sortedBy { it.service + it.label }
    }

    private fun getStoredIds(): Set<String> = prefs.getStringSet("key_ids", emptySet()).orEmpty()

    companion object {
        fun maskKey(raw: String): String {
            if (raw.length <= 8) return "••••••••"
            return "${raw.take(4)}••••••${raw.takeLast(4)}"
        }
    }
}
