package com.cndrih.aigaming

import com.cndrih.aigaming.domain.OddsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OddsMathTest {
    @Test fun removesOverroundAndNormalizesToOne() {
        val fair = OddsMath.fairProbabilities(listOf(2.0, 3.5, 4.0))
        assertEquals(1.0, fair.sum(), 1e-10)
        assertEquals((1.0 / 2.0) / (1.0 / 2.0 + 1.0 / 3.5 + 1.0 / 4.0), fair[0], 1e-10)
    }

    @Test fun rejectsInvalidDecimalOdds() {
        assertThrows(IllegalArgumentException::class.java) {
            OddsMath.fairProbabilities(listOf(2.0, 1.0, 3.0))
        }
    }
}
