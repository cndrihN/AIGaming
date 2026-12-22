package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Optional currencyapi.com adapter. The plan's publication cadence is represented explicitly;
 * the timestamp in the response remains authoritative. A requested cadence is not a guarantee.
 */
class CurrencyApiRateClient(
    private val baseUrl: String = "https://api.currencyapi.com",
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetch(
        apiKey: String,
        baseCode: String = "PGK",
        expectedRefreshSeconds: Long = 3_600L
    ): CurrencyRateSnapshot = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "currencyapi API key is required." }
        require(expectedRefreshSeconds in setOf(60L, 900L, 3_600L)) {
            "Choose the configured provider cadence: 60, 900 or 3,600 seconds."
        }
        val base = baseCode.trim().uppercase(Locale.US)
        require(base.matches(Regex("[A-Z]{3}"))) { "Use a three-letter ISO 4217 currency code." }
        val endpoint = baseUrl.trim().trimEnd('/').toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Currency API endpoint URL is invalid.")
        require(endpoint.isHttps) { "Currency API endpoint must use HTTPS." }
        val url = endpoint.newBuilder()
            .addPathSegments("v3/latest")
            .addQueryParameter("base_currency", base)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("apikey", apiKey)
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("currencyapi returned HTTP ${response.code}.")
            }
            val root = runCatching { JSONObject(body) }
                .getOrElse { throw IllegalStateException("currencyapi returned invalid JSON.") }
            val data = root.optJSONObject("data")
                ?: throw IllegalStateException("currencyapi response did not contain rates.")
            val rates = buildMap {
                val keys = data.keys()
                while (keys.hasNext()) {
                    val code = keys.next().uppercase(Locale.US)
                    val value = data.optJSONObject(code)?.optDouble("value", Double.NaN) ?: Double.NaN
                    if (code.matches(Regex("[A-Z]{3}")) && value.isFinite() && value > 0.0) put(code, value)
                }
            }
            require(rates.containsKey(base)) { "currencyapi response is missing the requested base currency." }
            val retrievedAt = System.currentTimeMillis()
            val updatedAt = root.optJSONObject("meta")?.optString("last_updated_at").orEmpty()
                .let { runCatching { Instant.parse(it).epochSecond }.getOrNull() }
                ?: retrievedAt / 1_000L
            CurrencyRateSnapshot(
                baseCode = base,
                rates = rates,
                lastUpdateUnixSeconds = updatedAt,
                nextUpdateUnixSeconds = updatedAt + expectedRefreshSeconds,
                retrievedAtEpochMs = retrievedAt,
                provider = "currencyapi.com"
            )
        }
    }
}
