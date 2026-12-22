package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

data class EspnFixtureFetchReport(
    val fixtures: List<SportsFixture>,
    val warnings: List<String>,
    val feedsQueried: Int,
    val feedsSucceeded: Int,
    val retrievedAtEpochMs: Long
)

/**
 * Reads ESPN's public scoreboard JSON directly. These site endpoints are undocumented
 * and may change; they are used as a keyless fixture source, not represented as a
 * licensed or guaranteed sports-data API. Every returned fixture retains its source URL.
 */
class EspnPublicFixtureClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(16, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private data class Feed(
        val sportId: String,
        val path: String,
        val label: String,
        val nestedTennisMatches: Boolean = false
    )

    private data class DayResult(
        val fixtures: List<SportsFixture>,
        val succeeded: Boolean,
        val warning: String? = null
    )

    suspend fun fetchFixtures(
        sportIds: List<String>,
        daysAhead: Int = 7
    ): EspnFixtureFetchReport {
        require(sportIds.isNotEmpty() && sportIds.size <= 10)
        require(daysAhead in 1..14)

        val requestedFeeds = sportIds.distinct().flatMap(::feedsFor)
        val uniqueFeeds = requestedFeeds.distinctBy { it.sportId + "|" + it.path }
        if (uniqueFeeds.isEmpty()) {
            return EspnFixtureFetchReport(
                fixtures = emptyList(),
                warnings = listOf("No direct public scoreboard is configured for the selected sports."),
                feedsQueried = 0,
                feedsSucceeded = 0,
                retrievedAtEpochMs = System.currentTimeMillis()
            )
        }

        // ESPN's scoreboard date parameter is based on the league's local calendar.
        // Include the preceding calendar date to cover events that fall on the next
        // day in Papua New Guinea and other UTC+ time zones.
        val today = LocalDate.now(ZoneId.systemDefault())
        val firstDate = today.minusDays(1)
        val dates = (0..(daysAhead + 1)).map { firstDate.plusDays(it.toLong()) }
        val requests = uniqueFeeds.flatMap { feed -> dates.map { feed to it } }
        val gate = Semaphore(permits = 8)
        val results = coroutineScope {
            requests.map { (feed, date) ->
                async(Dispatchers.IO) {
                    gate.withPermit { fetchDay(feed, date) }
                }
            }.awaitAll()
        }

        val now = System.currentTimeMillis()
        val latestAllowed = now + (daysAhead + 1L) * 24L * 60L * 60L * 1000L
        val fixtures = results.flatMap { it.fixtures }
            .filter { it.startAtEpochMs <= latestAllowed }
            .distinctBy { it.id }
            .sortedBy { it.startAtEpochMs }
        val warnings = results.mapNotNull { it.warning }.distinct().take(6).toMutableList()
        if (fixtures.isEmpty() && warnings.isEmpty()) {
            warnings += "ESPN returned no upcoming or live events for the selected competitions in this date window."
        }
        return EspnFixtureFetchReport(
            fixtures = fixtures,
            warnings = warnings,
            feedsQueried = requests.size,
            feedsSucceeded = results.count { it.succeeded },
            retrievedAtEpochMs = now
        )
    }

    private fun feedsFor(sportId: String): List<Feed> = when (sportId.lowercase(Locale.ROOT)) {
        "football" -> listOf(Feed("football", "soccer/all", "Football"))
        "uefa-champions-league" -> listOf(Feed("uefa-champions-league", "soccer/uefa.champions", "UEFA Champions League"))
        "basketball" -> listOf(Feed("basketball", "basketball/nba", "NBA"))
        "baseball" -> listOf(Feed("baseball", "baseball/mlb", "MLB"))
        "tennis" -> listOf(
            Feed("tennis", "tennis/atp", "ATP Tennis", nestedTennisMatches = true),
            Feed("tennis", "tennis/wta", "WTA Tennis", nestedTennisMatches = true)
        )
        "cricket" -> listOf(Feed("cricket", "cricket/8048", "IPL Cricket"))
        "american-football" -> listOf(
            Feed("american-football", "football/nfl", "NFL"),
            Feed("american-football", "football/college-football", "College Football")
        )
        "australian-rules" -> listOf(Feed("australian-rules", "australian-football/afl", "AFL"))
        "ice-hockey" -> listOf(Feed("ice-hockey", "hockey/nhl", "NHL"))
        "golf" -> listOf(Feed("golf", "golf/pga", "PGA Tour"))
        "mma" -> listOf(Feed("mma", "mma/ufc", "UFC"))
        "formula-1" -> listOf(Feed("formula-1", "racing/f1", "Formula 1"))
        else -> emptyList()
    }

    private suspend fun fetchDay(feed: Feed, date: LocalDate): DayResult = withContext(Dispatchers.IO) {
        val dateKey = date.format(DateTimeFormatter.BASIC_ISO_DATE)
        val endpoint = ("https://site.api.espn.com/apis/site/v2/sports/" + feed.path + "/scoreboard")
            .toHttpUrlOrNull()
            ?: return@withContext DayResult(emptyList(), false, "Invalid ESPN scoreboard URL for ${feed.label}.")
        val url = endpoint.newBuilder()
            .addQueryParameter("dates", dateKey)
            .addQueryParameter("limit", "500")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "AIGaming-Android/1.0 (public sports fixtures)")
            .get()
            .build()

        try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext DayResult(
                        emptyList(),
                        false,
                        if (response.code == 404) null
                        else "ESPN ${feed.label} returned HTTP ${response.code}."
                    )
                }
                val root = runCatching { JSONObject(body) }.getOrNull()
                    ?: return@withContext DayResult(emptyList(), false, "ESPN ${feed.label} returned unreadable JSON.")
                val sourceUrl = url.toString()
                val rows = parseScoreboard(root, feed, sourceUrl)
                DayResult(rows, true)
            }
        } catch (error: Exception) {
            DayResult(
                emptyList(),
                false,
                "ESPN ${feed.label} request failed: ${(error.message ?: "network error").take(140)}"
            )
        }
    }

    private fun parseScoreboard(root: JSONObject, feed: Feed, sourceUrl: String): List<SportsFixture> {
        val events = root.optJSONArray("events") ?: JSONArray()
        val leagueName = root.optJSONArray("leagues")
            ?.optJSONObject(0)
            ?.optString("name")
            ?.takeIf { it.isNotBlank() && it != "null" }
        val results = mutableListOf<SportsFixture>()
        for (eventIndex in 0 until events.length()) {
            val event = events.optJSONObject(eventIndex) ?: continue
            if (feed.nestedTennisMatches) {
                val groups = event.optJSONArray("groupings") ?: JSONArray()
                for (groupIndex in 0 until groups.length()) {
                    val group = groups.optJSONObject(groupIndex) ?: continue
                    val groupingName = group.optJSONObject("grouping")
                        ?.optString("displayName")
                        ?.takeIf { it.isNotBlank() && it != "null" }
                    val matches = group.optJSONArray("competitions") ?: JSONArray()
                    for (matchIndex in 0 until matches.length()) {
                        val match = matches.optJSONObject(matchIndex) ?: continue
                        parseEvent(
                            event = event,
                            competition = match,
                            feed = feed,
                            sourceUrl = sourceUrl,
                            competitionName = listOfNotNull(
                                event.optString("name").takeIf { it.isNotBlank() && it != "null" },
                                groupingName
                            ).joinToString(" · ").ifBlank { feed.label }
                        )?.let(results::add)
                    }
                }
            } else {
                val competitions = event.optJSONArray("competitions") ?: JSONArray()
                val competition = competitions.optJSONObject(0) ?: event
                parseEvent(
                    event = event,
                    competition = competition,
                    feed = feed,
                    sourceUrl = sourceUrl,
                    competitionName = leagueName
                        ?: event.optJSONObject("season")?.optString("displayName")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: feed.label
                )?.let(results::add)
            }
        }
        return results
    }

    private fun parseEvent(
        event: JSONObject,
        competition: JSONObject,
        feed: Feed,
        sourceUrl: String,
        competitionName: String
    ): SportsFixture? {
        val competitors = competition.optJSONArray("competitors")
            ?: event.optJSONArray("competitors")
            ?: return null
        if (competitors.length() < 2) return null

        fun competitorName(index: Int): String? {
            val row = competitors.optJSONObject(index) ?: return null
            val team = row.optJSONObject("team")
            val athlete = row.optJSONObject("athlete")
            return team?.optString("displayName")?.takeIf { it.isNotBlank() && it != "null" }
                ?: athlete?.optString("displayName")?.takeIf { it.isNotBlank() && it != "null" }
                ?: row.optString("displayName").takeIf { it.isNotBlank() && it != "null" }
                ?: row.optString("name").takeIf { it.isNotBlank() && it != "null" }
        }

        val homeIndex = (0 until competitors.length()).firstOrNull {
            competitors.optJSONObject(it)?.optString("homeAway") == "home"
        } ?: 0
        val awayIndex = (0 until competitors.length()).firstOrNull {
            competitors.optJSONObject(it)?.optString("homeAway") == "away"
        } ?: if (homeIndex == 0) 1 else 0
        val home = competitorName(homeIndex)?.trim()?.take(120) ?: return null
        val away = competitorName(awayIndex)?.trim()?.take(120) ?: return null
        if (home.isBlank() || away.isBlank() || home.equals(away, true)) return null

        val startText = competition.optString("date").takeIf { it.isNotBlank() && it != "null" }
            ?: competition.optString("startDate").takeIf { it.isNotBlank() && it != "null" }
            ?: event.optString("date").takeIf { it.isNotBlank() && it != "null" }
            ?: return null
        val startAt = parseTimestamp(startText) ?: return null
        val status = competition.optJSONObject("status") ?: event.optJSONObject("status")
        val statusType = status?.optJSONObject("type")
        val state = statusType?.optString("state")?.lowercase(Locale.ROOT)
            ?: status?.optString("state")?.lowercase(Locale.ROOT).orEmpty()
        val completed = statusType?.optBoolean("completed", false) == true
        if (completed || state == "post" || state == "cancelled" || state == "canceled") return null
        val live = state == "in" || statusType?.optString("name")?.contains("IN_PROGRESS", true) == true
        val now = System.currentTimeMillis()
        if (!live && startAt < now - 20L * 60L * 1000L) return null
        if (startAt > now + 15L * 24L * 60L * 60L * 1000L) return null

        val timeIsValid = competition.optBoolean("timeValid", true)
        if (!timeIsValid) return null
        val matchId = competition.optString("id").takeIf { it.isNotBlank() && it != "null" }
            ?: event.optString("id").takeIf { it.isNotBlank() && it != "null" }
            ?: "${startAt}_${home}_${away}"
        val fixtureId = "espn_${feed.sportId}_$matchId".take(180)
        return SportsFixture(
            id = fixtureId,
            sport = feed.sportId,
            competition = competitionName.take(160),
            homeTeam = home,
            awayTeam = away,
            startAtEpochMs = startAt,
            status = if (live) "live" else "scheduled",
            sourceUpdatedAtEpochMs = now,
            odds = emptyList(),
            sourceUrls = listOf(sourceUrl)
        )
    }

    private fun parseTimestamp(value: String): Long? =
        runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
            ?: runCatching { java.time.OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrNull()
}
