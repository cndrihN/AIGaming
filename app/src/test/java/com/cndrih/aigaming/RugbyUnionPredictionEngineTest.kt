package com.cndrih.aigaming

import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.RugbyUnionPredictionEngine
import com.cndrih.aigaming.domain.RugbyUnionPredictionInput
import com.cndrih.aigaming.domain.SportPredictionRouter
import com.cndrih.aigaming.domain.SportRegistry
import com.cndrih.aigaming.domain.ModelAvailability
import org.junit.Assert.*
import org.junit.Test

class RugbyUnionPredictionEngineTest {
    private fun input(**: Unit = Unit) = RugbyUnionPredictionInput(
        homeTeam = "Home XV", awayTeam = "Away XV",
        homeAttackPointsPer22Entry = 4.8, homeDefencePointsAllowedPer22Entry = 3.6,
        awayAttackPointsPer22Entry = 4.0, awayDefencePointsAllowedPer22Entry = 4.4,
        expected22EntriesPerTeam = 10.0,
        homeMatchesUsed = 12, awayMatchesUsed = 11, dataAgeMinutes = 30
    )

    @Test fun projectsExpectedPointsFromAttackAndOpponentDefence() {
        val result = RugbyUnionPredictionEngine.predict(input())
        assertEquals(48.0, result.expectedHomePoints, 1e-9) // mean(4.8, 4.4) * 10 + 2 home points
        assertEquals(38.0, result.expectedAwayPoints, 1e-9) // mean(4.0, 3.6) * 10
        assertEquals(86.0, result.expectedTotalPoints, 1e-9)
        assertEquals(10.0, result.expectedPointMargin, 1e-9)
    }

    @Test fun setPieceDisciplineAndRosterAdjustmentsAffectScores() {
        val result = RugbyUnionPredictionEngine.predict(input().copy(
            homeSetPiecePointsAdjustment = 2.0, homeDisciplinePointsAdjustment = -1.0,
            awayRosterPointsAdjustment = 3.0
        ))
        assertEquals(49.0, result.expectedHomePoints, 1e-9)
        assertEquals(41.0, result.expectedAwayPoints, 1e-9)
    }

    @Test fun totalPointsLineProducesBoundedOverProbability() {
        val result = RugbyUnionPredictionEngine.predict(input(), totalPointsLine = 80.5)
        assertNotNull(result.overThresholdProbability)
        assertTrue(result.overThresholdProbability!! in 0.0..1.0)
    }

    @Test fun threeWayProbabilitiesAreNormalizedAndDrawIsPossible() {
        val result = RugbyUnionPredictionEngine.predict(input().copy(
            homeAttackPointsPer22Entry = 4.0, awayDefencePointsAllowedPer22Entry = 4.0,
            awayAttackPointsPer22Entry = 4.0, homeDefencePointsAllowedPer22Entry = 4.0,
            homeAdvantagePoints = 0.0
        ))
        assertEquals(1.0, result.homeWinProbability + result.drawProbability + result.awayWinProbability, 1e-8)
        assertTrue(result.drawProbability > 0.0)
    }

    @Test fun evidenceQualityReflectsSamplesAndDataAge() {
        assertEquals(EvidenceQuality.GOOD, RugbyUnionPredictionEngine.predict(input()).evidenceQuality)
        assertEquals(EvidenceQuality.LIMITED, RugbyUnionPredictionEngine.predict(input().copy(homeMatchesUsed = 3)).evidenceQuality)
        assertEquals(EvidenceQuality.LIMITED, RugbyUnionPredictionEngine.predict(input().copy(dataAgeMinutes = 1500)).evidenceQuality)
        assertEquals(EvidenceQuality.MODERATE, RugbyUnionPredictionEngine.predict(input().copy(homeMatchesUsed = 7)).evidenceQuality)
    }

    @Test fun invalidRatesAndTotalLinesAreRejected() {
        try { input().copy(homeAttackPointsPer22Entry = Double.NaN); fail("NaN rate accepted") }
        catch (_: IllegalArgumentException) { }
        try { RugbyUnionPredictionEngine.predict(input(), 130.0); fail("Invalid line accepted") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun routerRejectsWrongSportAndAcceptsRugbyUnion() {
        val result = SportPredictionRouter.predictRugbyUnion("rugby-union", input())
        assertEquals(RugbyUnionPredictionEngine.MODEL_NAME, result.modelName)
        try { SportPredictionRouter.predictRugbyUnion("football", input()); fail("Wrong sport accepted") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun registryMarksOnlyRugbyUnionBaselineReady() {
        assertEquals(ModelAvailability.RUGBY_UNION_BASELINE,
            SportRegistry.requireById("rugby-union").availability)
    }
}
