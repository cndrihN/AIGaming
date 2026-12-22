package com.cndrih.aigaming.data

data class LicensedProviderCoverage(
    val active: Boolean,
    val sportId: String,
    val competitionIds: Set<String>,
    val fromEpochMs: Long,
    val toEpochMs: Long,
    val historicalResults: Boolean,
    val appDisplay: Boolean
) {
    fun requireAllows(sport: String, competition: String, from: Long, to: Long) {
        if (!active || !historicalResults || !appDisplay || sportId != sport ||
            competition !in competitionIds || fromEpochMs <= 0L || toEpochMs < fromEpochMs ||
            fromEpochMs > from || toEpochMs < to
        ) {
            throw SecurityException("Provider licence does not cover the requested sport, competition and date range.")
        }
    }
}
