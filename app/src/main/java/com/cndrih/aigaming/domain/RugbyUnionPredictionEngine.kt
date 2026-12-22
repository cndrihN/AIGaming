package com.cndrih.aigaming.domain

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Transparent Rugby Union scoring baseline.
 *
 * Team expected points are estimated from attacking points per visit to the
 * opposition 22, opponent defensive points conceded per 22-entry visit, and
 * expected entries. Set-piece, discipline and roster adjustments are explicit.
 * Inputs must come from a verified provider or a documented analyst workflow.
 */
data class RugbyUnionPredictionInput(
    val homeTeam: String,
    val awayTeam: String,
    val homeAttackPointsPer22Entry: Double,
    val homeDefencePointsAllowedPer22Entry: Double,
    val awayAttackPointsPer22Entry: Double,
    val awayDefencePointsAllowedPer22Entry: Double,
    val expected22EntriesPerTeam: Double,
    val homeSetPiecePointsAdjustment: Double = 0.0,
    val awaySetPiecePointsAdjustment: Double = 0.0,
    val homeDisciplinePointsAdjustment: Double = 0.0,
    val awayDisciplinePointsAdjustment: Double = 0.0,
    val homeRosterPointsAdjustment: Double = 0.0,
    val awayRosterPointsAdjustment: Double = 0.0,
    val homeAdvantagePoints: Double = 2.0,
    val marginStandardDeviation: Double = 12.0,
    val homeMatchesUsed: Int,
    val awayMatchesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank()) { "Both team names are required." }
        require(homeTeam.trim().lowercase() != awayTeam.trim().lowercase()) { "Teams must be different." }
        val rates = listOf(homeAttackPointsPer22Entry, homeDefencePointsAllowedPer22Entry,
            awayAttackPointsPer22Entry, awayDefencePointsAllowedPer22Entry)
        require(rates.all { it.isFinite() && it in 0.0..15.0 }) {
            "Points per 22-entry must be finite and between 0 and 15."
        }
        require(expected22EntriesPerTeam.isFinite() && expected22EntriesPerTeam in 2.0..20.0) {
            "Expected 22 entries per team must be between 2 and 20."
        }
        val adjustments = listOf(homeSetPiecePointsAdjustment, awaySetPiecePointsAdjustment,
            homeDisciplinePointsAdjustment, awayDisciplinePointsAdjustment,
            homeRosterPointsAdjustment, awayRosterPointsAdjustment, homeAdvantagePoints)
        require(adjustments.all { it.isFinite() && it in -30.0..30.0 }) {
            "Set-piece, discipline, roster and home adjustments must be between -30 and 30."
        }
        require(marginStandardDeviation.isFinite() && marginStandardDeviation in 5.0..35.0) {
            "Margin standard deviation must be between 5 and 35 points."
        }
        require(homeMatchesUsed >= 0 && awayMatchesUsed >= 0) { "Sample counts cannot be negative." }
        require(dataAgeMinutes >= 0) { "Data age cannot be negative." }
    }
}

data class RugbyUnionPredictionResult(
    val homeWinProbability: Double,
    val drawProbability: Double,
    val awayWinProbability: Double,
    val expectedHomePoints: Double,
    val expectedAwayPoints: Double,
    val expectedTotalPoints: Double,
    val expectedPointMargin: Double,
    val overThresholdProbability: Double?,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = RugbyUnionPredictionEngine.MODEL_NAME
) {
    init {
        require(listOf(homeWinProbability, drawProbability, awayWinProbability).all { it.isFinite() && it in 0.0..1.0 })
        require(abs(homeWinProbability + drawProbability + awayWinProbability - 1.0) < 1e-8)
        require(listOf(expectedHomePoints, expectedAwayPoints, expectedTotalPoints, expectedPointMargin).all { it.isFinite() })
        require(overThresholdProbability == null || (overThresholdProbability.isFinite() && overThresholdProbability in 0.0..1.0))
    }
}

object RugbyUnionPredictionEngine {
    const val MODEL_NAME = "Rugby Union 22-entry scoring baseline v1"

    fun predict(input: RugbyUnionPredictionInput, totalPointsLine: Double? = null): RugbyUnionPredictionResult {
        require(totalPointsLine == null || (totalPointsLine.isFinite() && totalPointsLine in 10.0..120.0)) {
            "Total points line must be between 10 and 120."
        }
        val homeBaseRate = (input.homeAttackPointsPer22Entry + input.awayDefencePointsAllowedPer22Entry) / 2.0
        val awayBaseRate = (input.awayAttackPointsPer22Entry + input.homeDefencePointsAllowedPer22Entry) / 2.0
        val homePoints = homeBaseRate * input.expected22EntriesPerTeam +
            input.homeSetPiecePointsAdjustment + input.homeDisciplinePointsAdjustment +
            input.homeRosterPointsAdjustment + input.homeAdvantagePoints
        val awayPoints = awayBaseRate * input.expected22EntriesPerTeam +
            input.awaySetPiecePointsAdjustment + input.awayDisciplinePointsAdjustment +
            input.awayRosterPointsAdjustment
        val margin = homePoints - awayPoints
        val total = homePoints + awayPoints
        val sd = input.marginStandardDeviation
        val homeWin = normalCdf((margin - 0.5) / sd)
        val awayWin = 1.0 - normalCdf((margin + 0.5) / sd)
        val draw = (1.0 - homeWin - awayWin).coerceIn(0.0, 1.0)
        val outcomeTotal = homeWin + draw + awayWin
        val over = totalPointsLine?.let {
            (1.0 - normalCdf((it - total) / (sd * sqrt(2.0)))).coerceIn(0.0, 1.0)
        }
        val sample = minOf(input.homeMatchesUsed, input.awayMatchesUsed)
        val quality = when {
            sample < 5 || input.dataAgeMinutes > 1440 -> EvidenceQuality.LIMITED
            sample < 10 || input.dataAgeMinutes > 240 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
        return RugbyUnionPredictionResult(
            homeWinProbability = homeWin / outcomeTotal,
            drawProbability = draw / outcomeTotal,
            awayWinProbability = awayWin / outcomeTotal,
            expectedHomePoints = homePoints,
            expectedAwayPoints = awayPoints,
            expectedTotalPoints = total,
            expectedPointMargin = margin,
            overThresholdProbability = over,
            evidenceQuality = quality
        )
    }

    // Abramowitz-Stegun erf approximation, used for a transparent normal-CDF approximation.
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
