package com.cndrih.aigaming.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.cndrih.aigaming.domain.Sport
import javax.crypto.Cipher
import javax.crypto.KeyGenerator as SecretKeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SportsDataConfig(
    val apiSportsKey: String,
    val racingUsername: String,
    val racingPassword: String,
    val greyhoundApiKey: String,
    val tavilyApiKey: String,
    val allowedScrapeDomains: Set<String>
) {
    val hasAnyProvider: Boolean
        get() = apiSportsKey.isNotBlank() || (racingUsername.isNotBlank() && racingPassword.isNotBlank()) ||
            greyhoundApiKey.isNotBlank()

    val hasWebSearch: Boolean get() = tavilyApiKey.isNotBlank()
}

/** Encrypts each non-LLM provider credential with its own Android Keystore AES/GCM key. */
object SportsProviderSecretStore {
    private const val PREFS = "ai_sports_data_secrets"
    private const val KEY_PREFIX = "ai_sports_data_"

    fun save(context: Context, name: String, value: String) {
        require(name.matches(Regex("[a-z0-9_]{1,48}"))) { "Invalid secret identifier." }
        if (value.isBlank()) {
            clear(context, name)
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(name))
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("${name}_cipher", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString("${name}_iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    fun read(context: Context, name: String): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val encrypted = prefs.getString("${name}_cipher", null) ?: return null
        val iv = prefs.getString("${name}_iv", null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(name),
                GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun clear(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove("${name}_cipher")
            .remove("${name}_iv")
            .apply()
    }

    private fun getOrCreateKey(name: String): SecretKey {
        val aliasSuffix = MessageDigest.getInstance("SHA-256")
            .digest(name.toByteArray(Charsets.UTF_8))
            .take(12)
            .joinToString("") { "%02x".format(it) }
        val alias = KEY_PREFIX + aliasSuffix
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }

        val generator = SecretKeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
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

object SportsDataConfigStore {
    private const val PREFS = "ai_sports_data_settings"
    const val DEFAULT_ALLOWED_DOMAINS_TEXT = "soccerway.com, flashscore.com, fbref.com, rugbyleagueproject.org, gbgb.org.uk, thedogs.com.au, grv.org.au, racingpost.com, ultimaterugby.com"

    fun load(context: Context): SportsDataConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val domains = prefs.getString("scrape_domains", null).orEmpty()
            .ifBlank { DEFAULT_ALLOWED_DOMAINS_TEXT }
            .split(',', ';', '\n')
            .map { it.trim().lowercase(Locale.ROOT).removePrefix("https://").removePrefix("http://").trimEnd('/') }
            .filter { it.isNotBlank() && !it.contains('/') && !it.contains(' ') }
            .toSet()
        return SportsDataConfig(
            apiSportsKey = SportsProviderSecretStore.read(context, "api_sports_key").orEmpty(),
            racingUsername = SportsProviderSecretStore.read(context, "racing_username").orEmpty(),
            racingPassword = SportsProviderSecretStore.read(context, "racing_password").orEmpty(),
            greyhoundApiKey = SportsProviderSecretStore.read(context, "greyhound_key").orEmpty(),
            tavilyApiKey = SportsProviderSecretStore.read(context, "tavily_key").orEmpty(),
            allowedScrapeDomains = domains
        )
    }

    fun loadAllowedDomainsText(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("scrape_domains", null).orEmpty()
            .ifBlank { DEFAULT_ALLOWED_DOMAINS_TEXT }

    fun lastUpdatedAt(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("config_updated_at", 0L)

    fun save(context: Context, config: SportsDataConfig, domainsText: String) {
        if (config.apiSportsKey.isNotBlank()) SportsProviderSecretStore.save(context, "api_sports_key", config.apiSportsKey)
        if (config.racingUsername.isNotBlank()) SportsProviderSecretStore.save(context, "racing_username", config.racingUsername)
        if (config.racingPassword.isNotBlank()) SportsProviderSecretStore.save(context, "racing_password", config.racingPassword)
        if (config.greyhoundApiKey.isNotBlank()) SportsProviderSecretStore.save(context, "greyhound_key", config.greyhoundApiKey)
        if (config.tavilyApiKey.isNotBlank()) SportsProviderSecretStore.save(context, "tavily_key", config.tavilyApiKey)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("scrape_domains", domainsText)
            .putLong("config_updated_at", System.currentTimeMillis())
            .apply()
    }

    fun clearAll(context: Context) {
        listOf("api_sports_key", "racing_username", "racing_password", "greyhound_key", "tavily_key")
            .forEach { SportsProviderSecretStore.clear(context, it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove("scrape_domains")
            .putLong("config_updated_at", System.currentTimeMillis())
            .apply()
    }
}

data class LiveSportsEvent(
    val id: String,
    val sport: Sport,
    val eventName: String,
    val competition: String,
    val eventTime: String,
    val venue: String,
    val status: String,
    val participants: List<String>,
    val sourceName: String,
    val sourceUrl: String,
    val providerEventId: String = "",
    val teamOrRunnerIds: List<String> = emptyList(),
    val leagueId: String = "",
    val season: String = "",
    val dataFacts: String = "",
    val regionCode: String = ""
) {
    fun toSportsEventData(extraEvidence: String = ""): SportsEventData {
        val snapshot = buildString {
            appendLine("Provider: $sourceName")
            appendLine("Provider event ID: $providerEventId")
            appendLine("Event status: $status")
            appendLine("Competition: $competition")
            appendLine("Venue: $venue")
            if (regionCode.isNotBlank()) appendLine("Region code: $regionCode")
            if (dataFacts.isNotBlank()) appendLine(dataFacts)
            if (extraEvidence.isNotBlank()) {
                appendLine()
                appendLine("Web research (secondary evidence, not an official provider feed):")
                appendLine(extraEvidence)
            }
        }
        return SportsEventData(
            sport = sport,
            eventName = eventName,
            competition = competition,
            eventTime = eventTime,
            venue = venue.ifBlank { "Not supplied by provider" },
            participants = participants,
            dataSource = sourceName,
            sourceReference = sourceUrl,
            dataSnapshot = snapshot
        )
    }
}

data class WebSportsEvidence(
    val title: String,
    val url: String,
    val snippet: String,
    val publishedDate: String,
    val extractedText: String = ""
) {
    fun asPromptText(): String = buildString {
        appendLine("Title: $title")
        appendLine("URL: $url")
        if (publishedDate.isNotBlank()) appendLine("Published date: $publishedDate")
        if (snippet.isNotBlank()) appendLine("Search snippet: $snippet")
        if (extractedText.isNotBlank()) appendLine("Extracted public page text: $extractedText")
    }
}

data class SportsDataRefreshResult(
    val events: List<LiveSportsEvent>,
    val sourceMessages: List<String>,
    val refreshedAt: Long,
    val successfulSources: Set<String> = emptySet()
)

object SportsDataRepository {
    private const val FOOTBALL_BASE = "https://v3.football.api-sports.io"
    private const val RUGBY_BASE = "https://v1.rugby.api-sports.io"
    private const val HORSE_BASE = "https://api.theracingapi.com/v1"
    private const val GREYHOUND_BASE = "https://greyhounds.sportsedgepro.co.uk/api/v1"
    private const val TAVILY_SEARCH = "https://api.tavily.com/search"
    private const val LOCAL_ZONE = "Pacific/Port_Moresby"

    fun localToday(): String =
        LocalDate.now(ZoneId.of(LOCAL_ZONE)).format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun refreshToday(
        config: SportsDataConfig,
        date: String = localToday()
    ): SportsDataRefreshResult {
        val events = mutableListOf<LiveSportsEvent>()
        val messages = mutableListOf<String>()
        val successfulSources = mutableSetOf<String>()

        if (config.apiSportsKey.isNotBlank()) {
            runCatching { fetchFootball(config.apiSportsKey, date) }
                .onSuccess { events += it; successfulSources += "API-Football"; messages += "Football: ${it.size} fixture(s) from API-Football." }
                .onFailure { messages += "Football feed: ${it.message ?: "unavailable"}" }

            runCatching { fetchRugby(config.apiSportsKey, date) }
                .onSuccess {
                    events += it
                    successfulSources += "API-Sports Rugby"
                    val league = it.count { event -> event.sport == Sport.RUGBY_LEAGUE }
                    val union = it.count { event -> event.sport == Sport.RUGBY_UNION }
                    messages += "Rugby: $league league and $union union fixture(s) classified from API-Sports Rugby."
                }
                .onFailure { messages += "Rugby feed: ${it.message ?: "unavailable"}" }
        } else {
            messages += "API-Sports key not configured; football and rugby feeds skipped."
        }

        if (config.racingUsername.isNotBlank() && config.racingPassword.isNotBlank()) {
            runCatching { fetchHorseRacing(config, date) }
                .onSuccess { events += it; successfulSources += "The Racing API"; messages += "Horse racing: ${it.size} race(s) from The Racing API." }
                .onFailure { messages += "Horse racing feed: ${it.message ?: "unavailable"}" }
        } else {
            messages += "The Racing API credentials not configured; horse racing feed skipped."
        }

        if (config.greyhoundApiKey.isNotBlank()) {
            runCatching { fetchGreyhoundRacing(config, date) }
                .onSuccess { events += it; successfulSources += "SportsEdgePro Greyhound Data API"; messages += "Hound racing: ${it.size} race(s) from SportsEdgePro." }
                .onFailure { messages += "Hound racing feed: ${it.message ?: "unavailable"}" }
        } else {
            messages += "Greyhound Data API key not configured; hound racing feed skipped."
        }

        return SportsDataRefreshResult(
            events = events.distinctBy { it.id }.sortedBy { it.eventTime },
            sourceMessages = messages,
            refreshedAt = System.currentTimeMillis(),
            successfulSources = successfulSources
        )
    }

    fun enrichForAi(
        event: LiveSportsEvent,
        config: SportsDataConfig
    ): Pair<SportsEventData, List<WebSportsEvidence>> {
        val facts = mutableListOf<String>()
        if (event.dataFacts.isNotBlank()) facts += event.dataFacts

        when {
            event.sport == Sport.FOOTBALL -> {
                if (config.apiSportsKey.isNotBlank()) {
                    fetchFootballFormAndStatistics(event, config.apiSportsKey).forEach(facts::add)
                }
                runCatching { FootballDataCsvProvider.enrich(event) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?.let(facts::add)
            }
            (event.sport == Sport.RUGBY_LEAGUE || event.sport == Sport.RUGBY_UNION) &&
                config.apiSportsKey.isNotBlank() ->
                fetchRugbyTeamHistory(event, config.apiSportsKey).forEach(facts::add)
            event.sport == Sport.HOUND_RACING && config.greyhoundApiKey.isNotBlank() ->
                fetchGreyhoundRunnerRatings(event, config.greyhoundApiKey).forEach(facts::add)
            event.sport == Sport.HORSE_RACING &&
                config.racingUsername.isNotBlank() && config.racingPassword.isNotBlank() ->
                fetchHorseRunnerHistory(event, config).forEach(facts::add)
        }

        val evidence = if (config.tavilyApiKey.isNotBlank()) {
            runCatching {
                val sourceHint = when (event.sport) {
                    Sport.FOOTBALL -> "site:soccerway.com OR site:flashscore.com OR site:fbref.com"
                    Sport.HOUND_RACING -> "site:gbgb.org.uk OR site:thedogs.com.au OR site:grv.org.au OR site:greyhoundbet.racingpost.com"
                    Sport.RUGBY_LEAGUE -> "site:rugbyleagueproject.org OR site:flashscore.com"
                    Sport.RUGBY_UNION -> "site:ultimaterugby.com OR site:flashscore.com"
                    else -> ""
                }
                val query = listOf(
                    sourceHint, event.sport.label, event.eventName, event.competition,
                    "recent form results team news racecard statistics", localToday()
                ).filter { it.isNotBlank() }.joinToString(" ")
                val webResults = TavilySportsSearch.search(
                    config.tavilyApiKey,
                    query,
                    maxResults = 8
                )
                val scraped = PublicSportsPageScraper.extractAllowedPages(webResults, config.allowedScrapeDomains)
                webResults.map { result -> result.copy(extractedText = scraped[result.url].orEmpty()) }
            }.onFailure { facts += "Tavily web search unavailable: ${it.message ?: "request failed"}" }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val evidenceText = evidence.joinToString("\n\n") { it.asPromptText() }
        val joinedFacts = (facts + evidenceText.takeIf { it.isNotBlank() }.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString("\n")
        val enriched = event.toSportsEventData(joinedFacts)
        return enriched.copy(
            dataSnapshot = enriched.dataSnapshot + "\nProvider and web-source facts are evidence, not a guarantee of completeness. Verify publication timestamps and source URLs.",
            webSourceReferences = evidence.map { it.url }.distinct().take(6)
        ) to evidence
    }

    private fun fetchFootball(apiKey: String, date: String): List<LiveSportsEvent> {
        val root = getJson(
            "$FOOTBALL_BASE/fixtures?date=${enc(date)}&timezone=${enc(LOCAL_ZONE)}",
            mapOf("x-apisports-key" to apiKey)
        )
        val response = root.optJSONArray("response") ?: JSONArray()
        return buildList {
            for (i in 0 until response.length()) {
                val item = response.optJSONObject(i) ?: continue
                val fixture = item.optJSONObject("fixture") ?: continue
                val league = item.optJSONObject("league") ?: JSONObject()
                val teams = item.optJSONObject("teams") ?: JSONObject()
                val home = teams.optJSONObject("home") ?: JSONObject()
                val away = teams.optJSONObject("away") ?: JSONObject()
                val homeName = home.optString("name").ifBlank { "Home team" }
                val awayName = away.optString("name").ifBlank { "Away team" }
                val fixtureId = fixture.optString("id")
                val status = fixture.optJSONObject("status")?.optString("long").orEmpty()
                val dateTime = fixture.optString("date")
                val venue = fixture.optJSONObject("venue")?.optString("name").orEmpty()
                val scores = item.optJSONObject("score") ?: JSONObject()
                val goals = item.optJSONObject("goals") ?: JSONObject()
                val scoreText = "Score: ${goals.opt("home") ?: "—"} - ${goals.opt("away") ?: "—"}"
                add(
                    LiveSportsEvent(
                        id = "football-$fixtureId",
                        sport = Sport.FOOTBALL,
                        eventName = "$homeName vs $awayName",
                        competition = league.optString("name").ifBlank { "Football fixture" },
                        eventTime = dateTime,
                        venue = venue,
                        status = status,
                        participants = listOf(homeName, awayName),
                        sourceName = "API-Football",
                        sourceUrl = "https://www.api-football.com/",
                        providerEventId = fixtureId,
                        teamOrRunnerIds = listOf(home.optString("id"), away.optString("id")),
                        leagueId = league.optString("id"),
                        season = league.optString("season"),
                        dataFacts = "Fixture ID: $fixtureId\n$scoreText\nHalftime score: ${scores.optJSONObject("halftime")?.let { "${it.opt("home")} - ${it.opt("away")}" } ?: "not available"}\nCompetition season: ${league.optString("season")}"
                    )
                )
            }
        }
    }

    private fun fetchRugby(apiKey: String, date: String): List<LiveSportsEvent> {
        val root = getJson(
            "$RUGBY_BASE/games?date=${enc(date)}&timezone=${enc(LOCAL_ZONE)}",
            mapOf("x-apisports-key" to apiKey)
        )
        val response = root.optJSONArray("response") ?: JSONArray()
        return buildList {
            for (i in 0 until response.length()) {
                val item = response.optJSONObject(i) ?: continue
                val game = item.optJSONObject("game") ?: item.optJSONObject("fixture") ?: JSONObject()
                val league = item.optJSONObject("league") ?: JSONObject()
                val teams = item.optJSONObject("teams") ?: JSONObject()
                val home = teams.optJSONObject("home") ?: JSONObject()
                val away = teams.optJSONObject("away") ?: JSONObject()
                val homeName = home.optString("name").ifBlank { "Home team" }
                val awayName = away.optString("name").ifBlank { "Away team" }
                val leagueName = league.optString("name").ifBlank { "Rugby fixture" }
                val classification = classifyRugby(leagueName) ?: continue
                val gameId = game.optString("id").ifBlank { item.optString("id") }
                val score = item.optJSONObject("scores") ?: item.optJSONObject("score") ?: JSONObject()
                add(
                    LiveSportsEvent(
                        id = "rugby-$gameId",
                        sport = classification,
                        eventName = "$homeName vs $awayName",
                        competition = leagueName,
                        eventTime = game.optString("date").ifBlank { item.optString("date") },
                        venue = game.optJSONObject("venue")?.optString("name").orEmpty(),
                        status = game.optJSONObject("status")?.optString("long")
                            ?: game.optString("status"),
                        participants = listOf(homeName, awayName),
                        sourceName = "API-Sports Rugby",
                        sourceUrl = "https://api-sports.io/documentation/rugby/v1",
                        providerEventId = gameId,
                        teamOrRunnerIds = listOf(home.optString("id"), away.optString("id")),
                        leagueId = league.optString("id"),
                        season = league.optString("season"),
                        dataFacts = "Game ID: $gameId\nScore fields supplied: ${score.toString()}\nLeague: $leagueName"
                    )
                )
            }
        }
    }

    private fun classifyRugby(leagueName: String): Sport? {
        val text = leagueName.lowercase(Locale.ROOT)
        val leagueTerms = listOf(
            "rugby league", "nrl", "super league", "state of origin", "nsw cup", "qld cup",
            "betfred", "championship league", "rugby league world cup", "qrl", "nswrl"
        )
        val unionTerms = listOf(
            "rugby union", "six nations", "super rugby", "urc", "united rugby", "premiership rugby",
            "top 14", "top14", "rugby championship", "rugby world cup", "european rugby",
            "rugby europe", "currie cup", "major league rugby", "champions cup", "pro d2"
        )
        return when {
            leagueTerms.any(text::contains) -> Sport.RUGBY_LEAGUE
            unionTerms.any(text::contains) -> Sport.RUGBY_UNION
            else -> null
        }
    }

    private fun fetchHorseRacing(config: SportsDataConfig, date: String): List<LiveSportsEvent> {
        val url = URL("$HORSE_BASE/racecards/free?day=today&region_codes=au&region_codes=gb&region_codes=ire")
        val root = getJson(
            url.toString(),
            emptyMap(),
            basicAuth = config.racingUsername to config.racingPassword
        )
        val races = collectObjects(root, setOf("racecards", "races", "data", "meetings", "courses"))
        return races.mapNotNull { race ->
            val id = firstText(race, "race_id", "id", "racecard_id")
            val course = firstText(race, "course", "course_name", "track", "venue")
            val raceName = firstText(race, "race_name", "name", "title").ifBlank { "Horse race" }
            val runners = race.optJSONArray("runners") ?: race.optJSONArray("horses") ?: JSONArray()
            val declaredRunners = buildList {
                for (i in 0 until runners.length()) {
                    val runner = runners.optJSONObject(i) ?: continue
                    if (firstText(runner, "number").equals("NR", ignoreCase = true)) continue
                    val name = firstText(runner, "horse", "horse_name", "name", "runner")
                    if (name.isNotBlank()) add(runner)
                }
            }
            val names = declaredRunners.map { firstText(it, "horse", "horse_name", "name", "runner") }
            if (id.isBlank() || names.isEmpty()) return@mapNotNull null
            val runnerIds = declaredRunners.map { firstText(it, "horse_id") }
            val runnerFacts = declaredRunners.take(20).map { runner ->
                listOf(
                    "runner=${firstText(runner, "horse", "horse_name", "name")}",
                    "number=${firstText(runner, "number")}",
                    "draw=${firstText(runner, "draw")}",
                    "age=${firstText(runner, "age")}",
                    "sex=${firstText(runner, "sex")}",
                    "form=${firstText(runner, "form")}",
                    "days_since_last_run=${firstText(runner, "last_run")}",
                    "jockey=${firstText(runner, "jockey")}",
                    "trainer=${firstText(runner, "trainer")}",
                    "official_rating=${firstText(runner, "ofr")}",
                    "performance_rating=${firstText(runner, "performance_rating")}",
                    "speed_rating=${firstText(runner, "speed_rating")}",
                    "analyst_comment=${firstText(runner, "comment")}"
                ).filter { it.isNotBlank() && !it.endsWith("=") }.joinToString("; ")
            }
            val raceDate = firstText(race, "date", "race_date")
            val offDateTime = firstText(race, "off_dt")
            val offClock = firstText(race, "off_time", "time", "start_time")
            val time = offDateTime.ifBlank {
                listOf(raceDate, offClock).filter { it.isNotBlank() }.joinToString(" ")
            }
            val region = firstText(race, "region", "region_code")
            LiveSportsEvent(
                id = "horse-$id",
                sport = Sport.HORSE_RACING,
                eventName = raceName,
                competition = firstText(race, "pattern", "race_class", "class", "type").ifBlank { "Horse racecard" },
                eventTime = time.ifBlank { date },
                venue = course,
                status = firstText(race, "race_status", "status").ifBlank { "Scheduled" },
                participants = names,
                sourceName = "The Racing API",
                sourceUrl = "https://api.theracingapi.com/",
                providerEventId = id,
                teamOrRunnerIds = runnerIds,
                dataFacts = buildString {
                    appendLine("Race ID: $id")
                    appendLine("Course: $course")
                    appendLine("Race date: $raceDate")
                    appendLine("Off datetime (provider timezone): ${firstText(race, "off_dt")}")
                    appendLine("Region: $region")
                    appendLine("Going: ${firstText(race, "going")}")
                    appendLine("Surface: ${firstText(race, "surface")}")
                    appendLine("Distance: ${firstText(race, "distance", "distance_f")}")
                    appendLine("Prize: ${firstText(race, "prize")}")
                    appendLine("Race status: ${firstText(race, "race_status")}")
                    appendLine("Runner facts:")
                    runnerFacts.forEach { appendLine(it) }
                },
                regionCode = region
            )
        }
    }

    private fun fetchGreyhoundRacing(config: SportsDataConfig, date: String): List<LiveSportsEvent> {
        // /cards includes form, ratings, best/average times and recent-form fields.
        val root = getJson(
            "$GREYHOUND_BASE/cards?date=${enc(date)}&include_form=true&form_runs=6",
            mapOf("Authorization" to "Bearer ${config.greyhoundApiKey}")
        )
        val data = root.optJSONArray("data") ?: root.optJSONArray("racecards") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) {
                val race = data.optJSONObject(i) ?: continue
                val id = firstText(race, "race_id", "id", "market_id")
                val track = firstText(race, "track_name", "track", "venue")
                val raceNum = firstText(race, "race_num", "race_number", "number")
                val runners = race.optJSONArray("runners") ?: JSONArray()
                val dogs = buildList {
                    for (j in 0 until runners.length()) {
                        val dog = runners.optJSONObject(j) ?: continue
                        if (dog.optBoolean("non_runner", false)) continue
                        val name = firstText(dog, "dog_name", "dog", "name")
                        val trap = firstText(dog, "trap", "stall")
                        if (name.isNotBlank()) add(if (trap.isBlank()) name else "Trap $trap • $name")
                    }
                }
                if (dogs.isEmpty()) continue
                val raceStatus = firstText(race, "status", "state").ifBlank { "Scheduled" }
                add(
                    LiveSportsEvent(
                        id = "hound-${id.ifBlank { "$track-$raceNum-$date" }}",
                        sport = Sport.HOUND_RACING,
                        eventName = firstText(race, "race_name", "name").ifBlank { "$track Race $raceNum" },
                        competition = firstText(race, "race_class", "class", "distance").ifBlank { "Greyhound racecard" },
                        eventTime = firstText(race, "race_time", "off_time", "event_dt", "date").ifBlank { date },
                        venue = track,
                        status = raceStatus,
                        participants = dogs,
                        sourceName = "SportsEdgePro Greyhound Data API",
                        sourceUrl = "https://greyhounds.sportsedgepro.co.uk/api/docs",
                        providerEventId = id,
                        dataFacts = "Race ID: $id\nTrack: $track\nRace: $raceNum\nRunners: ${dogs.joinToString(", ")}\nRacecard fields: ${race.toString().take(1800)}"
                    )
                )
            }
        }
    }

    private fun fetchFootballFormAndStatistics(event: LiveSportsEvent, apiKey: String): List<String> {
        val facts = mutableListOf<String>()
        val fixtureId = event.providerEventId
        if (fixtureId.isNotBlank()) {
            runCatching {
                val root = getJson(
                    "$FOOTBALL_BASE/fixtures/statistics?fixture=${enc(fixtureId)}",
                    mapOf("x-apisports-key" to apiKey)
                )
                facts += "Fixture statistics: ${flattenFootballStatistics(root).take(2500)}"
            }.onFailure { facts += "Fixture statistics endpoint unavailable: ${it.message}" }
        }
        event.teamOrRunnerIds.filter { it.isNotBlank() }.take(2).forEachIndexed { index, teamId ->
            runCatching {
                val root = getJson(
                    "$FOOTBALL_BASE/fixtures?team=${enc(teamId)}&last=5&timezone=${enc(LOCAL_ZONE)}",
                    mapOf("x-apisports-key" to apiKey)
                )
                facts += "Recent form for ${event.participants.getOrNull(index) ?: "team"}: ${summarizeRecentFixtures(root)}"
            }.onFailure { facts += "Recent form request for team $teamId failed: ${it.message}" }
        }
        return facts
    }

    private fun fetchRugbyTeamHistory(event: LiveSportsEvent, apiKey: String): List<String> {
        val facts = mutableListOf<String>()
        event.teamOrRunnerIds.filter { it.isNotBlank() }.take(2).forEachIndexed { index, teamId ->
            runCatching {
                val query = buildString {
                    append("$RUGBY_BASE/games?team=${enc(teamId)}")
                    if (event.season.isNotBlank()) append("&season=${enc(event.season)}")
                    if (event.leagueId.isNotBlank()) append("&league=${enc(event.leagueId)}")
                    append("&timezone=${enc(LOCAL_ZONE)}")
                }
                val root = getJson(query, mapOf("x-apisports-key" to apiKey))
                facts += "Season match history for ${event.participants.getOrNull(index) ?: "team"}: ${summarizeRugbyGames(root)}"
            }.onFailure { facts += "Rugby recent history for team $teamId unavailable: ${it.message}" }
        }
        return facts
    }

    /**
     * The Racing API horse-results endpoint requires Pro. Racecard runner IDs are
     * used directly when available; name search (Standard+) is only a fallback.
     * Exact names are required when matching search results to avoid cross-horse data.
     */
    private fun fetchHorseRunnerHistory(
        event: LiveSportsEvent,
        config: SportsDataConfig
    ): List<String> {
        val facts = mutableListOf<String>()
        event.participants.take(2).forEachIndexed { index, runnerName ->
            runCatching {
                var horseId = event.teamOrRunnerIds.getOrNull(index).orEmpty().trim()
                if (!horseId.startsWith("hrs_")) {
                    val search = getJson(
                        "$HORSE_BASE/horses/search?name=${enc(runnerName)}",
                        emptyMap(),
                        basicAuth = config.racingUsername to config.racingPassword
                    )
                    val matches = search.optJSONArray("search_results") ?: JSONArray()
                    val target = normalizeHorseName(runnerName)
                    horseId = (0 until matches.length())
                        .mapNotNull { matches.optJSONObject(it) }
                        .firstOrNull { normalizeHorseName(it.optString("name")) == target }
                        ?.optString("id").orEmpty().trim()
                }
                if (!horseId.startsWith("hrs_")) throw IOException("No exact Racing API horse ID is available for $runnerName.")

                val region = when (event.regionCode.uppercase(Locale.ROOT)) {
                    "IRE", "IRL" -> "ire"
                    "AUS", "AU" -> "au"
                    "HK", "HKG" -> "hk"
                    else -> "gb"
                }
                val results = getJson(
                    "$HORSE_BASE/horses/${enc(horseId)}/results?region=${enc(region)}&limit=5",
                    emptyMap(),
                    basicAuth = config.racingUsername to config.racingPassword
                )
                val resultRows = results.optJSONArray("results") ?: JSONArray()
                val lines = buildList {
                    for (i in 0 until minOf(resultRows.length(), 5)) {
                        val row = resultRows.optJSONObject(i) ?: continue
                        add(
                            listOf(
                                firstText(row, "date"),
                                firstText(row, "course"),
                                "race=${firstText(row, "race_name")}",
                                "position=${firstText(row, "position")}",
                                "field=${firstText(row, "ran")}",
                                "distance=${firstText(row, "dist")}",
                                "going=${firstText(row, "going")}",
                                "starting_price=${firstText(row, "sp")}",
                                "jockey=${firstText(row, "jockey")}",
                                "trainer=${firstText(row, "trainer")}",
                                "performance_rating=${firstText(row, "performance_rating")}",
                                "speed_rating=${firstText(row, "speed_rating")}",
                                "lengths_beaten=${firstText(row, "ovr_btn")}",
                                "comment=${firstText(row, "comment")}"
                            ).filter { it.isNotBlank() && !it.endsWith("=") }.joinToString("; ")
                        )
                    }
                }
                facts += "Recent provider result history for $runnerName (horse ID $horseId, region $region): " +
                    if (lines.isEmpty()) "No results were returned for the requested region." else lines.joinToString(" | ")
            }.onFailure { error ->
                facts += "Horse results for $runnerName unavailable: ${error.message ?: "the configured plan may not include this endpoint"}."
            }
        }
        return facts
    }

    private fun normalizeHorseName(value: String): String =
        value.trim().replace(Regex("\\s+\\([A-Z]{2,3}\\)$"), "")
            .lowercase(Locale.ROOT)

    private fun fetchGreyhoundRunnerRatings(event: LiveSportsEvent, apiKey: String): List<String> {
        val facts = mutableListOf<String>()
        event.participants.take(3).forEach { participant ->
            val dogName = participant.substringAfter("•").trim().ifBlank { participant }
            runCatching {
                val url = "$GREYHOUND_BASE/dogs/${enc(dogName).replace("+", "%20")}?runs=10"
                val root = getJson(url, mapOf("Authorization" to "Bearer $apiKey"))
                facts += "Recent greyhound profile for $dogName: ${root.toString().take(1400)}"
            }.onFailure { facts += "Runner profile for $dogName unavailable: ${it.message}" }
        }
        return facts
    }

    private fun flattenFootballStatistics(root: JSONObject): String {
        val response = root.optJSONArray("response") ?: return "No statistics returned."
        val parts = mutableListOf<String>()
        for (i in 0 until response.length()) {
            val team = response.optJSONObject(i) ?: continue
            val stats = team.optJSONArray("statistics") ?: continue
            for (j in 0 until stats.length()) {
                val stat = stats.optJSONObject(j) ?: continue
                parts += "${team.optJSONObject("team")?.optString("name")}: ${stat.optString("type")}=${stat.opt("value")}"
            }
        }
        return parts.joinToString("; ").ifBlank { "No statistics in this competition response." }
    }

    private fun summarizeRecentFixtures(root: JSONObject): String {
        val response = root.optJSONArray("response") ?: return "No recent fixtures returned."
        val summaries = buildList {
            for (i in 0 until minOf(response.length(), 5)) {
                val item = response.optJSONObject(i) ?: continue
                val fixture = item.optJSONObject("fixture") ?: JSONObject()
                val league = item.optJSONObject("league") ?: JSONObject()
                val teams = item.optJSONObject("teams") ?: JSONObject()
                val home = teams.optJSONObject("home")?.optString("name").orEmpty()
                val away = teams.optJSONObject("away")?.optString("name").orEmpty()
                val goals = item.optJSONObject("goals") ?: JSONObject()
                add("${fixture.optString("date")} ${league.optString("name")}: $home ${goals.opt("home")} - ${goals.opt("away")} $away")
            }
        }
        return summaries.joinToString(" | ").ifBlank { "No recent form returned." }
    }

    private fun summarizeRugbyGames(root: JSONObject): String {
        val response = root.optJSONArray("response") ?: return "No recent fixtures returned."
        val summaries = buildList {
            for (i in 0 until minOf(response.length(), 10)) {
                val item = response.optJSONObject(i) ?: continue
                val game = item.optJSONObject("game") ?: JSONObject()
                val teams = item.optJSONObject("teams") ?: JSONObject()
                val home = teams.optJSONObject("home")?.optString("name").orEmpty()
                val away = teams.optJSONObject("away")?.optString("name").orEmpty()
                val scores = item.optJSONObject("scores") ?: JSONObject()
                add("${game.optString("date")}: $home ${scores.opt("home")} - ${scores.opt("away")} $away")
            }
        }
        return summaries.joinToString(" | ").ifBlank { "No recent form returned." }
    }

    private fun collectObjects(root: JSONObject, containerKeys: Set<String>): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        fun visit(value: Any?, depth: Int) {
            if (depth > 8) return
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) visit(value.opt(i), depth + 1)
                is JSONObject -> {
                    if (value.has("race_id") || value.has("off_time") || value.has("race_name")) result += value
                    for (key in containerKeys) {
                        val child = value.opt(key)
                        if (child is JSONArray || child is JSONObject) visit(child, depth + 1)
                    }
                    if (result.isEmpty()) {
                        val keys = value.keys()
                        while (keys.hasNext()) {
                            val child = value.opt(keys.next())
                            if (child is JSONArray || child is JSONObject) visit(child, depth + 1)
                        }
                    }
                }
            }
        }
        visit(root, 0)
        return result.distinctBy { firstText(it, "race_id", "id") + firstText(it, "course", "course_name") }
    }

    private fun firstText(json: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val value = json.opt(key)
            val text = when (value) {
                is String -> value
                is Number, is Boolean -> value.toString()
                else -> ""
            }.trim()
            if (text.isNotBlank() && text != "null") return text
        }
        return ""
    }

    private fun enc(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun getJson(
        url: String,
        headers: Map<String, String>,
        basicAuth: Pair<String, String>? = null
    ): JSONObject {
        val parsed = URL(url)
        require(parsed.protocol.equals("https", true)) { "Sports data providers must use HTTPS." }
        val connection = (parsed.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 25_000
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AISportsPredictions/1.0")
            headers.forEach { (name, value) -> setRequestProperty(name, value) }
            if (basicAuth != null) {
                val raw = "${basicAuth.first}:${basicAuth.second}"
                setRequestProperty("Authorization", "Basic " + Base64.encodeToString(raw.toByteArray(), Base64.NO_WRAP))
            }
        }
        try {
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException(
                runCatching { JSONObject(body).optString("message").ifBlank { JSONObject(body).optString("error") } }
                    .getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "Sports provider returned HTTP $code."
            )
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}

object TavilySportsSearch {
    fun search(apiKey: String, query: String, maxResults: Int = 5): List<WebSportsEvidence> {
        require(apiKey.isNotBlank()) { "Tavily Search API key is not configured." }
        val connection = (URL("https://api.tavily.com/search").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
            instanceFollowRedirects = false
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val request = JSONObject()
                .put("query", query)
                .put("topic", "general")
                .put("search_depth", "advanced")
                .put("max_results", maxResults.coerceIn(1, 8))
                .put("include_raw_content", false)
                .put("include_answer", false)
                .put("include_images", false)
            connection.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException("Tavily search returned HTTP $code.")
            val results = JSONObject(body).optJSONArray("results") ?: JSONArray()
            return buildList {
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val url = item.optString("url")
                    if (!url.startsWith("https://", true)) continue
                    add(
                        WebSportsEvidence(
                            title = item.optString("title"),
                            url = url,
                            snippet = item.optString("content").take(1600),
                            publishedDate = item.optString("published_date")
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * Jsoup is deliberately limited to HTTPS result URLs on an explicit domain allowlist.
 * It checks robots.txt first, never logs in, never bypasses paywalls/CAPTCHAs, never follows
 * redirects to another host, and only reads public HTML pages returned by Tavily.
 */
object PublicSportsPageScraper {
    private data class CachedPage(val fetchedAt: Long, val text: String)
    private const val PAGE_CACHE_TTL_MS = 6 * 60 * 60 * 1000L
    private val pageCache = java.util.concurrent.ConcurrentHashMap<String, CachedPage>()
    private val hostLocks = java.util.concurrent.ConcurrentHashMap<String, Any>()
    private val lastHostRequestAt = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun extractAllowedPages(
        results: List<WebSportsEvidence>,
        allowedDomains: Set<String>
    ): Map<String, String> {
        if (allowedDomains.isEmpty()) return emptyMap()
        val extracted = linkedMapOf<String, String>()
        val hostCounts = mutableMapOf<String, Int>()
        for (result in results) {
            if (extracted.size >= 6) break
            val page = runCatching { URL(result.url) }.getOrNull() ?: continue
            if (!page.protocol.equals("https", true)) continue
            val host = page.host.lowercase(Locale.ROOT)
            val permitted = allowedDomains.any { host == it || host.endsWith(".$it") }
            if (!permitted) continue
            if ((hostCounts[host] ?: 0) >= 2) continue
            if (!robotsAllows(host, page.path.ifBlank { "/" })) continue

            val cached = pageCache[result.url]?.takeIf {
                System.currentTimeMillis() - it.fetchedAt < PAGE_CACHE_TTL_MS
            }
            val text = cached?.text ?: synchronized(hostLocks.computeIfAbsent(host) { Any() }) {
                val cachedAgain = pageCache[result.url]?.takeIf {
                    System.currentTimeMillis() - it.fetchedAt < PAGE_CACHE_TTL_MS
                }
                if (cachedAgain != null) cachedAgain.text else {
                    val minimumDelayMs = when {
                        host.contains("fbref.com") -> 10_000L
                        host.contains("flashscore.com") || host.contains("soccerway.com") ||
                            host.contains("racingpost.com") || host.contains("gbgb.org.uk") ||
                            host.contains("thedogs.com.au") || host.contains("grv.org.au") ||
                            host.contains("ultimaterugby.com") -> 3_000L
                        else -> 2_000L
                    }
                    val waitMs = (lastHostRequestAt[host] ?: 0L) + minimumDelayMs - System.currentTimeMillis()
                    if (waitMs > 0L) {
                        try { Thread.sleep(waitMs) } catch (interrupted: InterruptedException) {
                            Thread.currentThread().interrupt()
                            return@synchronized ""
                        }
                    }
                    val fetchedText = runCatching {
                        val fetched = Jsoup.connect(result.url)
                            .userAgent("AISportsPredictions/1.0")
                            .timeout(12_000)
                            .maxBodySize(1_200_000)
                            .followRedirects(false)
                            .ignoreHttpErrors(true)
                            .execute()
                        if (fetched.statusCode() !in 200..299) return@runCatching ""
                        if (!fetched.contentType().orEmpty().contains("text/html", ignoreCase = true)) return@runCatching ""
                        val response = fetched.parse()
                        val title = response.title()
                        val description = response.selectFirst("meta[name=description]")?.attr("content").orEmpty()
                        response.select("script,style,noscript,svg,nav,footer,header,form,iframe").remove()
                        val bodyText = response.select("main,article,[role=main],body").firstOrNull()?.text().orEmpty()
                        val tableText = response.select("table").take(8).joinToString(" ") { it.text() }
                        val cleaned = (bodyText + " " + tableText).replace(Regex("\\s+"), " ").trim().take(4200)
                        if (cleaned.isBlank()) "" else "Page title: " + title + "\nDescription: " + description + "\n" + cleaned
                    }.getOrDefault("")
                    lastHostRequestAt[host] = System.currentTimeMillis()
                    if (fetchedText.isNotBlank()) pageCache[result.url] = CachedPage(System.currentTimeMillis(), fetchedText)
                    fetchedText
                }
            }
            if (text.isNotBlank()) {
                hostCounts[host] = (hostCounts[host] ?: 0) + 1
                extracted[result.url] = text
            }
        }
        return extracted
    }

    private fun robotsAllows(host: String, path: String): Boolean {
        val robotsUrl = "https://$host/robots.txt"
        val body = runCatching {
            val connection = (URL(robotsUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "AISportsPredictions/1.0")
            }
            try {
                when (connection.responseCode) {
                    404 -> return@runCatching "" // No robots file: no published path restrictions.
                    in 200..299 -> connection.inputStream.bufferedReader().use { it.readText() }
                    else -> return@runCatching null // Fail closed when robots policy cannot be read.
                }
            } finally {
                connection.disconnect()
            }
        }.getOrNull() ?: return false

        var inRelevantGroup = false
        val rules = mutableListOf<Pair<Boolean, String>>()
        body.lineSequence().forEach { raw ->
            val line = raw.substringBefore('#').trim()
            if (line.isBlank() || !line.contains(':')) return@forEach
            val name = line.substringBefore(':').trim().lowercase(Locale.ROOT)
            val value = line.substringAfter(':').trim()
            when (name) {
                "user-agent" -> {
                    val agent = value.lowercase(Locale.ROOT)
                    inRelevantGroup = agent == "*" || agent.contains("aisportspredictions")
                }
                "allow" -> if (inRelevantGroup && value.isNotBlank()) rules += true to value
                "disallow" -> if (inRelevantGroup && value.isNotBlank()) rules += false to value
            }
        }
        val matching = rules.filter { (_, prefix) -> path.startsWith(prefix) }
        if (matching.isEmpty()) return true
        val longest = matching.maxByOrNull { it.second.length } ?: return true
        return longest.first
    }
}
