package com.cndrih.aigaming.data

data class CurrencyRateSnapshot(
    val baseCode: String,
    val rates: Map<String, Double>,
    val lastUpdateUnixSeconds: Long,
    val nextUpdateUnixSeconds: Long,
    val retrievedAtEpochMs: Long,
    val provider: String = "ExchangeRate-API"
) {
    init {
        require(baseCode.matches(Regex("[A-Z]{3}"))) { "Base currency must be an ISO 4217 code." }
        require(rates.isNotEmpty()) { "At least one currency rate is required." }
        require(rates.all { it.key.matches(Regex("[A-Z]{3}")) && it.value.isFinite() && it.value > 0.0 }) {
            "Currency rates must be positive finite values with ISO currency codes."
        }
        require(lastUpdateUnixSeconds > 0L && nextUpdateUnixSeconds > lastUpdateUnixSeconds) {
            "The exchange-rate update timestamps are invalid."
        }
    }
}

data class CurrencyConversion(
    val sourceAmount: Double,
    val sourceCode: String,
    val targetAmount: Double,
    val targetCode: String,
    val rateSourcePerTarget: Double,
    val effectiveRate: Double,
    val rateDateUnixSeconds: Long
)
