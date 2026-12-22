package com.cndrih.aigaming.domain

import com.cndrih.aigaming.data.LicensedHistoricalEvent

/**
 * Converts only verified, finished football results with unambiguous participant and competition
 * identities into the existing Poisson history contract. No name is used as model identity.
 */
object VerifiedFootballHistoryMapper {
    fun map(
        item: LicensedHistoricalEvent,
        aliases: EntityAliasMatcher
    ): HistoricalFootballMatch? {
        val event = item.event
        val result = item.result
        if (event.sportId != "football" || event.status != CanonicalEventStatus.FINISHED ||
            result.status != CanonicalEventStatus.FINISHED
        ) return null

        val providerId = event.providerId
        val competitionProviderId = event.competitionId ?: return null
        val competition = aliases.resolve(
            AliasEntityType.COMPETITION,
            providerId,
            competitionProviderId,
            competitionProviderId
        ) as? AliasResolution.Matched ?: return null

        val home = event.participants.singleOrNull { it.role.equals("home", true) } ?: return null
        val away = event.participants.singleOrNull { it.role.equals("away", true) } ?: return null
        val homeMatch = aliases.resolve(
            AliasEntityType.PARTICIPANT, providerId, home.providerIds[providerId], home.name
        ) as? AliasResolution.Matched ?: return null
        val awayMatch = aliases.resolve(
            AliasEntityType.PARTICIPANT, providerId, away.providerIds[providerId], away.name
        ) as? AliasResolution.Matched ?: return null
        if (homeMatch.canonicalId == awayMatch.canonicalId) return null

        val resultsById = result.participants.associateBy { it.participantId }
        val homeScore = resultsById[home.participantId]?.score?.toIntOrNull() ?: return null
        val awayScore = resultsById[away.participantId]?.score?.toIntOrNull() ?: return null
        if (homeScore < 0 || awayScore < 0) return null

        return HistoricalFootballMatch(
            providerEventId = "${providerId}:${event.providerEventId}",
            competitionId = competition.canonicalId,
            seasonId = event.seasonId?.takeIf { it.isNotBlank() } ?: return null,
            homeTeamId = homeMatch.canonicalId,
            awayTeamId = awayMatch.canonicalId,
            homeGoals = homeScore,
            awayGoals = awayScore,
            status = "finished",
            playedAtEpochMs = event.startsAtEpochMs,
            retrievedAtEpochMs = event.retrievedAtEpochMs
        )
    }
}
