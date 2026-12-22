package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit

/**
 * Adapter for sports-data APIs that return AIGaming's documented normalized JSON schema.
 * Provider-specific APIs should be mapped to this schema by an adapter before being used here.
 */
class NormalizedSportsDataClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(40, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchFixtures(
        profile: SportsProviderProfile,
        apiKey: String? = null,
        sport: String? = null
    ): SportsFeedSnapshot = withContext(Dispatchers.IO) {
        val endpoint = (profile.baseUrl.trimEnd('/') + profile.fixturesPath).toHttpUrlOrNull()
            ?: throw IllegalArgumentException("The sports provider URL is invalid.")
        val url = endpoint.newBuilder().apply {
            if (!sport.isNullOrBlank()) addQueryParameter("sport", sport.trim())
        }.build()

        val requestBuilder = Request.Builder().url(url).get().header("Accept", "application/json")
        if (!apiKey.isNullOrBlank()) {
            requestBuilder.header(profile.apiKeyHeader, profile.apiKeyPrefix + apiKey)
        }

        http.newCall(requestBuilder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(
                    "Sports provider returned HTTP ${response.code}: ${message?.take(180) ?: "Request failed"}"
                )
            }
            val root = runCatching { JSONObject(body) }
                .getOrElse { throw IllegalStateException("Sports provider response was not valid JSON.") }
            val retrievedAt = parseTimestamp(root.optString("retrievedAt", "")) ?: System.currentTimeMillis()
            val fixturesJson = root.optJSONArray("fixtures")
                ?: throw IllegalStateException("Expected a normalized 'fixtures' array in the provider response.")
            val fixtures = (0 until fixturesJson.length()).map { index ->
                parseFixture(fixturesJson.getJSONObject(index), retrievedAt)
            }
            val duplicateIds = fixtures.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys
            require(duplicateIds.isEmpty()) { "Provider returned duplicate fixture IDs." }

            SportsFeedSnapshot(
                providerName = root.optString("sourceName").takeIf { it.isNotBlank() && it != "null" } ?: profile.name,
                retrievedAtEpochMs = retrievedAt,
                fixtures = fixtures
            )
        }
    }

    private fun parseFixture(json: JSONObject, retrievedAt: Long): SportsFixture {
        fun required(name: String): String =
            json.optString(name).trim().takeIf { it.isNotBlank() && it != "null" }
                ?: throw IllegalStateException("A fixture is missing '$name'.")

        val oddsJson = json.optJSONArray("odds") ?: JSONArray()
        val quotes = (0 until oddsJson.length()).map { index ->
            val quote = oddsJson.getJSONObject(index)
            val decimalOdds = quote.optDouble("decimalOdds", Double.NaN)
            require(decimalOdds.isFinite() && decimalOdds > 1.0) {
                "Provider returned invalid decimal odds for fixture ${json.optString("id")}."
            }
            SportsMarketQuote(
                market = quote.optString("market").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("An odds quote is missing 'market'."),
                selection = quote.optString("selection").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("An odds quote is missing 'selection'."),
                decimalOdds = decimalOdds,
                bookmaker = quote.optString("bookmaker").ifBlank { profileBookmakerFallback() },
                observedAtEpochMs = parseTimestamp(quote.optString("observedAt", "")) ?: retrievedAt
            )
        }

        val startAt = parseTimestamp(required("startTime"))
            ?: throw IllegalStateException("Fixture startTime must be an ISO-8601 timestamp or epoch milliseconds.")
        return SportsFixture(
            id = required("id"),
            sport = required("sport"),
            competition = required("competition"),
            homeTeam = required("homeTeam"),
            awayTeam = required("awayTeam"),
            startAtEpochMs = startAt,
            status = json.optString("status").ifBlank { "scheduled" },
            sourceUpdatedAtEpochMs = parseTimestamp(json.optString("updatedAt", "")) ?: retrievedAt,
            odds = quotes,
            sourceUrls = (0 until (json.optJSONArray("sourceUrls")?.length() ?: 0)).mapNotNull { index ->
                json.optJSONArray("sourceUrls")?.optString(index)?.takeIf { it.startsWith("https://", true) }
            }.distinct().take(8)
        )
    }

    private fun parseTimestamp(value: String?): Long? {
        if (value.isNullOrBlank() || value == "null") return null
        value.toLongOrNull()?.let { return it }
        return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrNull()
    }

    private fun profileBookmakerFallback() = "Provider market"
}
