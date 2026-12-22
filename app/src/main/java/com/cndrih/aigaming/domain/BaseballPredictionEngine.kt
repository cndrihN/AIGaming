package com.cndrih.aigaming.domain

import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Transparent expected-runs baseline. Run-prevention adjustments are expressed in
 * runs per game and positive values suppress the opposing lineup's expected runs.
 * It is a research baseline, not a calibrated sportsbook-grade model.
 */
data class BaseballPredictionInput(
    val homeTeam: String,
    val awayTeam: String,
    val homeBaselineRuns: Double,
    val awayBaselineRuns: Double,
    val homeLineupAdjustmentRuns: Double = 0.0,
    val awayLineupAdjustmentRuns: Double = 0.0,
    val homeStartingPitcherPreventionRuns: Double = 0.0,
    val awayStartingPitcherPreventionRuns: Double = 0.0,
    val homeBullpenPreventionRuns: Double = 0.0,
    val awayBullpenPreventionRuns: Double = 0.0,
    /** Park run factor relative to a neutral park; 1.0 is neutral. */
    val parkRunFactor: Double = 1.0,
    val homeFieldAdjustmentRuns: Double = 0.15,
    val homeGamesUsed: Int,
    val awayGamesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank()) { "Both team names are required." }
        val values = listOf(homeBaselineRuns, awayBaselineRuns, homeLineupAdjustmentRuns,
            awayLineupAdjustmentRuns, homeStartingPitcherPreventionRuns,
            awayStartingPitcherPreventionRuns, homeBullpenPreventionRuns,
            awayBullpenPreventionRuns, parkRunFactor, homeFieldAdjustmentRuns)
        require(values.all { it.isFinite() }) { "Baseball inputs must be finite." }
        require(homeBaselineRuns in 0.5..15.0 && awayBaselineRuns in 0.5..15.0) {
            "Baseline expected runs must be between 0.5 and 15."
        }
        require(homeLineupAdjustmentRuns in -3.0..3.0 && awayLineupAdjustmentRuns in -3.0..3.0) {
            "Lineup adjustments must be between -3 and 3 runs."
        }
        require(homeStartingPitcherPreventionRuns in -3.0..3.0 &&
            awayStartingPitcherPreventionRuns in -3.0..3.0 &&
            homeBullpenPreventionRuns in -2.0..2.0 &&
            awayBullpenPreventionRuns in -2.0..2.0) {
            "Pitcher and bullpen adjustments are outside plausible limits."
        }
        require(parkRunFactor in 0.75..1.35) { "Park run factor must be between 0.75 and 1.35." }
        require(homeFieldAdjustmentRuns in -1.0..1.0) { "Home-field run adjustment must be between -1 and 1." }
        require(homeGamesUsed >= 0 && awayGamesUsed >= 0) { "Sample counts cannot be negative." }
        require(dataAgeMinutes >= 0) { "Data age cannot be negative." }
    }
}

data class BaseballPredictionResult(
    val expectedHomeRuns: Double,
    val expectedAwayRuns: Double,
    val expectedTotalRuns: Double,
    val homeWinProbability: Double,
    val awayWinProbability: Double,
    val overThresholdProbability: Double?,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = BaseballPredictionEngine.MODEL_NAME
) {
    init {
        require(expectedHomeRuns.isFinite() && expectedHomeRuns > 0.0)
        require(expectedAwayRuns.isFinite() && expectedAwayRuns > 0.0)
        require(kotlin.math.abs(homeWinProbability + awayWinProbability - 1.0) < 1e-9)
        require(homeWinProbability in 0.0..1.0 && awayWinProbability in 0.0..1.0)
        require(overThresholdProbability == null || overThresholdProbability in 0.0..1.0)
    }
}

object BaseballPredictionEngine {
    const val MODEL_NAME = "Baseball expected-runs baseline v1"

    fun predict(input: BaseballPredictionInput, totalRunsLine: Double? = null): BaseballPredictionResult {
        require(totalRunsLine == null || (totalRunsLine.isFinite() && totalRunsLine in 1.0..30.0)) {
            "Total runs line must be between 1 and 30."
        }
        val homeRuns = ((input.homeBaselineRuns + input.homeLineupAdjustmentRuns -
            input.awayStartingPitcherPreventionRuns - input.awayBullpenPreventionRuns +
            input.homeFieldAdjustmentRuns) * input.parkRunFactor).coerceAtLeast(0.05)
        val awayRuns = ((input.awayBaselineRuns + input.awayLineupAdjustmentRuns -
            input.homeStartingPitcherPreventionRuns - input.homeBullpenPreventionRuns) *
            input.parkRunFactor).coerceAtLeast(0.05)
        val homeWin = poissonHomeWinProbability(homeRuns, awayRuns)
        val total = homeRuns + awayRuns
        val over = totalRunsLine?.let {
            // Continuity-corrected normal approximation for the combined run total.
            (1.0 - normalCdf((it + 0.5 - total) / sqrt(total))).coerceIn(0.0, 1.0)
        }
        val sample = minOf(input.homeGamesUsed, input.awayGamesUsed)
        val quality = when {
            sample < 5 || input.dataAgeMinutes > 1440 -> EvidenceQuality.LIMITED
            sample < 15 || input.dataAgeMinutes > 240 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
        return BaseballPredictionResult(homeRuns, awayRuns, total, homeWin, 1.0 - homeWin, over, quality)
    }

    /** Independent Poisson scoring approximation; ties are split evenly (not extra-innings simulation). */
    private fun poissonHomeWinProbability(homeMean: Double, awayMean: Double): Double {
        fun probabilities(mean: Double): DoubleArray {
            val values = DoubleArray(41)
            values[0] = exp(-mean)
            for (i in 1 until values.size) values[i] = values[i - 1] * mean / i
            return values
        }
        val home = probabilities(homeMean)
        val away = probabilities(awayMean)
        var win = 0.0
        var tie = 0.0
        for (h in home.indices) for (a in away.indices) {
            when {
                h > a -> win += home[h] * away[a]
                h == a -> tie += home[h] * away[a]
            }
        }
        return (win + tie / 2.0).coerceIn(0.0, 1.0)
    }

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
