package com.cndrih.aigaming

import com.cndrih.aigaming.domain.BookmakerPayoutCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BookmakerPayoutCalculatorTest {
    @Test
    fun calculatesGrossReturnAndNetProfitForWinningSingle() {
        val estimate = BookmakerPayoutCalculator.calculate(stake = 10.0, decimalOdds = 2.5)
        assertEquals(25.0, estimate.grossReturn, 1e-9)
        assertEquals(15.0, estimate.netProfit, 1e-9)
        assertEquals(10.0, estimate.stake, 1e-9)
    }

    @Test
    fun rejectsInvalidStakeAndOdds() {
        assertThrows(IllegalArgumentException::class.java) {
            BookmakerPayoutCalculator.calculate(stake = 0.0, decimalOdds = 2.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BookmakerPayoutCalculator.calculate(stake = 10.0, decimalOdds = 1.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BookmakerPayoutCalculator.calculate(stake = Double.NaN, decimalOdds = 2.0)
        }
    }
}
