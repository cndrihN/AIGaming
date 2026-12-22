package com.cndrih.aigaming

import com.cndrih.aigaming.domain.BookmakerPayoutCalculator
import org.junit.Assert.*
import org.junit.Test

class BookmakerPayoutCalculatorTest {
    @Test fun calculatesGrossReturnAndNetProfitForWinningSingle() {
        val estimate = BookmakerPayoutCalculator.calculate(stake = 10.0, decimalOdds = 2.5)
        assertEquals(25.0, estimate.grossReturn, 1e-9)
        assertEquals(15.0, estimate.netProfit, 1e-9)
        assertEquals(10.0, estimate.stake, 1e-9)
    }

    @Test fun calculatesAccumulatorUsingProductOfLegOdds() {
        val estimate = BookmakerPayoutCalculator.calculateAccumulator(10.0, listOf(2.0, 1.5, 1.2))
        assertEquals(3.6, estimate.combinedOdds, 1e-9)
        assertEquals(36.0, estimate.grossReturn, 1e-9)
        assertEquals(26.0, estimate.netProfit, 1e-9)
    }

    @Test fun eachWayHasSeparateWinPlaceAndUnplacedReturns() {
        val estimate = BookmakerPayoutCalculator.calculateEachWay(10.0, 5.0, 4)
        // The total each-way stake is split equally between the win and place bets.
        assertEquals(5.0, estimate.winStake, 1e-9)
        assertEquals(5.0, estimate.placeStake, 1e-9)
        assertEquals(2.0, estimate.placeOdds, 1e-9)
        assertEquals(35.0, estimate.grossReturnIfWinner, 1e-9)
        assertEquals(25.0, estimate.netProfitIfWinner, 1e-9)
        assertEquals(10.0, estimate.grossReturnIfPlacedOnly, 1e-9)
        assertEquals(0.0, estimate.netProfitIfPlacedOnly, 1e-9)
        assertEquals(-10.0, estimate.netProfitIfUnplaced, 1e-9)
    }

    @Test fun rejectsInvalidStakeOddsAndAccumulatorInputs() {
        assertThrows(IllegalArgumentException::class.java) { BookmakerPayoutCalculator.calculate(0.0, 2.0) }
        assertThrows(IllegalArgumentException::class.java) { BookmakerPayoutCalculator.calculate(10.0, 1.0) }
        assertThrows(IllegalArgumentException::class.java) { BookmakerPayoutCalculator.calculate(Double.NaN, 2.0) }
        assertThrows(IllegalArgumentException::class.java) { BookmakerPayoutCalculator.calculateAccumulator(10.0, listOf(2.0)) }
        assertThrows(IllegalArgumentException::class.java) { BookmakerPayoutCalculator.calculateEachWay(10.0, 1.5, 1) }
    }
}
