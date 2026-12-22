package com.cndrih.aigaming

import com.cndrih.aigaming.domain.AmericanFootballPredictionEngine
import com.cndrih.aigaming.domain.AmericanFootballPredictionInput
import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.SportPredictionRouter
import org.junit.Assert.*
import org.junit.Test

class AmericanFootballPredictionEngineTest {
    private fun input(
        homeTurnovers: Double = 0.0,
        homeSpecial: Double = 0.0,
        homeRoster: Double = 0.0,
        drives: Double = 11.0,
        games: Int = 12,
        age: Int = 30
    ) = AmericanFootballPredictionInput(
        homeTeam = "Home", awayTeam = "Away",
        homeOffensivePointsPerDrive = 2.4, homeDefensivePointsAllowedPerDrive = 1.8,
        awayOffensivePointsPerDrive = 2.0, awayDefensivePointsAllowedPerDrive = 2.2,
        expectedDrivesPerTeam = drives,
        homeTurnoverPointsAdjustment = homeTurnovers,
        homeSpecialTeamsPointsAdjustment = homeSpecial,
        homeRosterPointsAdjustment = homeRoster,
        homeGamesUsed = games, awayGamesUsed = games, dataAgeMinutes = age
    )

    @Test fun combinesOffenseAndOpponentDefenseAcrossExpectedDrives() {
        val result = AmericanFootballPredictionEngine.predict(input())
        // Home: mean(2.4 offensive, 2.2 opponent defense) * 11 drives + 1.5 home field.
        assertEquals(26.8, result.expectedHomePoints, 1e-9)
        // Away: mean(2.0 offensive, 1.8 opponent defense) * 11 drives.
        assertEquals(20.9, result.expectedAwayPoints, 1e-9)
        assertEquals(47.7, result.expectedTotalPoints, 1e-9)
        assertEquals(5.9, result.expectedPointMargin, 1e-9)
    }

    @Test fun turnoversSpecialTeamsAndRosterAdjustExpectedScore() {
        val base = AmericanFootballPredictionEngine.predict(input())
        val adjusted = AmericanFootballPredictionEngine.predict(input(homeTurnovers = -3.0, homeSpecial = 2.0, homeRoster = 1.5))
        assertEquals(0.5, adjusted.expectedHomePoints - base.expectedHomePoints, 1e-9)
    }

    @Test fun driveVolumeChangesProjectedScoring() {
        val low = AmericanFootballPredictionEngine.predict(input(drives = 9.0))
        val high = AmericanFootballPredictionEngine.predict(input(drives = 12.0))
        assertTrue(high.expectedTotalPoints > low.expectedTotalPoints)
    }

    @Test fun returnsBoundedComplementaryWinAndOptionalTotalProbabilities() {
        val result = AmericanFootballPredictionEngine.predict(input(), 45.5)
        assertEquals(1.0, result.homeWinProbability + result.awayWinProbability, 1e-9)
        assertTrue(result.homeWinProbability in 0.0..1.0)
        assertNotNull(result.overThresholdProbability)
        assertTrue(result.overThresholdProbability!! in 0.0..1.0)
        assertNull(AmericanFootballPredictionEngine.predict(input()).overThresholdProbability)
    }

    @Test fun evidenceQualityReflectsSamplesAndFreshness() {
        assertEquals(EvidenceQuality.GOOD, AmericanFootballPredictionEngine.predict(input()).evidenceQuality)
        assertEquals(EvidenceQuality.LIMITED, AmericanFootballPredictionEngine.predict(input(games = 2)).evidenceQuality)
        assertEquals(EvidenceQuality.MODERATE, AmericanFootballPredictionEngine.predict(input(games = 7)).evidenceQuality)
        assertEquals(EvidenceQuality.LIMITED, AmericanFootballPredictionEngine.predict(input(age = 1500)).evidenceQuality)
    }

    @Test fun rejectsInvalidDrivesAndNonFiniteAdjustments() {
        try { input(drives = 30.0); fail("Expected invalid drive count") } catch (_: IllegalArgumentException) { }
        try {
            AmericanFootballPredictionInput("H", "A", 2.0, 2.0, 2.0, 2.0, 10.0,
                homeTurnoverPointsAdjustment = Double.NaN, homeGamesUsed = 5, awayGamesUsed = 5, dataAgeMinutes = 0)
            fail("Expected non-finite input rejection")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun routerOnlyAllowsAmericanFootballCategory() {
        val result = SportPredictionRouter.predictAmericanFootball("american-football", input())
        assertTrue(result.homeWinProbability > 0.5)
        try {
            SportPredictionRouter.predictAmericanFootball("football", input())
            fail("Football must not use American Football model")
        } catch (_: IllegalArgumentException) { }
    }
}
