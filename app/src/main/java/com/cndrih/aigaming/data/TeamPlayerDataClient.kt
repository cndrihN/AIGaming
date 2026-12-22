package com.cndrih.aigaming.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit

data class TeamProfile(
    val id: String,
    val name: String,
    val shortName: String?,
    val logoUrl: String?,
    val competition: String?,
    val country: String?,
    val rank: Int?,
    val form: String?,
    val played: Int?,
    val wins: Int?,
    val draws: Int?,
    val losses: Int?,
    val points: Int?,
    val updatedAtEpochMs: Long
)

data class PlayerSeasonHistory(
    val season: String,
    val team: String?,
    val appearances: Int?,
    val goals: Int?,
    val assists: Int?,
    val minutes: Int?,
    val from: String?,
    val to: String?
)

data class PlayerProfile(
    val id: String,
    val teamId: String,
    val name: String,
    val position: String?,
    val number: Int?,
    val avatarUrl: String?,
    val nationality: String?,
    val age: Int?,
    val dateOfBirth: String?,
    val heightCm: Int?,
    val weightKg: Int?,
    val appearances: Int?,
    val goals: Int?,
    val assists: Int?,
    val minutesPlayed: Int?,
    val availability: String?,
    val history: List<PlayerSeasonHistory>,
    val updatedAtEpochMs: Long
)

data class TeamPlayerSnapshot<T>(
    val sourceName: String,
    val retrievedAtEpochMs: Long,
    val records: List<T>
)

/**
 * Normalized, licensed team and squad feed adapter.
 *
 * GET /teams?sport={providerSportCode}
 * GET /players?sport={providerSportCode}&teamId={providerTeamId}
 * The provider must return sourceName, retrievedAt and teams/players arrays.
 */
