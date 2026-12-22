package com.cndrih.aigaming

import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test

class VerifiedSportHistoryMapperTest {
    private fun event(status: CanonicalEventStatus = CanonicalEventStatus.FINISHED) = CanonicalSportEvent(
        eventId = "evt-1",
        sportId = "cricket",
        competitionId = "comp-provider",
        seasonId = "2026",
        eventName = "Team A v Team B",
        startsAtEpochMs = 1_800_000_000_000L,
        status = status,
        participants = listOf(
            EventParticipant("p1", "Team A", "home", mapOf("licensed" to "ta")),
            EventParticipant("p2", "Team B", "away", mapOf("licensed" to "tb"))
        ),
        venue = "Ground",
        round = "Final",
        format = "T20",
        providerId = "licensed",
        providerEventId = "p-event-1",
        sourceUpdatedAtEpochMs = 1_800_000_100_000L,
        retrievedAtEpochMs = 1_800_000_160_000L
    )

    private fun aliases() = EntityAliasMatcher(listOf(
        EntityAlias(AliasEntityType.PARTICIPANT, "team-a", "Team A", setOf("A"), mapOf("licensed" to "ta")),
        EntityAlias(AliasEntityType.PARTICIPANT, "team-b", "Team B", setOf("B"), mapOf("licensed" to "tb")),
        EntityAlias(AliasEntityType.COMPETITION, "comp-1", "Premier T20", setOf("Premier League"), mapOf("licensed" to "comp-provider"))
    ))

    private fun item(status: CanonicalEventStatus = CanonicalEventStatus.FINISHED) =
        LicensedHistoricalEvent(
            event(status),
            CanonicalEventResult(
                "r1", status,
                listOf(
                    ParticipantResult(
                        participantId = "p1", score = "170/6", isWinner = true,
                        metrics = mapOf("attack_points_per_22_entry" to 5.2)
                    ),
                    ParticipantResult(
                        participantId = "p2", score = "165/8", isWinner = false,
                        metrics = mapOf("entries_per_match" to 10.0)
                    )
                ),
                "finished", "licensed", 1_800_000_170_000L
            )
        )

    @Test
    fun mapsFinishedMultiSportResultsWithSourceFreshnessRolesAndNumericMetrics() {
        val record = VerifiedSportHistoryMapper.map(item(), aliases())!!
        assertEquals("cricket", record.sportId)
        assertEquals("team-a", record.participants[0].canonicalParticipantId)
        assertEquals("home", record.participants[0].role)
        assertEquals("comp-1", record.canonicalCompetitionId)
        assertEquals("licensed", record.sourceId)
        assertEquals(1L, record.ageMinutesAtRetrieval)
        assertEquals(5.2, record.participants[0].metrics["attack_points_per_22_entry"]!!, 1e-9)
        assertEquals(10.0, record.participants[1].metrics["entries_per_match"]!!, 1e-9)
    }

    @Test
    fun rejectsUnfinishedEvents() {
        assertNull(VerifiedSportHistoryMapper.map(item(CanonicalEventStatus.SCHEDULED), aliases()))
    }

    @Test
    fun rejectsUnmatchedParticipants() {
        assertNull(VerifiedSportHistoryMapper.map(item(), EntityAliasMatcher(emptyList())))
    }

    @Test
    fun rejectsMissingCompetitionAlias() {
        val participantsOnly = listOf(
            EntityAlias(AliasEntityType.PARTICIPANT, "team-a", "Team A", emptySet(), mapOf("licensed" to "ta")),
            EntityAlias(AliasEntityType.PARTICIPANT, "team-b", "Team B", emptySet(), mapOf("licensed" to "tb"))
        )
        assertNull(VerifiedSportHistoryMapper.map(item(), EntityAliasMatcher(participantsOnly)))
    }
}
