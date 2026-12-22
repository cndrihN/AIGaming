package com.cndrih.aigaming

import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test

class SportHistoryFeatureAdapterTest {
    private fun record(
        sportId: String,
        eventId: String,
        metrics: Map<String, Double>,
        startsAt: Long = 1_800_000_000_000L,
        retrievedAt: Long = startsAt + 10_000L,
        competition: String = "competition",
        season: String = "2026"
    ) = VerifiedSportHistoryRecord(
        eventId = eventId,
        sportId = sportId,
        canonicalCompetitionId = competition,
        seasonId = season,
        participants = listOf(
            VerifiedSportParticipantResult("a", "home", "1", null, true, "finished", metrics),
            VerifiedSportParticipantResult("b", "away", "0", null, false, "finished", metrics.mapValues { it.value * 0.9 })
        ),
        venue = null, round = "R1", format = "standard", providerId = "licensed",
        providerEventId = eventId, sourceId = "licensed",
        sourceUpdatedAtEpochMs = startsAt + 5_000L, retrievedAtEpochMs = retrievedAt,
        resultObservedAtEpochMs = retrievedAt, ageMinutesAtRetrieval = 1,
        startsAtEpochMs = startsAt, eventName = "A vs B"
    )

    @Test
    fun everyNonFootballNonVirtualSportHasASportSpecificMetricProfile() {
        val expected = SportRegistry.all.filter { it.categoryType == SportCategoryType.SPORT }
            .map { it.id }.filterNot { it == "football" || it == "virtual-sports" }.toSet()
        assertEquals(expected, SportHistoryFeatureAdapter.supportedSportIds())
    }

    @Test
    fun buildsStrictCompetitionSeasonAndPreKickoffParticipantFeatures() {
        val sport = "basketball"
        val values = SportHistoryFeatureAdapter.profileFor(sport).requiredMetricKeys.associateWith { 12.0 }
        val prior = record(sport, "prior", values, startsAt = 1_799_000_000_000L, retrievedAt = 1_799_000_010_000L)
        val futureEvent = record(sport, "future-event", values, startsAt = 1_800_100_000_000L, retrievedAt = 1_800_100_010_000L)
        val lateData = record(sport, "late-data", values, startsAt = 1_799_000_100_000L, retrievedAt = 1_800_000_300_000L)
        val wrongCompetition = record(sport, "wrong-comp", values, startsAt = 1_799_000_000_000L, retrievedAt = 1_799_000_010_000L, competition = "other")
        val snapshot = SportHistoryFeatureAdapter.build(
            listOf(prior, futureEvent, lateData, wrongCompetition),
            sport, "competition", "2026", 1_800_000_200_000L
        )
        assertEquals(1, snapshot.completeEventCount)
        assertEquals(1, snapshot.backtestEligibleEventCount)
        assertEquals(12.0, snapshot.participants.first { it.participantId == "a" }.meanMetrics.values.first(), 1e-9)
    }

    @Test
    fun refusesToInventMissingProviderMetrics() {
        val required = SportHistoryFeatureAdapter.profileFor("cricket").requiredMetricKeys
        val partial = required.drop(1).associateWith { 10.0 }
        val input = record("cricket", "missing", partial, startsAt = 1_799_000_000_000L, retrievedAt = 1_799_000_010_000L)
        val error = assertThrows(IllegalArgumentException::class.java) {
            SportHistoryFeatureAdapter.build(listOf(input), "cricket", "competition", "2026", 1_800_000_000_000L)
        }
        assertTrue(error.message!!.contains("complete"))
    }
}
