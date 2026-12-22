package com.cndrih.aigaming

import com.cndrih.aigaming.domain.EloContestInput
import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.ModelAvailability
import com.cndrih.aigaming.domain.SportPredictionRouter
import com.cndrih.aigaming.domain.SportRegistry
import org.junit.Assert.*
import org.junit.Test

class SportPredictionRouterTest {
    private val input = EloContestInput(
        participantA = "Player A",
        participantB = "Player B",
        ratingA = 1600.0,
        ratingB = 1500.0,
        ratingDeviationA = 60.0,
        ratingDeviationB = 70.0,
        matchesRatedA = 40,
        matchesRatedB = 35,
        dataAgeMinutes = 15
    )

    @Test fun eloBaselineIsRoutedForPlayerRatingSports() {
        listOf("tennis", "table-tennis", "darts", "snooker").forEach { sportId ->
            val result = SportPredictionRouter.predictHeadToHead(sportId, input)
            assertTrue(result.participantAWinProbability > 0.5)
            assertEquals(EvidenceQuality.GOOD, result.evidenceQuality)
            assertEquals(ModelAvailability.ELO_HEAD_TO_HEAD_BASELINE,
                SportRegistry.requireById(sportId).availability)
        }
    }

    @Test fun unsupportedTeamSportDoesNotFallBackToElo() {
        assertRejected { SportPredictionRouter.predictHeadToHead("basketball", input) }
    }

    @Test fun playerSportWithoutBaselineDoesNotPretendToBeSupported() {
        assertRejected { SportPredictionRouter.predictHeadToHead("cycling", input) }
    }

    @Test fun competitionCategoryRequiresParentSportSelection() {
        assertRejected { SportPredictionRouter.predictHeadToHead("uefa-champions-league", input) }
    }

    @Test fun unknownSportIsRejected() {
        assertRejected { SportPredictionRouter.predictHeadToHead("unknown", input) }
    }

    private fun assertRejected(block: () -> Any) {
        try {
            block()
            fail("Unsupported model/sport route must be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
