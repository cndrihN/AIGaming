package com.cndrih.aigaming.domain

data class VerifiedSportParticipantResult(
    val canonicalParticipantId: String,
    val role: String,
    val score: String?,
    val rank: Int?,
    val isWinner: Boolean?,
    val status: String?,
    val metrics: Map<String, Double>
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
    val ageMinutesAtRetrieval: Long,
    val startsAtEpochMs: Long,
    val eventName: String
) {
    init {
        require(eventId.isNotBlank() && sportId.isNotBlank() && providerId.isNotBlank())
        require(providerEventId.isNotBlank() && sourceId.isNotBlank() && eventName.isNotBlank())
        require(participants.size >= 2)
        require(participants.map { it.canonicalParticipantId }.toSet().size == participants.size)
        require(participants.all { it.canonicalParticipantId.isNotBlank() && it.role.isNotBlank() })
        require(participants.all { participant ->
            participant.metrics.all { (key, value) ->
                key.matches(Regex("[A-Za-z][A-Za-z0-9_]{0,63}")) && value.isFinite()
            }
        })
        require(sourceUpdatedAtEpochMs > 0 && retrievedAtEpochMs > 0 && resultObservedAtEpochMs > 0)
        require(startsAtEpochMs > 0 && ageMinutesAtRetrieval >= 0)
    }
}

/** Exact-alias-only mapper for finished, attributed multi-sport results. */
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
                    canonicalParticipantId = resolved.canonicalId,
                    role = participant.role,
                    score = resultParticipant.score,
                    rank = resultParticipant.rank,
                    isWinner = resultParticipant.isWinner,
                    status = resultParticipant.status,
                    metrics = resultParticipant.metrics
                )
                else -> return null
            }
        }
        if (resolvedParticipants.size < 2) return null
        val ageMinutes = ((event.retrievedAtEpochMs - event.sourceUpdatedAtEpochMs).coerceAtLeast(0L) / 60_000L)
        return VerifiedSportHistoryRecord(
            eventId = event.eventId,
            sportId = event.sportId,
            canonicalCompetitionId = competition,
            seasonId = event.seasonId,
            participants = resolvedParticipants,
            venue = event.venue,
            round = event.round,
            format = event.format,
            providerId = event.providerId,
            providerEventId = event.providerEventId,
            sourceId = result.sourceId,
            sourceUpdatedAtEpochMs = event.sourceUpdatedAtEpochMs,
            retrievedAtEpochMs = event.retrievedAtEpochMs,
            resultObservedAtEpochMs = result.observedAtEpochMs,
            ageMinutesAtRetrieval = ageMinutes,
            startsAtEpochMs = event.startsAtEpochMs,
            eventName = event.eventName
        )
    }
}
