package com.cndrih.aigaming.domain

data class VerifiedSportParticipantResult(
    val canonicalParticipantId: String,
    val score: String?,
    val rank: Int?,
    val isWinner: Boolean?,
    val status: String?
)

data class VerifiedSportHistoryRecord(
    val eventId: String,
    val sportId: String,
    val canonicalCompetitionId: String?,
    val seasonId: String?,
    val participants: List<VerifiedSportParticipantResult>,
    val venue: String?,
    val round: String?,
    val format: String?,
    val providerId: String,
    val providerEventId: String,
    val sourceId: String,
    val sourceUpdatedAtEpochMs: Long,
    val retrievedAtEpochMs: Long,
    val resultObservedAtEpochMs: Long,
    val ageMinutesAtRetrieval: Long
) {
    init {
        require(eventId.isNotBlank() && sportId.isNotBlank() && providerId.isNotBlank())
        require(providerEventId.isNotBlank() && sourceId.isNotBlank())
        require(participants.size >= 2)
        require(participants.map { it.canonicalParticipantId }.toSet().size == participants.size)
        require(sourceUpdatedAtEpochMs > 0 && retrievedAtEpochMs > 0 && resultObservedAtEpochMs > 0)
        require(ageMinutesAtRetrieval >= 0)
    }
}

/**
 * Converts only finished, provider-attributed canonical results whose participants and
 * competition (when supplied) resolve through exact, reviewed aliases. No fuzzy joins.
 */
object VerifiedSportHistoryMapper {
    fun map(item: LicensedHistoricalEvent, aliases: EntityAliasMatcher): VerifiedSportHistoryRecord? {
        val event = item.event
        val result = item.result
        if (event.status != CanonicalEventStatus.FINISHED || result.status != CanonicalEventStatus.FINISHED) return null
        if (result.sourceId.isBlank() || result.observedAtEpochMs <= 0) return null
        CanonicalResultValidator.validate(event, result)

        val competition = event.competitionId?.let { providerCompetitionId ->
            when (val resolved = aliases.resolve(AliasEntityType.COMPETITION, event.providerId, providerCompetitionId, providerCompetitionId)) {
                is AliasResolution.Matched -> resolved.canonicalId
                else -> return null
            }
        }
        val eventParticipants = event.participants.associateBy { it.participantId }
        val resolvedParticipants = result.participants.map { resultParticipant ->
            val participant = eventParticipants[resultParticipant.participantId] ?: return null
            val providerParticipantId = participant.providerIds[event.providerId]
            when (val resolved = aliases.resolve(AliasEntityType.PARTICIPANT, event.providerId, providerParticipantId, participant.name)) {
                is AliasResolution.Matched -> VerifiedSportParticipantResult(
                    resolved.canonicalId, resultParticipant.score, resultParticipant.rank,
                    resultParticipant.isWinner, resultParticipant.status
                )
                else -> return null
            }
        }
        if (resolvedParticipants.size < 2) return null
        val ageMinutes = ((event.retrievedAtEpochMs - event.sourceUpdatedAtEpochMs).coerceAtLeast(0L) / 60_000L)
        return VerifiedSportHistoryRecord(
            event.eventId, event.sportId, competition, event.seasonId, resolvedParticipants,
            event.venue, event.round, event.format, event.providerId, event.providerEventId,
            result.sourceId, event.sourceUpdatedAtEpochMs, event.retrievedAtEpochMs,
            result.observedAtEpochMs, ageMinutes
        )
    }
}
