package com.cndrih.aigaming.data

/** Deterministic local arithmetic for an AI-researched reference quote. */
object AiCurrencyMath {
    fun convert(amount: Double, targetPerUnit: Double): Double {
        require(amount.isFinite() && amount >= 0.0) { "Amount must be a finite non-negative number." }
        require(targetPerUnit.isFinite() && targetPerUnit > 0.0) { "Exchange rate must be positive and finite." }
        val converted = amount * targetPerUnit
        require(converted.isFinite()) { "Converted amount is outside the supported numeric range." }
        return converted
    }
}
