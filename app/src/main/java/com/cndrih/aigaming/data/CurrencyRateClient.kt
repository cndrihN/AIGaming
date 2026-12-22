package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Fetches the latest published reference-rate snapshot. The free endpoint updates once per day. */
class CurrencyRateClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetch(baseCode: String = "PGK"): CurrencyRateSnapshot = withContext(Dispatchers.IO) {
        val normalizedBase = baseCode.trim().uppercase(Locale.US)
        require(normalizedBase.matches(Regex("[A-Z]{3}"))) { "Use a three-letter ISO 4217 currency code." }
        val url = ("https://open.er-api.com/v6/latest/" + normalizedBase).toHttpUrlOrNull()
            ?: throw IllegalArgumentException("The exchange-rate URL is invalid.")
        val request = Request.Builder().url(url).header("Accept", "application/json").get().build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Exchange-rate provider returned HTTP " + response.code + ".")
            }
            val json = runCatching { JSONObject(body) }
                .getOrElse { throw IllegalStateException("Exchange-rate provider returned invalid JSON.") }
            if (json.optString("result") != "success") {
                throw IllegalStateException("Exchange-rate provider error: " + json.optString("error-type", "unknown"))
            }
            val base = json.optString("base_code").uppercase(Locale.US)
            require(base == normalizedBase) { "Exchange-rate provider returned a different base currency." }
            val last = json.optLong("time_last_update_unix", 0L)
            val next = json.optLong("time_next_update_unix", 0L)
            val ratesObject = json.optJSONObject("rates")
                ?: throw IllegalStateException("Exchange-rate response did not contain rates.")
            val rates = buildMap {
                val keys = ratesObject.keys()
                while (keys.hasNext()) {
                    val code = keys.next().uppercase(Locale.US)
                    val value = ratesObject.optDouble(code, Double.NaN)
                    if (code.matches(Regex("[A-Z]{3}")) && value.isFinite() && value > 0.0) {
                        put(code, value)
                    }
                }
            }
            if (!rates.containsKey(normalizedBase)) {
                throw IllegalStateException("Exchange-rate response is missing the base currency.")
            }
            CurrencyRateSnapshot(
                baseCode = normalizedBase,
                rates = rates,
                lastUpdateUnixSeconds = last,
                nextUpdateUnixSeconds = next,
                retrievedAtEpochMs = System.currentTimeMillis(),
                provider = "ExchangeRate-API"
            )
        }
    }
}
