package com.cndrih.aigaming

import com.cndrih.aigaming.domain.RugbyUnionHistoryInputFactory
import com.cndrih.aigaming.domain.VerifiedSportHistoryRecord
import com.cndrih.aigaming.domain.VerifiedSportParticipantResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RugbyUnionHistoryInputFactoryTest {
    private fun record(id: String, homeId: String, awayId: String, retrievedAt: Long = 1_800_000_000_000L) =
        VerifiedSportHistoryRecord(
            eventId = id, sportId = "rugby-union", canonicalCompetitionId = "super-rugby", seasonId = "2026",
            participants = listOf(
                VerifiedSportParticipantResult(
                    canonicalParticipantId = homeId, role = "home", score = "28", rank = null,
                    isWinner = null, status = "finished",
                    metrics = mapOf(
                        "attack_points_per_22_entry" to 4.0,
                        "defence_points_allowed_per_22_entry" to 3.0,
                        "entries_per_match" to 9.0,
                        "set_piece_points_adjustment" to 1.0
                    )
                ),
                VerifiedSportParticipantResult(
                    canonicalParticipantId = awayId, role = "away", score = "21", rank = null,
                    isWinner = null, status = "finished",
                    metrics = mapOf(
                        "attack_points_per_22_entry" to 3.5,
                        "defence_points_allowed_per_22_entry" to 4.5,
                        "entries_per_match" to 8.0
                    )
                )
            ),
            venue = "Stadium", round = "Round 1", format = "15s", providerId = "licensed",
            providerEventId = id, sourceId = "licensed", sourceUpdatedAtEpochMs = retrievedAt - 60_000L,
            retrievedAtEpochMs = retrievedAt, resultObservedAtEpochMs = retrievedAt,
            ageMinutesAtRetrieval = 1, startsAtEpochMs = retrievedAt - 86_400_000L, eventName = "A v B"
        )

    @Test
    fun derivesRugbyFeaturesOnlyFromRoleMatchedLicensedMetrics() {
        val snapshot = RugbyUnionHistoryInputFactory.create(
            "team-a", "team-b", "Team A", "Team B",
            listOf(
                record("one", "team-a", "team-b"),
                record("two", "team-a", "team-b", 1_800_100_000_000L).let { previous ->
                    previous.copy(participants = listOf(
                        previous.participants[0].copy(role = "away"),
                        previous.participants[1].copy(role = "home")
                    ))
                }
            ),
            1_800_100_060_000L, "super-rugby", "2026"
        )
        assertEquals(4.0, snapshot.input.homeAttackPointsPer22Entry, 1e-9)
        assertEquals(3.0, snapshot.input.homeDefencePointsAllowedPer22Entry, 1e-9)
        assertEquals(3.5, snapshot.input.awayAttackPointsPer22Entry, 1e-9)
        assertEquals(4.5, snapshot.input.awayDefencePointsAllowedPer22Entry, 1e-9)
        assertEquals(8.5, snapshot.input.expected22EntriesPerTeam, 1e-9)
        assertEquals(1.0, snapshot.input.homeSetPiecePointsAdjustment, 1e-9)
        assertEquals(2, snapshot.input.homeMatchesUsed)
        assertEquals(2, snapshot.input.awayMatchesUsed)
        assertEquals(1, snapshot.input.dataAgeMinutes)
    }

    @Test
    fun refusesToInfer22EntryMetricsFromScoresAlone() {
        val original = record("one", "team-a", "team-b")
        val noStats = original.copy(participants = original.participants.map { it.copy(metrics = emptyMap()) })
        assertThrows(IllegalArgumentException::class.java) {
            RugbyUnionHistoryInputFactory.create(
                "team-a", "team-b", "Team A", "Team B", listOf(noStats),
                1_800_000_060_000L, "super-rugby", "2026"
            )
        }
    }

    @Test
    fun excludesHistoryAfterSelectedFixtureKickoff() {
        val earlier = record("earlier", "team-a", "team-b").copy(
            startsAtEpochMs = 1_799_000_000_000L
        )
        val later = record("later", "team-a", "team-b").copy(
            startsAtEpochMs = 1_800_000_500_000L
        )
        val retrievedAfterKickoff = record("late-data", "team-a", "team-b").copy(
            startsAtEpochMs = 1_799_000_000_000L,
            sourceUpdatedAtEpochMs = 1_800_000_450_000L,
            retrievedAtEpochMs = 1_800_000_500_000L
        )
        val snapshot = RugbyUnionHistoryInputFactory.create(
            "team-a", "team-b", "Team A", "Team B",
            listOf(earlier, later, retrievedAfterKickoff),
            asOfEpochMs = 1_800_001_000_000L,
            eventStartAtEpochMs = 1_800_000_400_000L,
            competitionId = "super-rugby",
            seasonId = "2026"
        )
        assertEquals(1, snapshot.input.homeMatchesUsed)
        assertEquals(1, snapshot.input.awayMatchesUsed)
    }

    @Test
    fun refusesToMixCompetitionsOrSeasons() {
        val other = record("other", "team-a", "team-b").copy(seasonId = "2025")
        assertThrows(IllegalArgumentException::class.java) {
            RugbyUnionHistoryInputFactory.create(
                "team-a", "team-b", "Team A", "Team B",
                listOf(record("one", "team-a", "team-b"), other), 1_800_000_060_000L
            )
        }
    }
}
