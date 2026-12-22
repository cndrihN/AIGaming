package com.cndrih.aigaming.domain

enum class CanonicalEventStatus { SCHEDULED, LIVE, FINISHED, CANCELLED, POSTPONED, UNKNOWN }
enum class CanonicalSettlement { WIN, LOSS, PUSH, VOID, HALF_WIN, HALF_LOSS, PENDING }

data class EventParticipant(
    val participantId: String,
    val name: String,
    val role: String = "competitor",
    val providerIds: Map<String, String> = emptyMap()
) {
    init {
        require(participantId.isNotBlank() && name.isNotBlank()) { "Participant ID and name are required." }
        require(providerIds.all { it.key.isNotBlank() && it.value.isNotBlank() }) {
            "Participant provider IDs cannot be blank."
        }
    }
}

data class ParticipantResult(
    val participantId: String,
    val score: String? = null,
    val rank: Int? = null,
    val isWinner: Boolean? = null,
    val status: String? = null,
    /** Numeric, provider-attributed event features such as rugby 22-entry performance rates. */
    val metrics: Map<String, Double> = emptyMap()
) {
    init {
        require(participantId.isNotBlank()) { "Result participant ID is required." }
        require(rank == null || rank > 0) { "Participant rank must be positive." }
        require(metrics.all { (key, value) ->
            key.matches(Regex("[A-Za-z][A-Za-z0-9_]{0,63}")) && value.isFinite()
        }) { "Participant metrics must have safe keys and finite numeric values." }
    }
}

data class CanonicalEventResult(
    val resultId: String,
    val status: CanonicalEventStatus,
    val participants: List<ParticipantResult>,
    val summary: String? = null,
    val sourceId: String,
    val observedAtEpochMs: Long
) {
    init {
        require(resultId.isNotBlank() && sourceId.isNotBlank()) { "Result and source IDs are required." }
        require(observedAtEpochMs > 0L) { "Result observation timestamp is required." }
        require(participants.isNotEmpty()) { "At least one participant result is required." }
        require(participants.map { it.participantId }.toSet().size == participants.size) {
            "Result participant IDs must be unique."
        }
    }
}

data class CanonicalSportEvent(
    val eventId: String,
    val sportId: String,
    val competitionId: String?,
    val seasonId: String?,
    val eventName: String,
    val startsAtEpochMs: Long,
    val status: CanonicalEventStatus,
    val participants: List<EventParticipant>,
    val venue: String?,
    val round: String?,
    val format: String?,
    val providerId: String,
    val providerEventId: String,
    val sourceUpdatedAtEpochMs: Long,
    val retrievedAtEpochMs: Long,
    val metadataJson: String = "{}"
) {
    init {
        require(eventId.isNotBlank() && sportId.isNotBlank() && eventName.isNotBlank()) {
            "Canonical event ID, sport ID and event name are required."
        }
        require(providerId.isNotBlank() && providerEventId.isNotBlank()) {
            "Provider and provider event IDs are required."
        }
        require(startsAtEpochMs > 0L && sourceUpdatedAtEpochMs > 0L && retrievedAtEpochMs > 0L) {
            "Event timestamps must be positive epoch milliseconds."
        }
        require(participants.size >= 2) { "A canonical sports event must have at least two participants." }
        require(participants.map { it.participantId }.toSet().size == participants.size) {
            "Event participant IDs must be unique."
        }
    }
}

object CanonicalResultValidator {
    fun validate(event: CanonicalSportEvent, result: CanonicalEventResult) {
        val eventParticipantIds = event.participants.map { it.participantId }.toSet()
        require(result.participants.all { it.participantId in eventParticipantIds }) {
            "Result contains a participant that does not belong to this event."
        }
        require(result.status == CanonicalEventStatus.FINISHED || result.status == CanonicalEventStatus.UNKNOWN) {
            "A settled result must describe a finished event or an explicitly unknown status."
        }
    }
}

/** A provider-verified event/result pair admitted by the licensed ingestion gateway. */
data class LicensedHistoricalEvent(
    val event: CanonicalSportEvent,
    val result: CanonicalEventResult
)
