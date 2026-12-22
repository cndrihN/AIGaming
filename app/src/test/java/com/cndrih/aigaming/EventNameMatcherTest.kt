package com.cndrih.aigaming

import com.cndrih.aigaming.domain.EventNameMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventNameMatcherTest {
    @Test
    fun matchesTheSameParticipantsRegardlessOfHomeAwayOrder() {
        assertTrue(EventNameMatcher.isExactMatch("Man City", "Arsenal", "Arsenal", "Man City"))
    }

    @Test
    fun rejectsPartialOrDifferentEvents() {
        assertFalse(EventNameMatcher.isExactMatch("Man City", "Arsenal", "Man City U21", "Arsenal"))
        assertFalse(EventNameMatcher.isExactMatch("Man City", "Arsenal", "Chelsea", "Arsenal"))
    }

    @Test
    fun recognizesDrawAliasesOnly() {
        assertTrue(EventNameMatcher.isSameSelection("Draw", "Tie"))
        assertTrue(EventNameMatcher.isSameSelection("A.C. Milan", "AC Milan"))
        assertFalse(EventNameMatcher.isSameSelection("Draw", "Arsenal"))
    }
}
