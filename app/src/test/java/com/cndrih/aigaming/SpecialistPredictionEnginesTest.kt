package com.cndrih.aigaming

import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test

class SpecialistPredictionEnginesTest {
    @Test fun boxingAndMmaProduceSeparateOutcomeComponents() {
        val a = CombatAthleteStats("A", 4.8, .52, .61, 1.2, 2.4, .42, .75, 4.0, 1.1, 184.0, 29, 120, 24)
        val b = CombatAthleteStats("B", 3.9, .47, .55, .7, 1.4, .36, .68, 2.0, .6, 178.0, 31, 80, 20)
        val boxing = SportPredictionRouter.predictCombat(CombatPredictionInput("boxing", a, b, 12, 30))
        val mma = SportPredictionRouter.predictCombat(CombatPredictionInput("mma", a, b, 5, 30))
        assertEquals(1.0, boxing.athleteAWinProbability + boxing.drawProbability + boxing.athleteBWinProbability, 1e-8)
        assertEquals(boxing.athleteAWinProbability, boxing.athleteAStoppageWinProbability + boxing.athleteADecisionWinProbability, 1e-8)
        assertEquals(mma.athleteBWinProbability, mma.athleteBStoppageWinProbability + mma.athleteBDecisionWinProbability, 1e-8)
        assertNotEquals(boxing.modelName, mma.modelName)
    }

    @Test fun volleyballUsesSetAndBestOfSeriesProbabilities() {
        val a = VolleyballTeamStats("A", 1650.0, .64, .70, .34, 2.8, .05, 5.0, 30)
        val b = VolleyballTeamStats("B", 1500.0, .61, .66, .29, 2.2, .08, 1.0, 28)
        val result = SportPredictionRouter.predictVolleyball(VolleyballPredictionInput(a, b, 5, 20))
        assertTrue(result.teamASetWinProbability > .5)
        assertTrue(result.teamAMatchWinProbability > result.teamASetWinProbability)
        assertEquals(1.0, result.teamAMatchWinProbability + result.teamBMatchWinProbability, 1e-8)
        assertTrue(result.expectedTotalSets in 3.0..5.0)
    }

    @Test fun esportsSeriesUsesGamePatchAndMapFeatures() {
        val a = EsportsTeamStats("A", 1800.0, .66, .9, .95, .58, 5.0, 4.0, 45)
        val b = EsportsTeamStats("B", 1600.0, .55, .75, .88, .52, 1.0, 1.0, 40)
        val result = SportPredictionRouter.predictEsports(EsportsPredictionInput("MOBA", "1.4.2", a, b, 3, 10))
        assertTrue(result.teamAMatchWinProbability > .5)
        assertEquals(1.0, result.teamAMatchWinProbability + result.teamBMatchWinProbability, 1e-8)
        assertTrue(result.expectedMaps in 2.0..3.0)
    }

    @Test fun fieldModelsProduceFullFieldWinAndPlaceProbabilities() {
        val entrants = listOf(
            FieldEntrant("A", 82.0, 4.0, 8.0, 3.0, 1.0, .95, 5.0, 25),
            FieldEntrant("B", 76.0, 2.0, 6.0, 1.0, 0.0, .9, 3.0, 25),
            FieldEntrant("C", 70.0, 1.0, 4.0, 2.0, -1.0, .88, 2.0, 22),
            FieldEntrant("D", 65.0, -1.0, 2.0, -2.0, 0.0, .82, 0.0, 20)
        )
        val result = SportPredictionRouter.predictFieldEvent(FieldEventPredictionInput("horse-racing", "Test Stakes", entrants, 2, 15))
        assertEquals(1.0, result.entrants.sumOf { it.winProbability }, 1e-7)
        assertEquals(2.0, result.entrants.sumOf { it.placeProbability }, 1e-7)
        assertTrue(result.entrants.all { it.placeProbability >= it.winProbability })
        assertTrue(FieldEventPredictionEngine.supportedSportIds().containsAll(
            listOf("cycling", "formula-1", "golf", "greyhounds", "horse-racing", "motor-sports", "sailing", "speedway", "trotting", "winter-sports")
        ))
    }

