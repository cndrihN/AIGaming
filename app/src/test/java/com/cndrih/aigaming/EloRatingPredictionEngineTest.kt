package com.cndrih.aigaming

import com.cndrih.aigaming.domain.EloContestInput
import com.cndrih.aigaming.domain.EloObservedResult
import com.cndrih.aigaming.domain.EloRatingPredictionEngine
import com.cndrih.aigaming.domain.EloRatingUpdater
import com.cndrih.aigaming.domain.EvidenceQuality
import org.junit.Assert.*
import org.junit.Test

class EloRatingPredictionEngineTest {
    private fun input(
        ratingA: Double = 1500.0,
        ratingB: Double = 1500.0,
        deviationA: Double = 50.0,
        deviationB: Double = 50.0,
        matchesA: Int = 40,
        matchesB: Int = 40,
        age: Int = 30,
        advantage: Double = 0.0
    ) = EloContestInput(
        participantA = "Player A",
        participantB = "Player B",
        ratingA = ratingA,
        ratingB = ratingB,
        ratingDeviationA = deviationA,
        ratingDeviationB = deviationB,
        matchesRatedA = matchesA,
        matchesRatedB = matchesB,
        dataAgeMinutes = age,
        participantAContextAdvantage = advantage
    )

    @Test fun equalRatingsProduceEqualWinProbabilities() {
        val result = EloRatingPredictionEngine.predict(input())
        assertEquals(0.5, result.participantAWinProbability, 1e-9)
        assertEquals(0.5, result.participantBWinProbability, 1e-9)
    }

    @Test fun higherRatingRaisesWinProbability() {
        val result = EloRatingPredictionEngine.predict(input(ratingA = 1750.0))
        assertTrue(result.participantAWinProbability > 0.5)
        assertTrue(result.participantBWinProbability < 0.5)
    }

    @Test fun swappingParticipantsMirrorsTheProbability() {
        val forward = EloRatingPredictionEngine.predict(input(ratingA = 1620.0, ratingB = 1470.0))
        val reverse = EloRatingPredictionEngine.predict(
            input(ratingA = 1470.0, ratingB = 1620.0)
        )
        assertEquals(forward.participantAWinProbability, reverse.participantBWinProbability, 1e-9)
    }

    @Test fun uncertainRatingsPullProbabilityTowardFiftyPercent() {
        val certain = EloRatingPredictionEngine.predict(input(ratingA = 1700.0))
        val uncertain = EloRatingPredictionEngine.predict(
            input(ratingA = 1700.0, deviationA = 350.0, deviationB = 350.0)
        )
        assertTrue(uncertain.participantAWinProbability < certain.participantAWinProbability)
        assertTrue(uncertain.participantAWinProbability > 0.5)
    }

    @Test fun contextAdvantageChangesTheRatingDifference() {
        val neutral = EloRatingPredictionEngine.predict(input())
        val advantaged = EloRatingPredictionEngine.predict(input(advantage = 80.0))
        assertTrue(advantaged.participantAWinProbability > neutral.participantAWinProbability)
        assertEquals(80.0, advantaged.adjustedRatingDifference, 1e-9)
    }

    @Test fun staleOrSmallSamplesLimitEvidence() {
        assertEquals(EvidenceQuality.LIMITED,
            EloRatingPredictionEngine.predict(input(matchesA = 5)).evidenceQuality)
        assertEquals(EvidenceQuality.LIMITED,
            EloRatingPredictionEngine.predict(input(age = 25 * 60)).evidenceQuality)
        assertEquals(EvidenceQuality.MODERATE,
            EloRatingPredictionEngine.predict(input(matchesA = 20)).evidenceQuality)
        assertEquals(EvidenceQuality.GOOD,
            EloRatingPredictionEngine.predict(input()).evidenceQuality)
    }

    @Test fun predictionsAreNormalizedAndBounded() {
        val result = EloRatingPredictionEngine.predict(input(ratingA = 5000.0, ratingB = -5000.0))
        assertEquals(1.0, result.participantAWinProbability + result.participantBWinProbability, 1e-9)
        assertTrue(result.participantAWinProbability in 0.0..1.0)
    }

    @Test fun eloUpdateIsZeroSumAndSupportsDraws() {
        val update = EloRatingUpdater.update(1500.0, 1500.0, EloObservedResult.DRAW, 32.0)
        assertEquals(1500.0, update.updatedRatingA, 1e-9)
        assertEquals(1500.0, update.updatedRatingB, 1e-9)
        assertEquals(0.5, update.expectedScoreA, 1e-9)
    }

    @Test fun winnerTransfersRatingInExpectedDirection() {
        val update = EloRatingUpdater.update(1500.0, 1500.0, EloObservedResult.A_WIN, 32.0)
        assertTrue(update.updatedRatingA > 1500.0)
        assertTrue(update.updatedRatingB < 1500.0)
        assertEquals(0.0, update.updatedRatingA + update.updatedRatingB - 3000.0, 1e-9)
    }

    @Test fun invalidInputsAreRejected() {
        assertInvalid { input(ratingA = Double.NaN) }
        assertInvalid { input(deviationA = -1.0) }
        assertInvalid { input(matchesA = -1) }
        assertInvalid { input(age = -1) }
        assertInvalid { input(advantage = Double.POSITIVE_INFINITY) }
        assertInvalid {
            EloContestInput("Same", "same", 1000.0, 1000.0, 1.0, 1.0, 1, 1, 0)
        }
    }

    private fun assertInvalid(block: () -> Any) {
        try {
            block()
            fail("Invalid input should be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
