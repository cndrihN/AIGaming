package com.cndrih.aigaming

import com.cndrih.aigaming.domain.CanonicalEventResult
import com.cndrih.aigaming.domain.CanonicalEventStatus
import com.cndrih.aigaming.domain.CanonicalResultValidator
import com.cndrih.aigaming.domain.CanonicalSportEvent
import com.cndrih.aigaming.domain.EventParticipant
import com.cndrih.aigaming.domain.ParticipantResult
import org.junit.Assert.assertThrows
import org.junit.Test

class CanonicalSportEventTest {
    private val event = CanonicalSportEvent(
        eventId = "provider:event-1",
        sportId = "football",
        competitionId = "league-1",
        seasonId = "2026",
        eventName = "Home vs Away",
        startsAtEpochMs = 1_800_000_000_000L,
        status = CanonicalEventStatus.SCHEDULED,
        participants = listOf(
            EventParticipant("home", "Home", "home"),
            EventParticipant("away", "Away", "away")
        ),
        venue = null,
        round = null,
        format = null,
        providerId = "provider",
        providerEventId = "event-1",
        sourceUpdatedAtEpochMs = 1_800_000_000_000L,
        retrievedAtEpochMs = 1_800_000_010_000L
    )

    @Test
    fun validatesFinishedResultParticipantsAgainstCanonicalEvent() {
        val result = CanonicalEventResult(
            resultId = "final-1",
            status = CanonicalEventStatus.FINISHED,
            participants = listOf(
                ParticipantResult("home", "2", 1, true),
                ParticipantResult("away", "1", 2, false)
            ),
            sourceId = "licensed-results-feed",
            observedAtEpochMs = 1_800_100_000_000L
        )
        CanonicalResultValidator.validate(event, result)
    }

    @Test
    fun rejectsResultForParticipantNotInEvent() {
        val result = CanonicalEventResult(
            resultId = "final-2",
            status = CanonicalEventStatus.FINISHED,
            participants = listOf(ParticipantResult("other", "3", 1, true)),
            sourceId = "feed",
            observedAtEpochMs = 1_800_100_000_000L
        )
        assertThrows(IllegalArgumentException::class.java) {
            CanonicalResultValidator.validate(event, result)
        }
    }

    @Test
    fun rejectsLiveEventAsSettledResult() {
        val result = CanonicalEventResult(
            resultId = "partial-1",
            status = CanonicalEventStatus.LIVE,
            participants = listOf(
                ParticipantResult("home", "1"),
                ParticipantResult("away", "0")
            ),
            sourceId = "feed",
            observedAtEpochMs = 1_800_100_000_000L
        )
        assertThrows(IllegalArgumentException::class.java) {
            CanonicalResultValidator.validate(event, result)
        }
    }
}
