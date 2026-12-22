package com.cndrih.aigaming.data

import android.content.Context
import com.cndrih.aigaming.domain.HistoricalFootballMatch
import org.json.JSONArray
import org.json.JSONObject

data class CachedFootballHistory(
    val competitionId: String,
    val seasonId: String,
    val providerId: String,
    val retrievedAtEpochMs: Long,
    val matches: List<HistoricalFootballMatch>
)

/** Stores only alias-resolved, completed football matches for reproducible local model inputs. */
class FootballHistoryCacheStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("verified_football_history", Context.MODE_PRIVATE)

    fun save(
        competitionId: String,
        seasonId: String,
        providerId: String,
        retrievedAtEpochMs: Long,
        matches: List<HistoricalFootballMatch>
    ) {
        require(competitionId.isNotBlank() && seasonId.isNotBlank() && providerId.isNotBlank())
        val merged = (latest()?.matches.orEmpty().filterNot { old ->
            old.competitionId == competitionId && old.seasonId == seasonId && matches.any { it.providerEventId == old.providerEventId }
        } + matches).distinctBy { it.providerEventId }
        val payload = JSONArray().apply {
            merged.forEach { match ->
                put(JSONObject()
                    .put("eventId", match.providerEventId)
                    .put("competitionId", match.competitionId)
                    .put("seasonId", match.seasonId)
                    .put("homeTeamId", match.homeTeamId)
                    .put("awayTeamId", match.awayTeamId)
                    .put("homeGoals", match.homeGoals)
                    .put("awayGoals", match.awayGoals)
                    .put("status", match.status)
                    .put("playedAt", match.playedAtEpochMs)
                    .put("retrievedAt", match.retrievedAtEpochMs))
            }
        }
        preferences.edit()
            .putString("competition_id", competitionId)
            .putString("season_id", seasonId)
            .putString("provider_id", providerId)
            .putLong("retrieved_at", retrievedAtEpochMs)
            .putString("matches_json", payload.toString())
            .apply()
    }

    fun latest(): CachedFootballHistory? {
        val competition = preferences.getString("competition_id", null) ?: return null
        val season = preferences.getString("season_id", null) ?: return null
        val provider = preferences.getString("provider_id", null) ?: return null
        val retrievedAt = preferences.getLong("retrieved_at", 0L)
        val json = runCatching { JSONArray(preferences.getString("matches_json", "[]") ?: "[]") }
            .getOrElse { JSONArray() }
        val matches = (0 until json.length()).mapNotNull { index ->
            runCatching {
                val item = json.getJSONObject(index)
                HistoricalFootballMatch(
                    providerEventId = item.getString("eventId"),
                    competitionId = item.getString("competitionId"),
                    seasonId = item.getString("seasonId"),
                    homeTeamId = item.getString("homeTeamId"),
                    awayTeamId = item.getString("awayTeamId"),
                    homeGoals = item.getInt("homeGoals"),
                    awayGoals = item.getInt("awayGoals"),
                    status = item.getString("status"),
                    playedAtEpochMs = item.getLong("playedAt"),
                    retrievedAtEpochMs = item.getLong("retrievedAt")
                )
            }.getOrNull()
        }
        return CachedFootballHistory(competition, season, provider, retrievedAt, matches)
    }

    fun clear() = preferences.edit().clear().apply()
}
