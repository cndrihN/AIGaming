package com.cndrih.aigaming

import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test

class TeamSportRateEngineTest {
    private fun input(sport: TeamSportCode) = TeamSportRateInput(sport, "Home", "Away",
        30.0, 27.0, .18, .16, .08, .04, .91, .89, .2, 0.0, .25, 18, 17, 30)

    @Test fun supportsAllAdditionalTeamSportFamilies() {
        TeamSportCode.entries.forEach { sport ->
            val result = TeamSportRateEngine.predict(input(sport), 5.5)
            assertEquals(sport, result.sport)
            assertEquals(1.0, result.homeWinProbability + result.drawProbability + result.awayWinProbability, 1e-8)
            assertTrue(result.expectedTotal > 0.0)
            assertNotNull(result.overLineProbability)
        }
    }
    @Test fun iceHockeyExplicitlyUsesRegulationSettlement() {
        assertTrue(TeamSportRateEngine.predict(input(TeamSportCode.ICE_HOCKEY)).settlementNote.contains("overtime"))
    }
    @Test fun rejectsInvalidRates() {
        try { input(TeamSportCode.HANDBALL).copy(homeConversionRate = 1.2); fail("Expected invalid rate") }
        catch (_: IllegalArgumentException) { }
    }
    @Test fun calibrationProducesBrierLogLossAndReliabilityBins() {
        val report = ThreeWayCalibration.evaluate(listOf(
            ThreeWayCalibration.Observation(listOf(.7,.2,.1), 0),
            ThreeWayCalibration.Observation(listOf(.2,.3,.5), 2)
        ))
        assertEquals(2, report.settledCount)
        assertTrue(report.multiclassBrierScore!! in 0.0..1.0)
        assertTrue(report.logLoss!! > 0.0)
        assertEquals(10, report.reliabilityBins.size)
    }
    @Test fun emptyCalibrationIsExplicitlyUnavailable() {
        val report = ThreeWayCalibration.evaluate(emptyList())
        assertNull(report.accuracy)
        assertEquals(0, report.settledCount)
    }
}
