package com.cndrih.aigaming

import com.cndrih.aigaming.domain.BaseballPredictionEngine
import com.cndrih.aigaming.domain.BaseballPredictionInput
import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.SportPredictionRouter
import org.junit.Assert.*
import org.junit.Test

class BaseballPredictionEngineTest {
    private fun input() = BaseballPredictionInput(
        homeTeam = "Home", awayTeam = "Away",
        homeBaselineRuns = 4.8, awayBaselineRuns = 4.5,
        homeGamesUsed = 30, awayGamesUsed = 28, dataAgeMinutes = 30
    )

    @Test fun calculatesExpectedRunsAndMoneylineProbabilities() {
        val result = BaseballPredictionEngine.predict(input())
        assertEquals(4.95, result.expectedHomeRuns, 1e-9)
        assertEquals(4.5, result.expectedAwayRuns, 1e-9)
        assertEquals(result.expectedHomeRuns + result.expectedAwayRuns, result.expectedTotalRuns, 1e-9)
        assertEquals(1.0, result.homeWinProbability + result.awayWinProbability, 1e-9)
        assertTrue(result.homeWinProbability in 0.0..1.0)
    }

    @Test fun strongerOpposingStarterAndBullpenReduceRuns() {
        val neutral = BaseballPredictionEngine.predict(input())
        val suppressed = BaseballPredictionEngine.predict(input().copy(
            awayStartingPitcherPreventionRuns = 0.8,
            awayBullpenPreventionRuns = 0.3
        ))
        assertTrue(suppressed.expectedHomeRuns < neutral.expectedHomeRuns)
        val homeStaff = BaseballPredictionEngine.predict(input().copy(
            homeStartingPitcherPreventionRuns = 0.8,
            homeBullpenPreventionRuns = 0.3
        ))
        assertTrue(homeStaff.expectedAwayRuns < neutral.expectedAwayRuns)
    }

    @Test fun lineupAndParkFactorsChangeRunProjection() {
        val neutral = BaseballPredictionEngine.predict(input())
        val strongerLineup = BaseballPredictionEngine.predict(input().copy(homeLineupAdjustmentRuns = 0.6))
        val hitterFriendlyPark = BaseballPredictionEngine.predict(input().copy(parkRunFactor = 1.15))
        assertTrue(strongerLineup.expectedHomeRuns > neutral.expectedHomeRuns)
        assertTrue(hitterFriendlyPark.expectedTotalRuns > neutral.expectedTotalRuns)
    }

    @Test fun totalRunsLineReturnsBoundedOverProbability() {
        val probability = BaseballPredictionEngine.predict(input(), totalRunsLine = 8.5).overThresholdProbability
        assertNotNull(probability)
        assertTrue(probability!! in 0.0..1.0)
    }

    @Test fun evidenceQualityUsesSampleAndFreshness() {
        assertEquals(EvidenceQuality.LIMITED, BaseballPredictionEngine.predict(
            input().copy(homeGamesUsed = 2)
        ).evidenceQuality)
    }

    @Test fun routerRejectsOtherSports() {
        assertEquals(BaseballPredictionEngine.MODEL_NAME,
            SportPredictionRouter.predictBaseball("baseball", input()).modelName)
        try {
            SportPredictionRouter.predictBaseball("basketball", input())
            fail("Basketball must not route through baseball.")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun invalidParkFactorIsRejected() {
        try {
            input().copy(parkRunFactor = 2.0)
            fail("Invalid park factor must be rejected.")
        } catch (_: IllegalArgumentException) { }
    }
}
