package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Reads model IDs exposed by an OpenAI-compatible /models endpoint.
 * API credentials are used only in the Authorization header and are never logged.
 */
class AiModelCatalogClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .build()
) {
    suspend fun listModels(
        baseUrl: String,
        apiKey: String,
        apiKeyHeader: String = "Authorization",
        apiKeyPrefix: String = "Bearer "
    ): List<String> = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Enter an API key before loading models." }
        require(apiKeyHeader.matches(Regex("[A-Za-z0-9-]{1,64}"))) { "API key header is invalid." }
        require(!apiKeyPrefix.contains('\n') && !apiKeyPrefix.contains('\r')) { "API key prefix is invalid." }

        val base = normalizeBaseUrl(baseUrl)
        val request = Request.Builder()
            .url("$base/models")
            .header(apiKeyHeader, apiKeyPrefix + apiKey)
            .header("Accept", "application/json")
            .get()
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() }
                throw IllegalStateException(
                    "Model list request failed (HTTP ${response.code}): ${detail ?: "Check the endpoint and API key."}"
                )
            }

            val root = JSONObject(body)
            val data = root.optJSONArray("data") ?: root.optJSONArray("models")
                ?: throw IllegalStateException("The endpoint response did not contain a model list.")
            val models = (0 until data.length()).mapNotNull { index ->
                val item = data.optJSONObject(index) ?: return@mapNotNull null
                item.optString("id").trim().takeIf { it.isNotBlank() }
            }.distinct()

            if (models.isEmpty()) {
                throw IllegalStateException("The endpoint returned no model IDs.")
            }
            models
        }
    }

    fun normalizeBaseUrl(value: String): String {
        val base = value.trim().trimEnd('/')
            .removeSuffix("/chat/completions")
            .removeSuffix("/models")
            .trimEnd('/')
        val parsed = base.toHttpUrlOrNull()
        require(parsed != null && (
            parsed.scheme == "https" || (parsed.scheme == "http" && parsed.host == "10.0.2.2")
        )) {
            "AI endpoints must use HTTPS. Only the exact Android emulator host 10.0.2.2 is allowed over HTTP."
        }
        return base
    }

    /**
     * Automatic mode picks a text/chat-capable-looking model from the endpoint's
     * returned catalogue. It deliberately avoids embedding, audio, image and
     * moderation-only model IDs.
     */
    fun selectAutomaticModel(models: List<String>): String? {
        val excluded = listOf(
            "embedding", "whisper", "tts", "transcription", "audio",
            "image", "moderation", "rerank", "realtime", "video"
        )
        val chatCandidates = models.filter { id ->
            excluded.none { token -> id.contains(token, ignoreCase = true) }
        }
        return chatCandidates.firstOrNull { it.contains("gpt", ignoreCase = true) }
            ?: chatCandidates.firstOrNull { it.contains("chat", ignoreCase = true) }
            ?: chatCandidates.firstOrNull()
            ?: models.firstOrNull()
    }

    companion object {
        const val AUTOMATIC_MODEL_ID = "auto"
    }
}