    @Test fun fullFieldPlaceProbabilitiesScaleToLargeRaceAndF1Grids() {
        val entrants = (1..20).map { index ->
            FieldEntrant(
                name = "Entrant $index",
                skillRating = (100 - index * 2).toDouble(),
                recentFormIndex = (index % 5 - 2).toDouble(),
                disciplineFit = (index % 4).toDouble(),
                conditionsFit = 0.5,
                startingPosition = (index % 3 - 1).toDouble(),
                reliability = 0.75 + (index % 4) * 0.05,
                teamSupport = (index % 6).toDouble(),
                samples = 25
            )
        }
        val result = SportPredictionRouter.predictFieldEvent(
            FieldEventPredictionInput("formula-1", "20-driver test grid", entrants, 3, 20)
        )
        assertEquals(1.0, result.entrants.sumOf { it.winProbability }, 1e-7)
        assertEquals(3.0, result.entrants.sumOf { it.placeProbability }, 1e-5)
        assertTrue(result.entrants.all {
            it.winProbability in 0.0..1.0 &&
                it.placeProbability in it.winProbability..1.0
        })
    }

    @Test fun fieldEngineSupportsFortyEntrantsWithoutTwoRunnerShortcut() {
        val entrants = (1..40).map { index ->
            FieldEntrant(
                name = "Runner $index",
                skillRating = 50.0,
                recentFormIndex = 0.0,
                disciplineFit = 0.0,
                conditionsFit = 0.0,
                startingPosition = 0.0,
                reliability = 0.8,
                teamSupport = 0.0,
                samples = 12
            )
        }
        val result = SportPredictionRouter.predictFieldEvent(
            FieldEventPredictionInput("horse-racing", "40 runner test race", entrants, 5, 15)
        )
        assertEquals(1.0, result.entrants.sumOf { it.winProbability }, 1e-7)
        assertEquals(5.0, result.entrants.sumOf { it.placeProbability }, 1e-5)
        assertTrue(result.entrants.all { it.placeProbability >= it.winProbability })
        assertEquals(0.125, result.entrants.first().placeProbability, 1e-5)
    }

    @Test fun individualFormatsExposeSportSpecificModels() {
        val tennis = IndividualMatchPredictionEngine.predict(IndividualMatchPredictionInput(
            "tennis",
            IndividualContestantStats("A", 1600.0, .66, .42, .1, 0.0, 50),
            IndividualContestantStats("B", 1500.0, .62, .39, -.1, 0.0, 48), 3, 10
        ))
        val darts = IndividualMatchPredictionEngine.predict(IndividualMatchPredictionInput(
            "darts",
            IndividualContestantStats("A", 1600.0, 98.0, .45, .1, 0.0, 50),
            IndividualContestantStats("B", 1500.0, 94.0, .4, -.1, 0.0, 48), 11, 10
        ))
        assertTrue(tennis.modelLabel.contains("serve/return"))
        assertTrue(darts.modelLabel.contains("checkout"))
        assertEquals(1.0, tennis.matchWinProbabilityA + tennis.matchWinProbabilityB, 1e-8)
        assertEquals(1.0, darts.matchWinProbabilityA + darts.matchWinProbabilityB, 1e-8)
    }

    @Test fun gaelicScoringOutputsGoalsPointsAndThreeWayOutcome() {
        val a = GaelicTeamStats("A", .08, .32, 50.0, .12, 3.0, 2.0, 20)
        val b = GaelicTeamStats("B", .06, .29, 48.0, .08, 1.0, 0.0, 20)
        val result = SportPredictionRouter.predictGaelic(GaelicSportsPredictionInput(
            GaelicSportCode.GAELIC_FOOTBALL, a, b, 1.5, 9.0, 45.5, 20
        ))
        assertTrue(result.teamAGoals > 0.0 && result.teamAPoints > 0.0)
        assertEquals(1.0, result.teamAWinProbability + result.drawProbability + result.teamBWinProbability, 1e-8)
        assertNotNull(result.overLineProbability)
    }

    @Test fun marketGuideAndPlaybookCoverAllCatalogueEntries() {
        assertEquals(SportRegistry.all.map { it.id }, SportMarketCatalog.all().map { it.sportId })
        SportRegistry.all.forEach { sport ->
            assertEquals(sport.id, SportMarketCatalog.forSport(sport.id).sportId)
            assertNotNull(GameAnalysisPlaybook.profileFor(sport.id))
        }
    }
}
