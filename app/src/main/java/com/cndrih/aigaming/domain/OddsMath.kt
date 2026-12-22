package com.cndrih.aigaming.domain

/** Removes the proportional bookmaker margin from a mutually exclusive market. */
object OddsMath {
    fun fairProbabilities(decimalOdds: List<Double>): List<Double> {
        require(decimalOdds.isNotEmpty()) { "At least one outcome is required." }
        require(decimalOdds.all { it.isFinite() && it > 1.0 }) {
            "Decimal odds must be finite values greater than 1.0."
        }
        val implied = decimalOdds.map { 1.0 / it }
        val total = implied.sum()
        require(total > 0.0 && total.isFinite()) { "Invalid implied probability total." }
        return implied.map { it / total }
    }

    fun overround(decimalOdds: List<Double>): Double {
        require(decimalOdds.isNotEmpty() && decimalOdds.all { it.isFinite() && it > 1.0 })
        return decimalOdds.sumOf { 1.0 / it } - 1.0
    }
}
