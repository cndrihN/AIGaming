package com.cndrih.aigaming.data

import android.content.Context
import org.json.JSONObject

/** Local cache for the most recently fetched reference rates. The API's own date remains authoritative. */
class CurrencyRateCacheStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("currency_rate_cache", Context.MODE_PRIVATE)

    @Synchronized
    fun save(snapshot: CurrencyRateSnapshot) {
        val rates = JSONObject()
        snapshot.rates.forEach { (code, value) -> rates.put(code, value) }
        val json = JSONObject()
            .put("baseCode", snapshot.baseCode)
            .put("rates", rates)
            .put("lastUpdate", snapshot.lastUpdateUnixSeconds)
            .put("nextUpdate", snapshot.nextUpdateUnixSeconds)
            .put("retrievedAt", snapshot.retrievedAtEpochMs)
            .put("provider", snapshot.provider)
        preferences.edit().putString(KEY_SNAPSHOT, json.toString()).apply()
    }

    fun latest(baseCode: String = "PGK"): CurrencyRateSnapshot? {
        val payload = preferences.getString(KEY_SNAPSHOT, null) ?: return null
        return runCatching {
            val json = JSONObject(payload)
            val base = json.getString("baseCode")
            if (!base.equals(baseCode, ignoreCase = true)) return null
            val rateJson = json.getJSONObject("rates")
            val rates = buildMap {
                val keys = rateJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = rateJson.optDouble(key, Double.NaN)
                    if (value.isFinite() && value > 0.0) put(key, value)
                }
            }
            CurrencyRateSnapshot(
                baseCode = base,
                rates = rates,
                lastUpdateUnixSeconds = json.getLong("lastUpdate"),
                nextUpdateUnixSeconds = json.getLong("nextUpdate"),
                retrievedAtEpochMs = json.getLong("retrievedAt"),
                provider = json.optString("provider", "ExchangeRate-API")
            )
        }.getOrNull()
    }

    private companion object {
        const val KEY_SNAPSHOT = "latest_pgk_reference_rates"
    }
}
