package com.cndrih.aigaming.data

import com.cndrih.aigaming.domain.CanonicalEventStatus
import com.cndrih.aigaming.domain.CanonicalSportEvent
import com.cndrih.aigaming.domain.EventParticipant

/** Maps the provider's event schema into the sport-neutral canonical event contract. */
object OddsApiEventMapper {
    fun map(event: OddsApiEvent, retrievedAtEpochMs: Long): CanonicalSportEvent {
        val home = EventParticipant(
            participantId = event.id + ":home",
            name = event.homeTeam,
            role = "home",
            providerIds = mapOf("the-odds-api" to (event.id + ":home"))
        )
        val away = EventParticipant(
            participantId = event.id + ":away",
            name = event.awayTeam,
            role = "away",
            providerIds = mapOf("the-odds-api" to (event.id + ":away"))
        )
        val sportId = mapSportKey(event.sportKey)
        val metadata = JSONObjectQuote(event.sportKey, event.sportTitle)
        return CanonicalSportEvent(
            eventId = "the-odds-api:" + event.id,
            sportId = sportId,
            competitionId = event.sportKey,
            seasonId = null,
            eventName = event.homeTeam + " vs " + event.awayTeam,
            startsAtEpochMs = event.commenceTimeEpochMs,
            status = CanonicalEventStatus.SCHEDULED,
            participants = listOf(home, away),
            venue = null,
            round = null,
            format = null,
            providerId = "the-odds-api",
            providerEventId = event.id,
            sourceUpdatedAtEpochMs = event.bookmakers.mapNotNull { it.lastUpdateEpochMs }.maxOrNull()
                ?: retrievedAtEpochMs,
            retrievedAtEpochMs = retrievedAtEpochMs,
            metadataJson = metadata
        )
    }

    private fun JSONObjectQuote(sportKey: String, sportTitle: String): String {
        val safeKey = sportKey.replace("\\", "\\\\").replace("\"", "\\\"")
        val safeTitle = sportTitle.replace("\\", "\\\\").replace("\"", "\\\"")
        return "{\"providerSportKey\":\"" + safeKey + "\",\"providerSportTitle\":\"" + safeTitle + "\"}"
    }

    fun mapSportKey(key: String): String {
        val normalized = key.lowercase(java.util.Locale.US)
        return when {
            normalized.startsWith("soccer_") -> "football"
            normalized.startsWith("americanfootball_") -> "american-football"
            normalized.startsWith("aussierules_") -> "australian-rules"
            normalized.startsWith("baseball_") -> "baseball"
            normalized.startsWith("basketball_") -> "basketball"
            normalized.startsWith("cricket_") -> "cricket"
            normalized.startsWith("darts_") || normalized == "darts" -> "darts"
            normalized.startsWith("golf_") -> "golf"
            normalized.startsWith("handball_") -> "handball"
            normalized.startsWith("icehockey_") -> "ice-hockey"
            normalized.startsWith("mma_") -> "mma"
            normalized.startsWith("motorsport_") -> "motor-sports"
            normalized.startsWith("rugbyleague_") || normalized.startsWith("rugbyunion_") -> "rugby-union"
            normalized.startsWith("tabletennis_") -> "table-tennis"
            normalized.startsWith("tennis_") -> "tennis"
            normalized.startsWith("volleyball_") -> "volleyball"
            else -> "unmapped:" + normalized
        }
    }
}
