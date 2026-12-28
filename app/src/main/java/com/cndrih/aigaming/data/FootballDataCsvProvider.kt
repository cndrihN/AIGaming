package com.cndrih.aigaming.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import com.cndrih.aigaming.domain.Sport

/** Historical Football-Data.co.uk CSV enrichment; never live fixtures or current odds. */
object FootballDataCsvProvider {
    private data class CachedCsv(val fetchedAt: Long, val rows: List<Map<String, String>>)
    private const val CACHE_TTL_MS = 12 * 60 * 60 * 1000L
    private const val MAX_CSV_BYTES = 8_000_000
    private val cache = ConcurrentHashMap<String, CachedCsv>()
    private val zone = ZoneId.of("Pacific/Port_Moresby")

    fun enrich(event: LiveSportsEvent): String? {
        if (event.sport != Sport.FOOTBALL || event.participants.size < 2) return null
        val division = divisionFor(event.competition) ?: return null
        val fixtureDate = parseEventDate(event.eventTime) ?: LocalDate.now(zone)
        val seasonStart = if (fixtureDate.monthValue >= 7) fixtureDate.year else fixtureDate.year - 1
        val seasons = listOf(seasonStart, seasonStart - 1).map(::seasonCode)
        val rows = seasons.flatMap { loadSeason(it, division) }
            .distinctBy { listOf(it["date"].orEmpty(), it["hometeam"].orEmpty(), it["awayteam"].orEmpty()).joinToString("|") }
        val home = recentForm(rows, event.participants[0], fixtureDate)
        val away = recentForm(rows, event.participants[1], fixtureDate)
        if (home.isEmpty() && away.isEmpty()) return null
        return buildString {
            appendLine("Football-Data.co.uk historical results (direct CSV; not live odds):")
            appendLine("Competition: \${event.competition} · division $division")
            appendLine("Only completed matches before $fixtureDate are included.")
            appendLine("Source: https://www.football-data.co.uk/mmz4281/\${seasons.first()}/$division.csv")
            if (home.isNotEmpty()) appendLine(formatForm(event.participants[0], home))
            if (away.isNotEmpty()) appendLine(formatForm(event.participants[1], away))
        }.trim()
    }

    private fun divisionFor(competition: String): String? {
        val value = competition.lowercase(Locale.ROOT)
        return when {
            value.contains("english premier league") || value.contains("england premier league") || value == "premier league" -> "E0"
            value.contains("championship") && !value.contains("rugby") -> "E1"
            value.contains("league one") -> "E2"
            value.contains("league two") -> "E3"
            value.contains("2. bundesliga") || value.contains("bundesliga 2") -> "D2"
            value.contains("bundesliga") -> "D1"
            value.contains("serie b") -> "I2"
            value.contains("serie a") -> "I1"
            value.contains("segunda") -> "SP2"
            value.contains("la liga") || value.contains("primera division") -> "SP1"
            value.contains("ligue 2") -> "F2"
            value.contains("ligue 1") -> "F1"
            value.contains("eredivisie") -> "N1"
            value.contains("scottish premiership") -> "SC0"
            value.contains("primeira liga") -> "P1"
            value.contains("belgian pro league") || value.contains("first division a") -> "B1"
            else -> null
        }
    }

    private fun seasonCode(startYear: Int): String =
        (startYear % 100).toString().padStart(2, '0') +
            ((startYear + 1) % 100).toString().padStart(2, '0')

