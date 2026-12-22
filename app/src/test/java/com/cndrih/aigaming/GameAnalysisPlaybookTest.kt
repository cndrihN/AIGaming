package com.cndrih.aigaming

import com.cndrih.aigaming.domain.GameAnalysisPlaybook
import com.cndrih.aigaming.domain.SportRegistry
import org.junit.Assert.*
import org.junit.Test

class GameAnalysisPlaybookTest {
    @Test fun hasOneDistinctGameAnalysisProfileForEveryRegistryCategory() {
        assertEquals(SportRegistry.all.map { it.id }.toSet(), GameAnalysisPlaybook.profiles.map { it.sportId }.toSet())
        assertEquals(36, GameAnalysisPlaybook.profiles.size)
    }

    @Test fun eachProfileHasUsefulMatchupAndPassChecks() {
        GameAnalysisPlaybook.profiles.forEach { profile ->
            assertTrue(profile.matchupFocus.isNotBlank())
            assertTrue(profile.preMatchChecklist.isNotEmpty())
            assertTrue(profile.marketApproach.isNotBlank())
            assertTrue(profile.inPlayChecks.isNotBlank())
            assertTrue(profile.passConditions.isNotEmpty())
        }
    }

    @Test fun globalPrinciplesRequirePriceComparisonAndResponsibleLimits() {
        assertTrue(GameAnalysisPlaybook.corePrinciples.any { it.contains("no-vig", ignoreCase = true) })
        assertTrue(GameAnalysisPlaybook.corePrinciples.any { it.contains("chase losses", ignoreCase = true) })
        assertTrue(GameAnalysisPlaybook.corePrinciples.any { it.contains("No selection", ignoreCase = true) })
    }

    @Test fun unknownSportIsRejected() {
        try {
            GameAnalysisPlaybook.forSport("not-a-sport")
            fail("Unknown sport must not receive generic fabricated advice.")
        } catch (_: IllegalArgumentException) { }
    }
}
