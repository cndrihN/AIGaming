package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Adapter for The Odds API v4. The API key is sent in a header and is never added to URLs.
 * Only documented event, bookmaker and market fields are consumed.
 */
class OddsApiClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchSports(apiKey: String): List<OddsApiSport> = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "The Odds API key is required." }
        val url = "$BASE_URL/v4/sports".toHttpUrlOrNull()
            ?: throw IllegalStateException("The Odds API URL is invalid.")
        val payload = execute(url.toString(), apiKey)
        val array = parseArray(payload)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val key = item.optString("key").trim()
            val title = item.optString("title").trim()
            if (key.isBlank() || title.isBlank()) return@mapNotNull null
            OddsApiSport(
                key = key,
                title = title,
                group = item.optString("group").trim(),
                active = item.optBoolean("active", false)
            )
        }
    }

    suspend fun fetchEventOdds(
        apiKey: String,
        sportKey: String,
        regions: String = "au,eu",
        markets: String = "h2h"
    ): OddsApiSnapshot = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "The Odds API key is required." }
        require(sportKey.matches(Regex("[A-Za-z0-9._-]{1,100}"))) { "Sport key is invalid." }
        require(regions.split(',').all { it.trim().matches(Regex("[a-z0-9]{2,8}")) }) {
            "Use comma-separated bookmaker region codes, for example au,eu."
        }
        require(markets.split(',').all { it.trim().matches(Regex("[a-z0-9_]{2,40}")) }) {
            "Market key is invalid."
        }

        val url = ("$BASE_URL/v4/sports/$sportKey/odds").toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("regions", regions.trim())
            ?.addQueryParameter("markets", markets.trim())
            ?.addQueryParameter("oddsFormat", "decimal")
            ?.addQueryParameter("dateFormat", "iso")
            ?.build()
            ?: throw IllegalStateException("The Odds API URL is invalid.")

        val retrievedAt = System.currentTimeMillis()
        val array = parseArray(execute(url.toString(), apiKey))
        val events = (0 until array.length()).mapNotNull { index ->
            parseEvent(array.optJSONObject(index))
        }
        OddsApiSnapshot(retrievedAtEpochMs = retrievedAt, events = events)
    }

    private fun execute(url: String, apiKey: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("x-api-key", apiKey)
            .get()
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching {
                    JSONObject(body).optString("message").takeIf { it.isNotBlank() }
                }.getOrNull()
                throw IllegalStateException(
                    "Odds provider returned HTTP ${response.code}: ${detail?.take(180) ?: "Request failed"}"
                )
            }
            return body
        }
    }

    private fun parseArray(payload: String): JSONArray =
        runCatching { JSONArray(payload) }
            .getOrElse { throw IllegalStateException("Odds provider returned invalid JSON.") }

    private fun parseEvent(json: JSONObject?): OddsApiEvent? {
        if (json == null) return null
        val id = json.optString("id").trim()
        val sportKey = json.optString("sport_key").trim()
        val sportTitle = json.optString("sport_title").trim()
        val homeTeam = json.optString("home_team").trim()
        val awayTeam = json.optString("away_team").trim()
        val commenceTime = parseTimestamp(json.optString("commence_time"))
        if (id.isBlank() || sportKey.isBlank() || homeTeam.isBlank() ||
            awayTeam.isBlank() || commenceTime == null
        ) return null

        val bookmakerArray = json.optJSONArray("bookmakers") ?: JSONArray()
        val bookmakers = (0 until bookmakerArray.length()).mapNotNull { bookIndex ->
            val bookmakerJson = bookmakerArray.optJSONObject(bookIndex) ?: return@mapNotNull null
            val key = bookmakerJson.optString("key").trim()
            val title = bookmakerJson.optString("title").trim()
            if (key.isBlank() || title.isBlank()) return@mapNotNull null

            val marketArray = bookmakerJson.optJSONArray("markets") ?: JSONArray()
            val markets = (0 until marketArray.length()).mapNotNull { marketIndex ->
                val marketJson = marketArray.optJSONObject(marketIndex) ?: return@mapNotNull null
                val marketKey = marketJson.optString("key").trim()
                if (marketKey.isBlank()) return@mapNotNull null
                val outcomesArray = marketJson.optJSONArray("outcomes") ?: JSONArray()
                val outcomes = (0 until outcomesArray.length()).mapNotNull { outcomeIndex ->
                    val outcomeJson = outcomesArray.optJSONObject(outcomeIndex) ?: return@mapNotNull null
                    val name = outcomeJson.optString("name").trim()
                    val price = outcomeJson.optDouble("price", Double.NaN)
                    if (name.isBlank() || !price.isFinite() || price <= 1.0) return@mapNotNull null
                    OddsApiOutcomeQuote(name = name, decimalOdds = price)
                }
                if (outcomes.isEmpty()) null else OddsApiMarket(marketKey, outcomes)
            }
            OddsApiBookmaker(
                key = key,
                title = title,
                lastUpdateEpochMs = parseTimestamp(bookmakerJson.optString("last_update")),
                markets = markets
            )
        }

        return OddsApiEvent(
            id = id,
            sportKey = sportKey,
            sportTitle = sportTitle,
            commenceTimeEpochMs = commenceTime,
            homeTeam = homeTeam,
            awayTeam = awayTeam,
            bookmakers = bookmakers
        )
    }

    private fun parseTimestamp(value: String?): Long? {
        if (value.isNullOrBlank() || value == "null") return null
        return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
            ?: value.toLongOrNull()
    }

    private companion object {
        const val BASE_URL = "https://api.the-odds-api.com"
    }
}