class TeamPlayerDataClient(
    private val teamsPath: String = "/teams",
    private val playersPath: String = "/players",
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(40, TimeUnit.SECONDS)
        .build()
) {
    init {
        require(teamsPath.startsWith("/") && !teamsPath.contains("://"))
        require(playersPath.startsWith("/") && !playersPath.contains("://"))
    }

    suspend fun fetchTeams(profile: SportsProviderProfile, apiKey: String?, sport: String): TeamPlayerSnapshot<TeamProfile> =
        fetch(profile, apiKey, teamsPath, sport, null, "teams", ::parseTeam)

    suspend fun fetchPlayers(
        profile: SportsProviderProfile,
        apiKey: String?,
        sport: String,
        teamId: String
    ): TeamPlayerSnapshot<PlayerProfile> {
        require(teamId.isNotBlank()) { "Select a team before loading its squad." }
        return fetch(profile, apiKey, playersPath, sport, teamId, "players", ::parsePlayer)
    }

    private suspend fun <T> fetch(
        profile: SportsProviderProfile,
        apiKey: String?,
        path: String,
        sport: String,
        teamId: String?,
        arrayName: String,
        parser: (JSONObject, Long) -> T
    ): TeamPlayerSnapshot<T> = withContext(Dispatchers.IO) {
        val base = profile.baseUrl.trimEnd('/') + path
        val endpoint = base.toHttpUrlOrNull() ?: throw IllegalArgumentException("The team/player endpoint URL is invalid.")
        val url = endpoint.newBuilder().addQueryParameter("sport", sport)
            .apply { if (!teamId.isNullOrBlank()) addQueryParameter("teamId", teamId) }.build()
        val builder = Request.Builder().url(url).get().header("Accept", "application/json")
        if (!apiKey.isNullOrBlank()) builder.header(profile.apiKeyHeader, profile.apiKeyPrefix + apiKey)
        http.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException("Team/player provider returned HTTP ${response.code}: ${detail?.take(160) ?: "Request failed"}")
            }
            val root = runCatching { JSONObject(body) }
                .getOrElse { throw IllegalStateException("Team/player provider response was not valid JSON.") }
            val retrieved = parseTimestamp(root.optString("retrievedAt")) ?: System.currentTimeMillis()
            val rows = root.optJSONArray(arrayName)
                ?: throw IllegalStateException("Expected a normalized '$arrayName' array.")
            val parsed = (0 until rows.length()).map { parser(rows.getJSONObject(it), retrieved) }
            TeamPlayerSnapshot(
                sourceName = root.optString("sourceName").takeIf { it.isNotBlank() && it != "null" } ?: profile.name,
                retrievedAtEpochMs = retrieved,
                records = parsed
            )
        }
    }

    companion object {
        internal fun parseTeam(json: JSONObject, retrievedAt: Long): TeamProfile {
            val id = required(json, "id")
            return TeamProfile(
                id = id, name = required(json, "name"),
                shortName = optional(json, "shortName"), logoUrl = safeUrl(optional(json, "logoUrl")),
                competition = optional(json, "competition"), country = optional(json, "country"),
                rank = positiveOrNull(json, "rank"), form = optional(json, "form"),
                played = nonNegativeOrNull(json, "played"), wins = nonNegativeOrNull(json, "wins"),
                draws = nonNegativeOrNull(json, "draws"), losses = nonNegativeOrNull(json, "losses"),
                points = nonNegativeOrNull(json, "points"),
                updatedAtEpochMs = parseTimestamp(json.optString("updatedAt")) ?: retrievedAt
            )
        }

        internal fun parsePlayer(json: JSONObject, retrievedAt: Long): PlayerProfile {
            val historyJson = json.optJSONArray("history") ?: JSONArray()
            val history = (0 until historyJson.length()).map { index ->
                val row = historyJson.getJSONObject(index)
                PlayerSeasonHistory(
                    season = required(row, "season"), team = optional(row, "team"),
                    appearances = nonNegativeOrNull(row, "appearances"), goals = nonNegativeOrNull(row, "goals"),
                    assists = nonNegativeOrNull(row, "assists"), minutes = nonNegativeOrNull(row, "minutes"),
                    from = optional(row, "from"), to = optional(row, "to")
                )
            }
            return PlayerProfile(
                id = required(json, "id"), teamId = required(json, "teamId"), name = required(json, "name"),
                position = optional(json, "position"), number = positiveOrNull(json, "number"),
                avatarUrl = safeUrl(optional(json, "avatarUrl")), nationality = optional(json, "nationality"),
                age = positiveOrNull(json, "age"), dateOfBirth = optional(json, "dateOfBirth"),
                heightCm = positiveOrNull(json, "heightCm"), weightKg = positiveOrNull(json, "weightKg"),
                appearances = nonNegativeOrNull(json, "appearances"), goals = nonNegativeOrNull(json, "goals"),
                assists = nonNegativeOrNull(json, "assists"), minutesPlayed = nonNegativeOrNull(json, "minutesPlayed"),
                availability = optional(json, "availability"), history = history,
                updatedAtEpochMs = parseTimestamp(json.optString("updatedAt")) ?: retrievedAt
            )
        }

        private fun required(json: JSONObject, key: String): String =
            optional(json, key) ?: throw IllegalArgumentException("A team/player record is missing '$key'.")

        private fun optional(json: JSONObject, key: String): String? =
            json.optString(key).trim().takeIf { it.isNotEmpty() && it != "null" }

        private fun positiveOrNull(json: JSONObject, key: String): Int? =
            if (!json.has(key) || json.isNull(key)) null else json.optInt(key, -1).takeIf { it > 0 }

        private fun nonNegativeOrNull(json: JSONObject, key: String): Int? =
            if (!json.has(key) || json.isNull(key)) null else json.optInt(key, -1).takeIf { it >= 0 }

        private fun safeUrl(value: String?): String? =
            value?.takeIf { it.startsWith("https://") || it.startsWith("http://10.0.2.2") }

        private fun parseTimestamp(value: String?): Long? {
            if (value.isNullOrBlank() || value == "null") return null
            value.toLongOrNull()?.let { return it }
            return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
                ?: runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrNull()
        }
    }
}
