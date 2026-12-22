package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiProviderConfig(
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val apiKeyHeader: String = "Authorization",
    val apiKeyPrefix: String = "Bearer "
)

data class AiChatResult(
    val text: String,
    val model: String?,
    val usagePromptTokens: Int?,
    val usageCompletionTokens: Int?
)

/** Minimal OpenAI Chat Completions client. Never logs request headers or credential values. */
class OpenAiCompatibleClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    suspend fun complete(config: AiProviderConfig, systemPrompt: String, userPrompt: String): AiChatResult =
        withContext(Dispatchers.IO) {
            require(config.apiKey.isNotBlank()) { "Configure an API key first." }
            require(config.model.isNotBlank()) { "Model ID is required." }
            require(config.apiKeyHeader.matches(Regex("[A-Za-z0-9-]{1,64}"))) { "API key header is invalid." }
            require(!config.apiKeyPrefix.contains('\n') && !config.apiKeyPrefix.contains('\r')) { "API key prefix is invalid." }
            val base = config.baseUrl.trim().trimEnd('/')
            val endpoint = base.toHttpUrlOrNull()
            require(endpoint != null && (
                endpoint.scheme == "https" || (endpoint.scheme == "http" && endpoint.host == "10.0.2.2")
            )) {
                "AI endpoints must use HTTPS. Only the exact Android emulator host 10.0.2.2 is allowed over HTTP."
            }
            val messages = JSONArray()
                .put(JSONObject().put("role", "system").put("content", systemPrompt))
                .put(JSONObject().put("role", "user").put("content", userPrompt))
            val payload = JSONObject()
                .put("model", config.model)
                .put("messages", messages)
                .put("temperature", 0.2)
                .put("max_tokens", 300)
            val request = Request.Builder()
                .url("$base/chat/completions")
                .header(config.apiKeyHeader, config.apiKeyPrefix + config.apiKey)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                    throw IllegalStateException("AI provider returned HTTP ${response.code}: ${message ?: "Request failed"}")
                }
                val json = JSONObject(body)
                val choice = json.optJSONArray("choices")?.optJSONObject(0)
                    ?: throw IllegalStateException("Provider response did not contain a completion.")
                val content = choice.optJSONObject("message")?.optString("content").orEmpty()
                if (content.isBlank()) throw IllegalStateException("Provider returned an empty completion.")
                val usage = json.optJSONObject("usage")
                AiChatResult(
                    text = content,
                    model = json.optString("model").takeIf { it.isNotBlank() },
                    usagePromptTokens = usage?.takeIf { it.has("prompt_tokens") }?.optInt("prompt_tokens"),
                    usageCompletionTokens = usage?.takeIf { it.has("completion_tokens") }?.optInt("completion_tokens")
                )
            }
        }
}
