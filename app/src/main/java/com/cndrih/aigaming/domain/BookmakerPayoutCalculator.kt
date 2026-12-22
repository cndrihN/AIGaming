package com.cndrih.aigaming.domain

data class BookmakerPayoutEstimate(
    val stake: Double,
    val decimalOdds: Double,
    val grossReturn: Double,
    val netProfit: Double
)

/** Pure arithmetic for a hypothetical winning single selection; it does not suggest a stake. */
object BookmakerPayoutCalculator {
    fun calculate(stake: Double, decimalOdds: Double): BookmakerPayoutEstimate {
        require(stake.isFinite() && stake > 0.0 && stake <= 1_000_000.0) {
            "Illustrative stake must be greater than 0 and no more than 1,000,000."
        }
        require(decimalOdds.isFinite() && decimalOdds > 1.0 && decimalOdds <= 100_000.0) {
            "Decimal odds must be greater than 1.0 and within the supported range."
        }
        return BookmakerPayoutEstimate(
            stake = stake,
            decimalOdds = decimalOdds,
            grossReturn = stake * decimalOdds,
            netProfit = stake * (decimalOdds - 1.0)
        )
    }
}
