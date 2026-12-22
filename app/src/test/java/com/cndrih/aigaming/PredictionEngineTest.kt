package com.cndrih.aigaming

import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.MatchOutcome
import com.cndrih.aigaming.domain.PredictionEngine
import com.cndrih.aigaming.domain.PredictionInput
import com.cndrih.aigaming.domain.PredictionMetrics
import com.cndrih.aigaming.domain.PredictionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class PredictionEngineTest {
    @Test
    fun outcomeProbabilitiesSumToOne() {
        val result = PredictionEngine.predict(input(homeXg = 1.65, awayXg = 1.05))
        assertEquals(
            1.0,
            result.homeWinProbability + result.drawProbability + result.awayWinProbability,
            1e-10
        )
    }

    @Test
    fun swappingExpectedGoalsSwapsHomeAndAwayProbabilities() {
        val homeFavoured = PredictionEngine.predict(input(homeXg = 2.1, awayXg = 0.8))
        val awayFavoured = PredictionEngine.predict(input(homeXg = 0.8, awayXg = 2.1))
        assertEquals(homeFavoured.homeWinProbability, awayFavoured.awayWinProbability, 1e-10)
        assertEquals(homeFavoured.awayWinProbability, awayFavoured.homeWinProbability, 1e-10)
        assertEquals(homeFavoured.drawProbability, awayFavoured.drawProbability, 1e-10)
    }

    @Test
    fun higherHomeExpectedGoalsRaiseHomeWinProbability() {
        val balanced = PredictionEngine.predict(input(homeXg = 1.1, awayXg = 1.1))
        val homeFavoured = PredictionEngine.predict(input(homeXg = 2.2, awayXg = 0.9))
        assertTrue(homeFavoured.homeWinProbability > balanced.homeWinProbability)
    }

    @Test
    fun manuallyEnteredInputsAreMarkedAsLimitedEvidence() {
        val result = PredictionEngine.predict(input(homeXg = 1.4, awayXg = 1.0))
        assertEquals(EvidenceQuality.LIMITED, result.evidenceQuality)
    }

    @Test
    fun zeroExpectedGoalsProducesNoBothTeamsToScoreProbability() {
        val result = PredictionEngine.predict(input(homeXg = 0.0, awayXg = 1.2))
        assertEquals(0.0, result.bothTeamsToScoreProbability, 1e-12)
    }

    @Test
    fun expectedGoalsOutsideSupportedRangeAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            input(homeXg = 8.1, awayXg = 1.0)
        }
    }

    @Test
    fun metricsOnlyIncludeSettledRecords() {
        val input = input(homeXg = 2.0, awayXg = 0.8)
        val result = PredictionEngine.predict(input)
        val settled = PredictionRecord.create(input, result, 100L).copy(actualOutcome = MatchOutcome.HOME_WIN)
        val pending = PredictionRecord.create(input, result, 200L)
        val metrics = PredictionMetrics.from(listOf(settled, pending))

        assertEquals(1, metrics.settledCount)
        assertEquals(1.0, metrics.accuracy!!, 1e-12)
        assertTrue(metrics.brierScore!! in 0.0..1.0)
    }

    private fun input(homeXg: Double, awayXg: Double) = PredictionInput(
        homeTeam = "Home",
        awayTeam = "Away",
        homeExpectedGoals = homeXg,
        awayExpectedGoals = awayXg,
        homeMatchesUsed = 0,
        awayMatchesUsed = 0,
        dataAgeMinutes = 0
    )
}