    private fun loadSeason(season: String, division: String): List<Map<String, String>> {
        val key = "\${season}_$division"
        val now = System.currentTimeMillis()
        cache[key]?.takeIf { now - it.fetchedAt < CACHE_TTL_MS }?.let { return it.rows }
        val url = URL("https://www.football-data.co.uk/mmz4281/$season/$division.csv")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "text/csv,text/plain,*/*")
            setRequestProperty("User-Agent", "AISportsPredictions/1.0")
        }
        val body = try {
            val code = connection.responseCode
            if (code !in 200..299) return emptyList()
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
        if (body.length > MAX_CSV_BYTES) throw IOException("Football-Data CSV exceeded the configured size limit.")
        val parsed = parseCsv(body)
        if (parsed.size < 2) return emptyList()
        val headers = parsed.first().map(::normalizeHeader)
        val rows = parsed.drop(1).mapNotNull { cells ->
            if (cells.isEmpty()) return@mapNotNull null
            headers.mapIndexedNotNull { index, name ->
                if (name.isBlank() || index >= cells.size) null else name to cells[index].trim()
            }.toMap()
        }.filter { !it["hometeam"].isNullOrBlank() && !it["awayteam"].isNullOrBlank() }
        cache[key] = CachedCsv(now, rows)
        return rows
    }

    private fun parseCsv(raw: String): List<List<String>> {
        val output = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var index = 0
        while (index < raw.length) {
            val char = raw[index]
            when (char) {
                '"' -> {
                    if (quoted && index + 1 < raw.length && raw[index + 1] == '"') {
                        cell.append('"')
                        index++
                    } else quoted = !quoted
                }
                ',' -> if (quoted) cell.append(char) else {
                    row += cell.toString()
                    cell.setLength(0)
                }
                '\r', '\n' -> if (quoted) cell.append(char) else {
                    row += cell.toString()
                    cell.setLength(0)
                    if (row.any { it.isNotBlank() }) output += row.toList()
                    row.clear()
                    if (char == '\r' && index + 1 < raw.length && raw[index + 1] == '\n') index++
                }
                else -> cell.append(char)
            }
            index++
        }
        row += cell.toString()
        if (row.any { it.isNotBlank() }) output += row.toList()
        return output
    }

    private fun normalizeHeader(value: String) =
        value.removePrefix("\uFEFF").trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")

    private fun parseDate(value: String): LocalDate? {
        for (pattern in listOf("dd/MM/yy", "dd/MM/yyyy", "yyyy-MM-dd")) {
            try {
                return LocalDate.parse(value.trim(), DateTimeFormatter.ofPattern(pattern, Locale.UK))
            } catch (_: DateTimeParseException) { }
        }
        return null
    }

    private fun parseEventDate(value: String): LocalDate? {
        if (value.length >= 10) {
            runCatching { LocalDate.parse(value.take(10), DateTimeFormatter.ISO_LOCAL_DATE) }
                .getOrNull()?.let { return it }
        }
        return parseDate(value)
    }

    private fun normalizeTeam(value: String) =
        value.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")

    private fun teamMatches(a: String, b: String): Boolean {
        val left = normalizeTeam(a)
        val right = normalizeTeam(b)
        if (left == right) return true
        val aliases = listOf(
            setOf("manchesterunited", "manutd", "manunited"),
            setOf("manchestercity", "mancity"),
            setOf("tottenhamhotspur", "tottenham", "spurs"),
            setOf("wolverhamptonwanderers", "wolves"),
            setOf("nottinghamforest", "nottmforest", "nottforest")
        )
        return aliases.any { left in it && right in it }
    }

    private data class TeamMatch(
        val date: LocalDate, val home: String, val away: String,
        val homeGoals: Int, val awayGoals: Int, val result: String
    )

    private fun recentForm(rows: List<Map<String, String>>, team: String, before: LocalDate): List<TeamMatch> =
        rows.mapNotNull { row ->
            val played = parseDate(row["date"].orEmpty()) ?: return@mapNotNull null
            if (!played.isBefore(before)) return@mapNotNull null
            val homeName = row["hometeam"].orEmpty()
            val awayName = row["awayteam"].orEmpty()
            val isHome = teamMatches(homeName, team)
            val isAway = teamMatches(awayName, team)
            if (!isHome && !isAway) return@mapNotNull null
            val homeGoals = row["fthg"]?.toDoubleOrNull()?.toInt() ?: return@mapNotNull null
            val awayGoals = row["ftag"]?.toDoubleOrNull()?.toInt() ?: return@mapNotNull null
            val fullTimeResult = row["ftr"].orEmpty().uppercase(Locale.ROOT)
            val result = if (isHome) {
                when (fullTimeResult) { "H" -> "W"; "D" -> "D"; else -> "L" }
            } else {
                when (fullTimeResult) { "A" -> "W"; "D" -> "D"; else -> "L" }
            }
            TeamMatch(played, homeName, awayName, homeGoals, awayGoals, result)
        }.sortedByDescending { it.date }.take(5).reversed()

    private fun formatForm(team: String, matches: List<TeamMatch>): String {
        val wins = matches.count { it.result == "W" }
        val draws = matches.count { it.result == "D" }
        val losses = matches.count { it.result == "L" }
        val detail = matches.joinToString("; ") {
            "\${it.date}: \${it.home} \${it.homeGoals}-\${it.awayGoals} \${it.away} (\${it.result})"
        }
        return "$team previous \${matches.size} matches: $detail. Form: \${wins}W-\${draws}D-\${losses}L."
    }
}
