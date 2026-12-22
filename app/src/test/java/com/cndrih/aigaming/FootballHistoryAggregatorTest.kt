package com.cndrih.aigaming

import com.cndrih.aigaming.domain.FootballHistoryAggregator
import com.cndrih.aigaming.domain.HistoricalFootballMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FootballHistoryAggregatorTest {
    @Test
    fun aggregatesOnlyCompletedMatchesFromRequestedCompetitionAndSeason() {
        val matches = listOf(
            match("e1", "league-a", "2026", "A", "B", 2, 1),
            match("e2", "league-a", "2026", "B", "A", 0, 0),
            match("e3", "league-b", "2026", "A", "C", 5, 0),
            match("e4", "league-a", "2025", "A", "C", 4, 0),
            match("e5", "league-a", "2026", "A", "C", 9, 0, status = "scheduled"),
            match("e6", "league-a", "2026", "A", "C", 9, 0, playedAt = 2_000L)
        )
        val dataset = FootballHistoryAggregator.aggregate(
            matches = matches,
            competitionId = "league-a",
            seasonId = "2026",
            asOfEpochMs = 1_500L
        )
        assertEquals(2, dataset.matchCount)
        assertEquals(1.0, dataset.leagueBaseline.homeGoalsPerMatch, 1e-12)
        assertEquals(0.5, dataset.leagueBaseline.awayGoalsPerMatch, 1e-12)
        assertEquals(1, dataset.teams.getValue("A").home!!.matches)
        assertEquals(1, dataset.teams.getValue("A").away!!.matches)
        assertEquals(1, dataset.teams.getValue("B").home!!.matches)
        assertEquals(1, dataset.teams.getValue("B").away!!.matches)
        assertTrue(dataset.latestSourceRetrievalEpochMs > 0)
    }

    @Test
    fun teamWithoutVenueSpecificMatchesHasNullVenueStats() {
        val dataset = FootballHistoryAggregator.aggregate(
            listOf(match("e1", "league-a", "2026", "A", "B", 1, 0)),
            "league-a",
            "2026",
            1_500L
        )
        assertNull(dataset.teams.getValue("A").away)
        assertNull(dataset.teams.getValue("B").home)
    }

    @Test
    fun duplicateProviderEventsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            FootballHistoryAggregator.aggregate(
                listOf(
                    match("duplicate", "league-a", "2026", "A", "B", 1, 0),
                    match("duplicate", "league-a", "2026", "B", "A", 0, 1)
                ),
                "league-a",
                "2026",
                1_500L
            )
        }
    }

    @Test
    fun noCompletedRowsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            FootballHistoryAggregator.aggregate(
                listOf(match("e1", "league-a", "2026", "A", "B", 0, 0, status = "scheduled")),
                "league-a",
                "2026",
                1_500L
            )
        }
    }

    private fun match(
        id: String,
        competition: String,
        season: String,
        home: String,
        away: String,
        homeGoals: Int,
        awayGoals: Int,
        status: String = "finished",
        playedAt: Long = 1_000L
    ) = HistoricalFootballMatch(
        providerEventId = id,
        competitionId = competition,
        seasonId = season,
        homeTeamId = home,
        awayTeamId = away,
        homeGoals = homeGoals,
        awayGoals = awayGoals,
        status = status,
        playedAtEpochMs = playedAt,
        retrievedAtEpochMs = 1_200L
    )
}
