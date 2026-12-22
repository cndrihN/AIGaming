package com.cndrih.aigaming.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class StoredAiCurrencyRate(
    val fromCode: String,
    val toCode: String,
    val targetPerUnit: Double,
    val rateDate: String?,
    val retrievedAtEpochMs: Long,
    val sourceUrls: List<String>,
    val caveat: String
)

class AiCurrencyRateStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ai_currency_rates", Context.MODE_PRIVATE)

    @Synchronized
    fun save(quote: AiCurrencyQuote) {
        require(quote.targetPerUnit.isFinite() && quote.targetPerUnit > 0.0)
        val values = JSONObject(prefs.getString(KEY, "{}") ?: "{}")
        val row = JSONObject()
            .put("from", quote.fromCode)
            .put("to", quote.toCode)
            .put("rate", quote.targetPerUnit)
            .put("date", quote.rateDate)
            .put("retrievedAt", quote.retrievedAtEpochMs)
            .put("sources", JSONArray(quote.sources.map { it.url }))
            .put("caveat", quote.caveat)
        values.put(pairKey(quote.fromCode, quote.toCode), row)
        prefs.edit().putString(KEY, values.toString()).apply()
    }

    fun latest(fromCode: String, toCode: String): StoredAiCurrencyRate? {
        val from = fromCode.uppercase()
        val to = toCode.uppercase()
        val values = runCatching { JSONObject(prefs.getString(KEY, "{}") ?: "{}") }.getOrNull() ?: return null
        val direct = values.optJSONObject(pairKey(from, to))
        if (direct != null) return decode(direct)
        val inverse = values.optJSONObject(pairKey(to, from)) ?: return null
        val decoded = decode(inverse) ?: return null
        if (decoded.targetPerUnit <= 0.0) return null
        return decoded.copy(fromCode = from, toCode = to, targetPerUnit = 1.0 / decoded.targetPerUnit)
    }

    private fun decode(row: JSONObject): StoredAiCurrencyRate? = runCatching {
        val from = row.getString("from")
        val to = row.getString("to")
        val rate = row.getDouble("rate")
        require(from.matches(Regex("[A-Z]{3}")) && to.matches(Regex("[A-Z]{3}")))
        require(rate.isFinite() && rate > 0.0)
        val sources = row.optJSONArray("sources") ?: JSONArray()
        StoredAiCurrencyRate(
            fromCode = from,
            toCode = to,
            targetPerUnit = rate,
            rateDate = row.optString("date").takeIf { it.isNotBlank() && it != "null" },
            retrievedAtEpochMs = row.getLong("retrievedAt"),
            sourceUrls = (0 until sources.length()).mapNotNull { sources.optString(it).takeIf { url -> url.startsWith("https://") } },
            caveat = row.optString("caveat")
        )
    }.getOrNull()

    private fun pairKey(from: String, to: String) = from + "_" + to

    private companion object {
        const val KEY = "ai_researched_pair_rates"
    }
}
