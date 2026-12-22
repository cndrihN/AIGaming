package com.cndrih.aigaming.domain

data class BookmakerPayoutEstimate(
    val stake: Double,
    val decimalOdds: Double,
    val grossReturn: Double,
    val netProfit: Double
)

data class AccumulatorPayoutEstimate(
    val stake: Double,
    val legOdds: List<Double>,
    val combinedOdds: Double,
    val grossReturn: Double,
    val netProfit: Double
)

data class EachWayPayoutEstimate(
    val totalStake: Double,
    val winStake: Double,
    val placeStake: Double,
    val decimalOdds: Double,
    val placeFractionDenominator: Int,
    val placeOdds: Double,
    val grossReturnIfWinner: Double,
    val netProfitIfWinner: Double,
    val grossReturnIfPlacedOnly: Double,
    val netProfitIfPlacedOnly: Double,
    val grossReturnIfUnplaced: Double,
    val netProfitIfUnplaced: Double
)

/** Pure arithmetic for hypothetical payouts. It does not recommend or place a stake. */
object BookmakerPayoutCalculator {
    fun calculate(stake: Double, decimalOdds: Double): BookmakerPayoutEstimate {
        validateStake(stake)
        validateOdds(decimalOdds)
        return BookmakerPayoutEstimate(
            stake = stake,
            decimalOdds = decimalOdds,
            grossReturn = stake * decimalOdds,
            netProfit = stake * (decimalOdds - 1.0)
        )
    }

    fun calculateAccumulator(stake: Double, decimalLegOdds: List<Double>): AccumulatorPayoutEstimate {
        validateStake(stake)
        require(decimalLegOdds.size in 2..20) { "An accumulator requires 2 to 20 legs." }
        decimalLegOdds.forEach(::validateOdds)
        val combined = decimalLegOdds.fold(1.0) { total, price ->
            require(total <= 100_000.0 / price) { "Combined odds exceed the supported limit." }
            total * price
        }
        val estimate = calculate(stake, combined)
        return AccumulatorPayoutEstimate(stake, decimalLegOdds.toList(), combined, estimate.grossReturn, estimate.netProfit)
    }

    /**
     * Each-way is two equal stakes: one win bet and one place bet.
     * placeFractionDenominator=5 means place odds are 1 + (win odds - 1) / 5.
     * Dead heats, deductions, non-runner rules and bookmaker-specific place terms are not modelled.
     */
    fun calculateEachWay(
        totalStake: Double,
        decimalOdds: Double,
        placeFractionDenominator: Int
    ): EachWayPayoutEstimate {
        validateStake(totalStake)
        validateOdds(decimalOdds)
        require(placeFractionDenominator in 2..10) { "Place fraction denominator must be between 2 and 10." }
        val half = totalStake / 2.0
        val placeOdds = 1.0 + (decimalOdds - 1.0) / placeFractionDenominator
        val winGross = half * decimalOdds + half * placeOdds
        val placeOnlyGross = half * placeOdds
        return EachWayPayoutEstimate(
            totalStake, half, half, decimalOdds, placeFractionDenominator, placeOdds,
            winGross, winGross - totalStake,
            placeOnlyGross, placeOnlyGross - totalStake,
            0.0, -totalStake
        )
    }

    private fun validateStake(stake: Double) {
        require(stake.isFinite() && stake > 0.0 && stake <= 1_000_000.0) {
            "Illustrative stake must be greater than 0 and no more than 1,000,000."
        }
    }

    private fun validateOdds(decimalOdds: Double) {
        require(decimalOdds.isFinite() && decimalOdds > 1.0 && decimalOdds <= 100_000.0) {
            "Decimal odds must be greater than 1.0 and within the supported range."
        }
    }
}
