package com.cndrih.aigaming

import com.cndrih.aigaming.domain.FootballHistoryAggregator
import com.cndrih.aigaming.domain.FootballPredictionInputFactory
import com.cndrih.aigaming.domain.HistoricalFootballMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class FootballPredictionInputFactoryTest {
    @Test
    fun createsPoissonInputFromSelectedFixtureAndHistoricalDataset() {
        val dataset = FootballHistoryAggregator.aggregate(
            listOf(
                match("1", "A", "B", 2, 1),
                match("2", "C", "A", 0, 1),
                match("3", "B", "C", 1, 0),
                match("4", "C", "B", 0, 2)
            ),
            competitionId = "league",
            seasonId = "2026",
            asOfEpochMs = 2_000L
        )
        val result = FootballPredictionInputFactory.create(
            homeTeamId = "A",
            awayTeamId = "B",
            homeTeamName = "Alpha FC",
            awayTeamName = "Beta FC",
            dataset = dataset,
            asOfEpochMs = 2_000L
        )
        assertEquals("Alpha FC", result.predictionInput.homeTeam)
        assertEquals("Beta FC", result.predictionInput.awayTeam)
        assertEquals(result.xgEstimate.homeExpectedGoals, result.predictionInput.homeExpectedGoals, 1e-12)
        assertEquals(result.xgEstimate.awayExpectedGoals, result.predictionInput.awayExpectedGoals, 1e-12)
        assertEquals(4, result.historicalMatchesUsed)
        assertEquals(1_200L, result.sourceRetrievedAtEpochMs)
        assertTrue(result.predictionInput.homeExpectedGoals in 0.0..8.0)
        assertTrue(result.predictionInput.awayExpectedGoals in 0.0..8.0)
    }

    @Test
    fun missingVenueHistoryIsRejectedRatherThanInvented() {
        val dataset = FootballHistoryAggregator.aggregate(
            listOf(match("1", "A", "B", 1, 0)),
            "league",
            "2026",
            2_000L
        )
        assertThrows(IllegalArgumentException::class.java) {
            FootballPredictionInputFactory.create(
                homeTeamId = "B",
                awayTeamId = "A",
                homeTeamName = "Beta FC",
                awayTeamName = "Alpha FC",
                dataset = dataset,
                asOfEpochMs = 2_000L
            )
        }
    }

    private fun match(id: String, home: String, away: String, hg: Int, ag: Int) =
        HistoricalFootballMatch(
            providerEventId = id,
            competitionId = "league",
            seasonId = "2026",
            homeTeamId = home,
            awayTeamId = away,
            homeGoals = hg,
            awayGoals = ag,
            status = "finished",
            playedAtEpochMs = 1_000L,
            retrievedAtEpochMs = 1_200L
        )
}
