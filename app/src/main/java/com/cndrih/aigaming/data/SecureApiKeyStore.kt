package com.cndrih.aigaming.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts API credentials with independent non-exportable Android Keystore AES-GCM keys. */
class SecureApiKeyStore(context: Context) {
    private val preferences = context.getSharedPreferences("secure_provider_secrets", Context.MODE_PRIVATE)

    fun save(apiKey: String, slot: String = DEFAULT_SLOT) {
        require(apiKey.isNotBlank()) { "API key cannot be blank" }
        validateSlot(slot)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(slot))
        val encrypted = cipher.doFinal(apiKey.toByteArray(Charsets.UTF_8))
        preferences.edit()
            .putString(preferenceKey(KEY_IV, slot), Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(preferenceKey(KEY_CIPHERTEXT, slot), Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun read(slot: String = DEFAULT_SLOT): String? {
        validateSlot(slot)
        val iv = preferences.getString(preferenceKey(KEY_IV, slot), null) ?: return null
        val ciphertext = preferences.getString(preferenceKey(KEY_CIPHERTEXT, slot), null) ?: return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateKey(slot),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
        )
        return String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
    }

    fun clear(slot: String = DEFAULT_SLOT) {
        validateSlot(slot)
        preferences.edit()
            .remove(preferenceKey(KEY_IV, slot))
            .remove(preferenceKey(KEY_CIPHERTEXT, slot))
            .apply()
        if (slot != DEFAULT_SLOT) {
            KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }.deleteEntry(keyAlias(slot))
        }
    }

    private fun getOrCreateKey(slot: String): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(keyAlias(slot), null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias(slot),
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun keyAlias(slot: String): String =
        if (slot == DEFAULT_SLOT) KEY_ALIAS else KEY_ALIAS + "_" + slotDigest(slot)

    private fun preferenceKey(prefix: String, slot: String): String =
        if (slot == DEFAULT_SLOT) prefix else prefix + "_" + slotDigest(slot)

    private fun slotDigest(slot: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(slot.toByteArray(Charsets.UTF_8))
            .take(12)
            .joinToString("") { "%02x".format(it) }

    private fun validateSlot(slot: String) {
        require(slot.matches(Regex("[A-Za-z0-9._-]{1,80}"))) { "Credential slot is invalid." }
    }

    private companion object {
        const val DEFAULT_SLOT = "default"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "aigaming_provider_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_IV = "provider_key_iv"
        const val KEY_CIPHERTEXT = "provider_key_ciphertext"
    }
}
