package com.cndrih.aigaming

import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.FootballStrengthEstimator
import com.cndrih.aigaming.domain.LeagueScoringBaseline
import com.cndrih.aigaming.domain.TeamVenueStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class FootballStrengthEstimatorTest {
    private val league = LeagueScoringBaseline(homeGoalsPerMatch = 1.5, awayGoalsPerMatch = 1.2)

    @Test
    fun leagueAverageTeamsReturnLeagueExpectedGoals() {
        val estimate = FootballStrengthEstimator.estimate(
            homeTeamHomeStats = TeamVenueStats(matches = 10, goalsFor = 15, goalsAgainst = 12),
            awayTeamAwayStats = TeamVenueStats(matches = 10, goalsFor = 12, goalsAgainst = 15),
            league = league
        )
        assertEquals(1.5, estimate.homeExpectedGoals, 1e-10)
        assertEquals(1.2, estimate.awayExpectedGoals, 1e-10)
        assertEquals(EvidenceQuality.GOOD, estimate.evidenceQuality)
    }

    @Test
    fun strongerHomeAttackIncreasesHomeExpectedGoals() {
        val baseline = FootballStrengthEstimator.estimate(
            TeamVenueStats(10, 15, 12),
            TeamVenueStats(10, 12, 15),
            league
        )
        val strongerAttack = FootballStrengthEstimator.estimate(
            TeamVenueStats(10, 25, 12),
            TeamVenueStats(10, 12, 15),
            league
        )
        assertTrue(strongerAttack.homeExpectedGoals > baseline.homeExpectedGoals)
    }

    @Test
    fun weakerAwayDefenceIncreasesHomeExpectedGoals() {
        val baseline = FootballStrengthEstimator.estimate(
            TeamVenueStats(10, 15, 12),
            TeamVenueStats(10, 12, 15),
            league
        )
        val weakerDefence = FootballStrengthEstimator.estimate(
            TeamVenueStats(10, 15, 12),
            TeamVenueStats(10, 12, 25),
            league
        )
        assertTrue(weakerDefence.homeExpectedGoals > baseline.homeExpectedGoals)
    }

    @Test
    fun smallSamplesAreShrunkTowardLeagueAverageAndFlagged() {
        val estimate = FootballStrengthEstimator.estimate(
            TeamVenueStats(1, 5, 0),
            TeamVenueStats(1, 0, 5),
            league
        )
        assertTrue(estimate.homeExpectedGoals < 5.0)
        assertTrue(estimate.awayExpectedGoals < 5.0)
        assertEquals(EvidenceQuality.LIMITED, estimate.evidenceQuality)
    }

    @Test
    fun zeroLeagueScoringRateUsesNeutralStrengthWithoutDivisionByZero() {
        val estimate = FootballStrengthEstimator.estimate(
            homeTeamHomeStats = TeamVenueStats(1, 1, 0),
            awayTeamAwayStats = TeamVenueStats(1, 0, 1),
            league = LeagueScoringBaseline(homeGoalsPerMatch = 1.0, awayGoalsPerMatch = 0.0)
        )
        assertTrue(estimate.homeExpectedGoals.isFinite())
        assertTrue(estimate.awayExpectedGoals.isFinite())
        assertEquals(0.0, estimate.awayExpectedGoals, 1e-12)
        assertEquals(EvidenceQuality.LIMITED, estimate.evidenceQuality)
    }

    @Test
    fun staleDataCannotBeMarkedGood() {
        val estimate = FootballStrengthEstimator.estimate(
            TeamVenueStats(12, 18, 14),
            TeamVenueStats(12, 14, 18),
            league,
            dataAgeMinutes = 25 * 60
        )
        assertEquals(EvidenceQuality.LIMITED, estimate.evidenceQuality)
    }

    @Test
    fun invalidPriorAndEmptySamplesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            FootballStrengthEstimator.estimate(
                TeamVenueStats(10, 15, 12),
                TeamVenueStats(10, 12, 15),
                league,
                priorMatches = 0.0
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            TeamVenueStats(matches = 0, goalsFor = 0, goalsAgainst = 0)
        }
    }
}
