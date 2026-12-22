package com.cndrih.aigaming

import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test

class SportPredictionRouterTest {
    @Test fun formatAwareIndividualModelsAreRouted() {
        listOf("tennis" to 3, "table-tennis" to 7, "darts" to 11, "snooker" to 19).forEach { (id, bestOf) ->
            val (a, b) = when (id) {
                "tennis" -> IndividualContestantStats("A",1600.0,.66,.41,.1,0.0,40) to IndividualContestantStats("B",1500.0,.63,.39,-.1,0.0,38)
                "table-tennis" -> IndividualContestantStats("A",1600.0,.56,.04,.02,0.0,40) to IndividualContestantStats("B",1500.0,.54,.02,-.02,0.0,38)
                "darts" -> IndividualContestantStats("A",1600.0,96.0,.42,.1,0.0,40) to IndividualContestantStats("B",1500.0,93.0,.38,-.1,0.0,38)
                else -> IndividualContestantStats("A",1600.0,48.0,.82,.76,0.0,40) to IndividualContestantStats("B",1500.0,44.0,.78,.72,0.0,38)
            }
            val result = SportPredictionRouter.predictIndividualMatch(
                IndividualMatchPredictionInput(id, a, b, bestOf, 30)
            )
            assertTrue(result.matchWinProbabilityA > .5)
            assertEquals(1.0, result.matchWinProbabilityA + result.matchWinProbabilityB, 1e-8)
            assertTrue(result.expectedSegments in 1.0..bestOf.toDouble())
            assertEquals(ModelAvailability.INDIVIDUAL_FORMAT_BASELINE, SportRegistry.requireById(id).availability)
        }
    }

    @Test fun unsupportedLegacyEloRouteFailsClosed() {
        val input = EloContestInput("A","B",1600.0,1500.0,50.0,50.0,30,30,10)
        listOf("tennis","table-tennis","darts","snooker","basketball","cycling","uefa-champions-league").forEach { id ->
            try {
                SportPredictionRouter.predictHeadToHead(id, input)
                fail("Legacy Elo route must not bypass the sport-specific model route for $id")
            } catch (_: IllegalArgumentException) { }
        }
    }

    @Test fun competitionCategoryCannotUsePlayerModel() {
        val input = EloContestInput("A","B",1600.0,1500.0,50.0,50.0,30,30,10)
        try {
            SportPredictionRouter.predictHeadToHead("uefa-champions-league", input)
            fail("Competition route must use football")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun unsupportedTeamSportDoesNotFallBackToElo() {
        val input = EloContestInput("A","B",1600.0,1500.0,50.0,50.0,30,30,10)
        try { SportPredictionRouter.predictHeadToHead("basketball", input); fail("Expected rejection") }
        catch (_: IllegalArgumentException) { }
    }
}