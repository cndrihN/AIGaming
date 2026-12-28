package com.cndrih.aigaming.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the provider API key encrypted with a key held by Android Keystore.
 * The encrypted value and nonce are kept in private app preferences; the key
 * itself is non-exportable and never written to disk as plaintext.
 */
object SecureProviderKeyStore {
    private const val PREFS = "ai_sports_provider_secret"
    private const val CIPHERTEXT = "api_key_ciphertext"
    private const val NONCE = "api_key_nonce"
    private const val KEY_ALIAS = "ai_sports_provider_api_key_v1"

    fun save(context: Context, value: String) {
        require(value.isNotBlank()) { "API key cannot be empty." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(NONCE, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    fun read(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cipherText = prefs.getString(CIPHERTEXT, null) ?: return null
        val nonce = prefs.getString(NONCE, null) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(128, Base64.decode(nonce, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(cipherText, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(CIPHERTEXT)
            .remove(NONCE)
            .apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}

/**
 * Fetches model IDs from an OpenAI-compatible GET /models endpoint.
 * Only HTTPS endpoints are accepted so API keys are not sent in clear text.
 */
object OpenAiCompatibleProviderClient {
    fun fetchModels(baseEndpoint: String, apiKey: String): List<String> {
        require(apiKey.isNotBlank()) { "API key is required." }

        val cleaned = baseEndpoint.trim().trimEnd('/')
        require(cleaned.isNotBlank()) { "Provider endpoint is required." }

        val modelsUrl = if (cleaned.endsWith("/models", ignoreCase = true)) cleaned else "$cleaned/models"
        val parsed = URL(modelsUrl)
        require(parsed.protocol.equals("https", ignoreCase = true)) {
            "Use an HTTPS endpoint so your API key is protected in transit."
        }

        val connection = (parsed.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Accept", "application/json")
            useCaches = false
        }

        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                throw IOException(detail ?: "Provider returned HTTP $code. Check the endpoint and API key.")
            }

            val root = JSONObject(body)
            val data = root.optJSONArray("data")
                ?: root.optJSONArray("models")
                ?: throw IOException("Provider response did not contain a data or models array.")

            val ids = buildList {
                for (index in 0 until data.length()) {
                    val item = data.optJSONObject(index) ?: continue
                    val id = item.optString("id").trim()
                    if (id.isNotBlank() && id != "null") add(id)
                }
            }.distinct()

            if (ids.isEmpty()) throw IOException("Provider returned no usable model IDs.")
            return ids
        } finally {
            connection.disconnect()
        }
    }
}
