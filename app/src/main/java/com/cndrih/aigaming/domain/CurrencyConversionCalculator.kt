package com.cndrih.aigaming.domain

import com.cndrih.aigaming.data.CurrencyConversion
import com.cndrih.aigaming.data.CurrencyRateSnapshot
import java.util.Locale

/** Converts with deterministic arithmetic. AI explanations must never replace these source rates. */
object CurrencyConversionCalculator {
    fun toTarget(
        amount: Double,
        sourceCode: String,
        targetCode: String,
        snapshot: CurrencyRateSnapshot
    ): CurrencyConversion {
        require(amount.isFinite() && amount >= 0.0 && amount <= 1.0e12) {
            "Amount must be finite, non-negative and within the supported range."
        }
        val source = sourceCode.trim().uppercase(Locale.US)
        val target = targetCode.trim().uppercase(Locale.US)
        require(source.matches(Regex("[A-Z]{3}")) && target.matches(Regex("[A-Z]{3}"))) {
            "Use three-letter ISO 4217 currency codes."
        }
        require(snapshot.baseCode == target) {
            "The rate snapshot must use " + target + " as its base currency."
        }
        val sourcePerTarget = snapshot.rates[source]
            ?: throw IllegalArgumentException("The rate provider does not currently support " + source + ".")
        val effectiveRate = 1.0 / sourcePerTarget
        val targetAmount = amount / sourcePerTarget
        require(targetAmount.isFinite()) { "Converted amount is outside the supported range." }
        return CurrencyConversion(
            sourceAmount = amount,
            sourceCode = source,
            targetAmount = targetAmount,
            targetCode = target,
            rateSourcePerTarget = sourcePerTarget,
            effectiveRate = effectiveRate,
            rateDateUnixSeconds = snapshot.lastUpdateUnixSeconds
        )
    }
}
