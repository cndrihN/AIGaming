package com.cndrih.aigaming

import com.cndrih.aigaming.domain.SportRegistry
import com.cndrih.aigaming.domain.SportScenarioInput
import com.cndrih.aigaming.domain.SportScenarioPredictionEngine
import org.junit.Assert.*
import org.junit.Test

class SportScenarioPredictionEngineTest {
    @Test fun everyCatalogueCategoryHasAnAccessibleScenarioProfile() {
        assertEquals(SportRegistry.all.map { it.id }.toSet(), SportScenarioPredictionEngine.supportedSportIds())
        SportRegistry.all.filter { it.id != "virtual-sports" }.forEach { sport ->
            val result = SportScenarioPredictionEngine.predict(input(sport.id))
            assertEquals(1.0, result.probabilityA + result.drawProbability + result.probabilityB, 1e-9)
            assertTrue(result.featureSummary.isNotBlank())
        }
    }
    @Test fun strongerParticipantHasHigherProbability() {
        val result = SportScenarioPredictionEngine.predict(input("tennis", 400.0, 0.0))
        assertTrue(result.probabilityA > result.probabilityB)
        assertEquals(0.0, result.drawProbability, 1e-12)
    }
    @Test fun uefaUsesFootballProfile() {
        assertEquals(SportScenarioPredictionEngine.profile("football").featureSummary, SportScenarioPredictionEngine.profile("uefa-champions-league").featureSummary)
    }
    @Test fun virtualSportsFailsClosedWithoutAuditedEvidence() {
        try { SportScenarioPredictionEngine.predict(input("virtual-sports")); fail("Must fail closed.") }
        catch (expected: IllegalArgumentException) { assertTrue(expected.message!!.contains("audited provider")) }
    }
    @Test fun rejectsInvalidInputs() {
        try { input("tennis", -1.0); fail("Negative strength should be rejected.") }
        catch (_: IllegalArgumentException) { }
    }
    private fun input(id: String, a: Double = 100.0, b: Double = 100.0) = SportScenarioInput(
        sportId=id, participantA="A", participantB="B", strengthA=a, strengthB=b,
        recentFormA=4.0, recentFormB=-2.0, matchupA=3.0, matchupB=-1.0,
        conditionsA=1.0, conditionsB=0.0,
        homeAdvantage=if (SportRegistry.requireById(id).modelFamily == com.cndrih.aigaming.domain.SportModelFamily.TEAM_SCORE) 2.0 else 0.0,
        matchesA=24, matchesB=22, dataAgeMinutes=120
    )
}
