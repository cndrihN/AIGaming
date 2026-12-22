package com.cndrih.aigaming.domain

import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Transparent American-football scoring baseline. Inputs are team-level rates from
 * a verified data source; this engine does not fetch or validate provider data.
 */
data class AmericanFootballPredictionInput(
    val homeTeam: String,
    val awayTeam: String,
    val homeOffensivePointsPerDrive: Double,
    val homeDefensivePointsAllowedPerDrive: Double,
    val awayOffensivePointsPerDrive: Double,
    val awayDefensivePointsAllowedPerDrive: Double,
    val expectedDrivesPerTeam: Double,
    val homeTurnoverPointsAdjustment: Double = 0.0,
    val awayTurnoverPointsAdjustment: Double = 0.0,
    val homeSpecialTeamsPointsAdjustment: Double = 0.0,
    val awaySpecialTeamsPointsAdjustment: Double = 0.0,
    val homeRosterPointsAdjustment: Double = 0.0,
    val awayRosterPointsAdjustment: Double = 0.0,
    val homeFieldPoints: Double = 1.5,
    val marginStandardDeviation: Double = 14.0,
    val homeGamesUsed: Int,
    val awayGamesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank()) { "Both team names are required." }
        val values = listOf(homeOffensivePointsPerDrive, homeDefensivePointsAllowedPerDrive,
            awayOffensivePointsPerDrive, awayDefensivePointsAllowedPerDrive, expectedDrivesPerTeam,
            homeTurnoverPointsAdjustment, awayTurnoverPointsAdjustment,
            homeSpecialTeamsPointsAdjustment, awaySpecialTeamsPointsAdjustment,
            homeRosterPointsAdjustment, awayRosterPointsAdjustment, homeFieldPoints,
            marginStandardDeviation)
        require(values.all { it.isFinite() }) { "American football inputs must be finite." }
        require(listOf(homeOffensivePointsPerDrive, homeDefensivePointsAllowedPerDrive,
            awayOffensivePointsPerDrive, awayDefensivePointsAllowedPerDrive).all { it in 0.0..8.0 }) {
            "Points per drive must be between 0 and 8."
        }
        require(expectedDrivesPerTeam in 4.0..20.0) { "Expected drives per team must be between 4 and 20." }
        require(listOf(homeTurnoverPointsAdjustment, awayTurnoverPointsAdjustment,
            homeSpecialTeamsPointsAdjustment, awaySpecialTeamsPointsAdjustment,
            homeRosterPointsAdjustment, awayRosterPointsAdjustment).all { it in -21.0..21.0 }) {
            "Team adjustments must be between -21 and 21 points."
        }
        require(homeFieldPoints in -7.0..7.0) { "Home-field adjustment must be between -7 and 7 points." }
        require(marginStandardDeviation in 7.0..28.0) { "Margin standard deviation must be between 7 and 28 points." }
        require(homeGamesUsed >= 0 && awayGamesUsed >= 0) { "Sample counts cannot be negative." }
        require(dataAgeMinutes >= 0) { "Data age cannot be negative." }
    }
}

data class AmericanFootballPredictionResult(
    val homeWinProbability: Double,
    val awayWinProbability: Double,
    val expectedHomePoints: Double,
    val expectedAwayPoints: Double,
    val expectedTotalPoints: Double,
    val expectedPointMargin: Double,
    val overThresholdProbability: Double?,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = AmericanFootballPredictionEngine.MODEL_NAME
) {
    init {
        require(homeWinProbability in 0.0..1.0 && awayWinProbability in 0.0..1.0)
        require(kotlin.math.abs(homeWinProbability + awayWinProbability - 1.0) < 1e-9)
        require(expectedHomePoints.isFinite() && expectedAwayPoints.isFinite() && expectedTotalPoints.isFinite())
        require(overThresholdProbability == null || overThresholdProbability in 0.0..1.0)
    }
}

object AmericanFootballPredictionEngine {
    const val MODEL_NAME = "American football drive-efficiency baseline v1"

    fun predict(input: AmericanFootballPredictionInput, totalPointsLine: Double? = null): AmericanFootballPredictionResult {
        require(totalPointsLine == null || (totalPointsLine.isFinite() && totalPointsLine in 10.0..100.0)) {
            "Total points line must be between 10 and 100."
        }
        val homeRate = (input.homeOffensivePointsPerDrive + input.awayDefensivePointsAllowedPerDrive) / 2.0
        val awayRate = (input.awayOffensivePointsPerDrive + input.homeDefensivePointsAllowedPerDrive) / 2.0
        val homePoints = homeRate * input.expectedDrivesPerTeam + input.homeTurnoverPointsAdjustment +
            input.homeSpecialTeamsPointsAdjustment + input.homeRosterPointsAdjustment + input.homeFieldPoints
        val awayPoints = awayRate * input.expectedDrivesPerTeam + input.awayTurnoverPointsAdjustment +
            input.awaySpecialTeamsPointsAdjustment + input.awayRosterPointsAdjustment
        val margin = homePoints - awayPoints
        val total = homePoints + awayPoints
        val overSd = input.marginStandardDeviation * sqrt(2.0)
        val over = totalPointsLine?.let { (1.0 - normalCdf((it - total) / overSd)).coerceIn(0.0, 1.0) }
        val homeWin = normalCdf(margin / input.marginStandardDeviation).coerceIn(0.0, 1.0)
        val minimumSample = minOf(input.homeGamesUsed, input.awayGamesUsed)
        val quality = when {
            minimumSample < 5 || input.dataAgeMinutes > 1440 -> EvidenceQuality.LIMITED
            minimumSample < 10 || input.dataAgeMinutes > 240 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
        return AmericanFootballPredictionResult(homeWin, 1.0 - homeWin, homePoints, awayPoints,
            total, margin, over, quality)
    }

    // Abramowitz-Stegun approximation to the standard normal CDF.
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
