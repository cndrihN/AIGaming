package com.cndrih.aigaming

import com.cndrih.aigaming.domain.BasketballPredictionEngine
import com.cndrih.aigaming.domain.BasketballPredictionInput
import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.SportPredictionRouter
import org.junit.Assert.*
import org.junit.Test

class BasketballPredictionEngineTest {
    private fun input(homeOffense: Double = 115.0, awayOffense: Double = 108.0) =
        BasketballPredictionInput(
            homeTeam = "Home",
            awayTeam = "Away",
            homeOffensiveRating = homeOffense,
            homeDefensiveRating = 108.0,
            awayOffensiveRating = awayOffense,
            awayDefensiveRating = 112.0,
            expectedPace = 98.0,
            homeCourtAdvantagePoints = 2.0,
            homeGamesUsed = 20,
            awayGamesUsed = 18,
            dataAgeMinutes = 30
        )

    @Test fun projectsPointsFromOffensiveAndOpponentDefensiveRatings() {
        val result = BasketballPredictionEngine.predict(input())
        assertEquals(((115.0 + 112.0) / 2.0) * 0.98 + 2.0, result.expectedHomePoints, 1e-9)
        assertEquals(((108.0 + 108.0) / 2.0) * 0.98, result.expectedAwayPoints, 1e-9)
        assertEquals(result.expectedHomePoints + result.expectedAwayPoints, result.expectedTotalPoints, 1e-9)
    }

    @Test fun strongerHomeProjectionRaisesHomeWinProbability() {
        val balanced = BasketballPredictionEngine.predict(input(110.0, 110.0))
        val stronger = BasketballPredictionEngine.predict(input(120.0, 110.0))
        assertTrue(stronger.homeWinProbability > balanced.homeWinProbability)
        assertEquals(1.0, stronger.homeWinProbability + stronger.awayWinProbability, 1e-9)
    }

    @Test fun totalLineProducesBoundedOverProbability() {
        val result = BasketballPredictionEngine.predict(input(), totalPointsLine = 220.5)
        assertNotNull(result.overThresholdProbability)
        assertTrue(result.overThresholdProbability!! in 0.0..1.0)
    }

    @Test fun noTotalLineOmitsTotalMarketProbability() {
        assertNull(BasketballPredictionEngine.predict(input()).overThresholdProbability)
    }

    @Test fun evidenceQualityReflectsSampleSizeAndFreshness() {
        val result = BasketballPredictionEngine.predict(input().copy(homeGamesUsed = 2, dataAgeMinutes = 30))
        assertEquals(EvidenceQuality.LIMITED, result.evidenceQuality)
    }

    @Test fun routerOnlyAllowsBasketballModelForBasketball() {
        val routed = SportPredictionRouter.predictBasketball("basketball", input())
        assertEquals(BasketballPredictionEngine.MODEL_NAME, routed.modelName)
        try {
            SportPredictionRouter.predictBasketball("football", input())
            fail("Football must not be routed through the basketball model.")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test fun invalidPaceIsRejected() {
        try {
            input().copy(expectedPace = 200.0)
            fail("Invalid pace must be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
