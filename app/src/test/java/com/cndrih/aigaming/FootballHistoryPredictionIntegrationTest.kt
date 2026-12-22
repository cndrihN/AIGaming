package com.cndrih.aigaming

import com.cndrih.aigaming.domain.FootballHistoryAggregator
import com.cndrih.aigaming.domain.FootballPredictionInputFactory
import com.cndrih.aigaming.domain.HistoricalFootballMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FootballHistoryPredictionIntegrationTest {
    @Test
    fun verifiedVenueHistoryProducesPoissonInput() {
        val retrievedAt = 2_000_000_000_000L
        val playedAt = 1_900_000_000_000L
        val matches = buildList {
            repeat(5) { index ->
                add(
                    HistoricalFootballMatch(
                        providerEventId = "provider:arsenal-home-$index",
                        competitionId = "league-one",
                        seasonId = "season-2026",
                        homeTeamId = "arsenal",
                        awayTeamId = "home-opponent-$index",
                        homeGoals = 2,
                        awayGoals = 0,
                        status = "finished",
                        playedAtEpochMs = playedAt + index,
                        retrievedAtEpochMs = retrievedAt
                    )
                )
                add(
                    HistoricalFootballMatch(
                        providerEventId = "provider:liverpool-away-$index",
                        competitionId = "league-one",
                        seasonId = "season-2026",
                        homeTeamId = "away-opponent-$index",
                        awayTeamId = "liverpool",
                        homeGoals = 0,
                        awayGoals = 1,
                        status = "finished",
                        playedAtEpochMs = playedAt + 100 + index,
                        retrievedAtEpochMs = retrievedAt
                    )
                )
            }
        }
        val dataset = FootballHistoryAggregator.aggregate(
            matches = matches,
            competitionId = "league-one",
            seasonId = "season-2026",
            asOfEpochMs = retrievedAt + 60_000
        )

        val result = FootballPredictionInputFactory.create(
            homeTeamId = "arsenal",
            awayTeamId = "liverpool",
            homeTeamName = "Arsenal",
            awayTeamName = "Liverpool",
            dataset = dataset,
            asOfEpochMs = retrievedAt + 60_000
        )

        assertEquals(10, result.historicalMatchesUsed)
        assertEquals(5, result.predictionInput.homeMatchesUsed)
        assertEquals(5, result.predictionInput.awayMatchesUsed)
        assertTrue(result.predictionInput.homeExpectedGoals > 0.0)
        assertTrue(result.predictionInput.awayExpectedGoals > 0.0)
        assertEquals(retrievedAt, result.sourceRetrievedAtEpochMs)
    }

    @Test
    fun factoryRejectsTeamsWithoutVenueSpecificHistory() {
        val retrievedAt = 2_000_000_000_000L
        val match = HistoricalFootballMatch(
            providerEventId = "provider:single",
            competitionId = "league-one",
            seasonId = "season-2026",
            homeTeamId = "arsenal",
            awayTeamId = "other",
            homeGoals = 1,
            awayGoals = 0,
            status = "finished",
            playedAtEpochMs = 1_900_000_000_000L,
            retrievedAtEpochMs = retrievedAt
        )
        val dataset = FootballHistoryAggregator.aggregate(
            listOf(match), "league-one", "season-2026", retrievedAt + 60_000
        )
        val error = runCatching {
            FootballPredictionInputFactory.create(
                "arsenal", "liverpool", "Arsenal", "Liverpool", dataset, retrievedAt + 60_000
            )
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
