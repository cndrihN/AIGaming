package com.cndrih.aigaming.domain

import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Possession-based basketball baseline. Ratings are points scored/allowed per 100
 * possessions. Inputs must come from verified, timestamped team data.
 */
data class BasketballPredictionInput(
    val homeTeam: String,
    val awayTeam: String,
    val homeOffensiveRating: Double,
    val homeDefensiveRating: Double,
    val awayOffensiveRating: Double,
    val awayDefensiveRating: Double,
    val expectedPace: Double,
    val homeCourtAdvantagePoints: Double = 2.0,
    val homeRosterAdjustmentPoints: Double = 0.0,
    val awayRosterAdjustmentPoints: Double = 0.0,
    val marginStandardDeviation: Double = 12.0,
    val homeGamesUsed: Int,
    val awayGamesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank()) { "Both team names are required." }
        listOf(homeOffensiveRating, homeDefensiveRating, awayOffensiveRating, awayDefensiveRating,
            expectedPace, homeCourtAdvantagePoints, homeRosterAdjustmentPoints,
            awayRosterAdjustmentPoints, marginStandardDeviation).forEach {
            require(it.isFinite()) { "Basketball model inputs must be finite." }
        }
        require(listOf(homeOffensiveRating, homeDefensiveRating, awayOffensiveRating, awayDefensiveRating)
            .all { it in 50.0..180.0 }) { "Ratings must be points per 100 possessions in a plausible range." }
        require(expectedPace in 50.0..130.0) { "Expected pace must be between 50 and 130 possessions." }
        require(marginStandardDeviation in 4.0..30.0) { "Margin standard deviation must be between 4 and 30 points." }
        require(homeCourtAdvantagePoints in -10.0..10.0) { "Home-court adjustment is outside the allowed range." }
        require(homeRosterAdjustmentPoints in -30.0..30.0 && awayRosterAdjustmentPoints in -30.0..30.0) {
            "Roster adjustments must be between -30 and 30 points."
        }
        require(homeGamesUsed >= 0 && awayGamesUsed >= 0) { "Sample counts cannot be negative." }
        require(dataAgeMinutes >= 0) { "Data age cannot be negative." }
    }
}

data class BasketballPredictionResult(
    val homeWinProbability: Double,
    val awayWinProbability: Double,
    val expectedHomePoints: Double,
    val expectedAwayPoints: Double,
    val expectedTotalPoints: Double,
    val expectedPointMargin: Double,
    val overThresholdProbability: Double?,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = BasketballPredictionEngine.MODEL_NAME
) {
    init {
        require(kotlin.math.abs(homeWinProbability + awayWinProbability - 1.0) < 1e-9)
        require(homeWinProbability in 0.0..1.0 && awayWinProbability in 0.0..1.0)
        require(expectedHomePoints.isFinite() && expectedAwayPoints.isFinite())
        require(overThresholdProbability == null || overThresholdProbability in 0.0..1.0)
    }
}

object BasketballPredictionEngine {
    const val MODEL_NAME = "Basketball possession efficiency baseline v1"

    fun predict(input: BasketballPredictionInput, totalPointsLine: Double? = null): BasketballPredictionResult {
        require(totalPointsLine == null || (totalPointsLine.isFinite() && totalPointsLine in 50.0..400.0)) {
            "Total points line must be between 50 and 400."
        }
        val homePoints = ((input.homeOffensiveRating + input.awayDefensiveRating) / 2.0) *
            input.expectedPace / 100.0 + input.homeCourtAdvantagePoints + input.homeRosterAdjustmentPoints
        val awayPoints = ((input.awayOffensiveRating + input.homeDefensiveRating) / 2.0) *
            input.expectedPace / 100.0 + input.awayRosterAdjustmentPoints
        val margin = homePoints - awayPoints
        val homeWin = normalCdf(margin / input.marginStandardDeviation)
        val total = homePoints + awayPoints
        // Approximate total-points SD scales with pace; explicitly a market-line baseline.
        val totalSd = input.marginStandardDeviation * sqrt(2.0)
        val over = totalPointsLine?.let { (1.0 - normalCdf((it - total) / totalSd)).coerceIn(0.0, 1.0) }

        return BasketballPredictionResult(
            homeWinProbability = homeWin,
            awayWinProbability = 1.0 - homeWin,
            expectedHomePoints = homePoints,
            expectedAwayPoints = awayPoints,
            expectedTotalPoints = total,
            expectedPointMargin = margin,
            overThresholdProbability = over,
            evidenceQuality = when {
                minOf(input.homeGamesUsed, input.awayGamesUsed) < 5 || input.dataAgeMinutes > 1440 -> EvidenceQuality.LIMITED
                minOf(input.homeGamesUsed, input.awayGamesUsed) < 10 || input.dataAgeMinutes > 240 -> EvidenceQuality.MODERATE
                else -> EvidenceQuality.GOOD
            }
        )
    }

    // Abramowitz-Stegun approximation of the standard normal CDF.
    private fun normalCdf(value: Double): Double {
        val x = value / sqrt(2.0)
        val sign = if (x < 0.0) -1.0 else 1.0
        val z = kotlin.math.abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * z)
        val erf = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t -
            0.284496736) * t + 0.254829592) * t * exp(-z * z)
        return (0.5 * (1.0 + sign * erf)).coerceIn(0.0, 1.0)
    }
}
