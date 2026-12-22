package com.cndrih.aigaming.domain

import kotlin.math.exp
import kotlin.math.sqrt

enum class CricketFormat { TEST, ODI, T20 }
enum class CricketTossDecision { BAT, FIELD }

data class CricketPredictionInput(
    val format: CricketFormat,
    val homeTeam: String,
    val awayTeam: String,
    val homeBattingRunsPerOver: Double,
    val awayBattingRunsPerOver: Double,
    val homeBowlingRunsConcededPerOver: Double,
    val awayBowlingRunsConcededPerOver: Double,
    val expectedOversPerInnings: Double,
    val homeWicketSurvivalFactor: Double = 0.92,
    val awayWicketSurvivalFactor: Double = 0.92,
    val tossWinner: String? = null,
    val tossDecision: CricketTossDecision? = null,
    val pitchRunMultiplier: Double = 1.0,
    val weatherLostOversFraction: Double = 0.0,
    val homeConditionsAdjustmentRuns: Double = 0.0,
    val awayConditionsAdjustmentRuns: Double = 0.0,
    val testDrawPropensity: Double = 0.18,
    val homeMatchesUsed: Int,
    val awayMatchesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank() && homeTeam != awayTeam)
        require(listOf(homeBattingRunsPerOver, awayBattingRunsPerOver, homeBowlingRunsConcededPerOver,
            awayBowlingRunsConcededPerOver, expectedOversPerInnings, homeWicketSurvivalFactor,
            awayWicketSurvivalFactor, pitchRunMultiplier, weatherLostOversFraction,
            homeConditionsAdjustmentRuns, awayConditionsAdjustmentRuns, testDrawPropensity).all { it.isFinite() })
        require(homeBattingRunsPerOver in 1.0..15.0 && awayBattingRunsPerOver in 1.0..15.0)
        require(homeBowlingRunsConcededPerOver in 1.0..15.0 && awayBowlingRunsConcededPerOver in 1.0..15.0)
        val oversRange = when (format) { CricketFormat.TEST -> 30.0..90.0; CricketFormat.ODI -> 5.0..50.0; CricketFormat.T20 -> 5.0..20.0 }
        require(expectedOversPerInnings in oversRange) { "Expected overs are outside the selected cricket format." }
        require(homeWicketSurvivalFactor in 0.35..1.15 && awayWicketSurvivalFactor in 0.35..1.15)
        require(pitchRunMultiplier in 0.75..1.3 && weatherLostOversFraction in 0.0..0.8)
        require(homeConditionsAdjustmentRuns in -60.0..60.0 && awayConditionsAdjustmentRuns in -60.0..60.0)
        require(testDrawPropensity in 0.0..0.75)
        require(homeMatchesUsed >= 0 && awayMatchesUsed >= 0 && dataAgeMinutes >= 0)
        require((tossWinner == null && tossDecision == null) || (tossWinner in setOf(homeTeam, awayTeam) && tossDecision != null))
        require(format == CricketFormat.TEST || testDrawPropensity == 0.18 || testDrawPropensity == 0.0)
    }
}

data class CricketPredictionResult(
    val format: CricketFormat,
    val expectedHomeRuns: Double,
    val expectedAwayRuns: Double,
    val expectedTotalRuns: Double,
    val expectedRunMargin: Double,
    val homeWinProbability: Double,
    val drawOrTieProbability: Double,
    val awayWinProbability: Double,
    val expectedOversPerInnings: Double,
    val inningsPerTeam: Int,
    val evidenceQuality: EvidenceQuality,
    val modelName: String
) {
    init {
        require(listOf(homeWinProbability, drawOrTieProbability, awayWinProbability).all { it in 0.0..1.0 })
        require(kotlin.math.abs(homeWinProbability + drawOrTieProbability + awayWinProbability - 1.0) < 1e-8)
    }
}

object CricketPredictionEngine {
    fun predict(input: CricketPredictionInput): CricketPredictionResult {
        val innings = if (input.format == CricketFormat.TEST) 2 else 1
        val overs = input.expectedOversPerInnings * (1.0 - input.weatherLostOversFraction)
        val homeRate = (input.homeBattingRunsPerOver + input.awayBowlingRunsConcededPerOver) / 2.0
        val awayRate = (input.awayBattingRunsPerOver + input.homeBowlingRunsConcededPerOver) / 2.0
        var homeRuns = homeRate * overs * innings * input.homeWicketSurvivalFactor * input.pitchRunMultiplier
        var awayRuns = awayRate * overs * innings * input.awayWicketSurvivalFactor * input.pitchRunMultiplier
        if (input.tossWinner != null) {
            val tossRuns = if (input.format == CricketFormat.TEST) 5.0 else if (input.format == CricketFormat.ODI) 4.0 else 2.0
            val battingFirst = input.tossDecision == CricketTossDecision.BAT
            val homeWon = input.tossWinner == input.homeTeam
            val homeTossDelta = if (homeWon == battingFirst) tossRuns else -tossRuns
            homeRuns += homeTossDelta
            awayRuns -= homeTossDelta
        }
        homeRuns = (homeRuns + input.homeConditionsAdjustmentRuns).coerceAtLeast(0.0)
        awayRuns = (awayRuns + input.awayConditionsAdjustmentRuns).coerceAtLeast(0.0)
        val margin = homeRuns - awayRuns
        val sd = when (input.format) { CricketFormat.TEST -> 85.0; CricketFormat.ODI -> 38.0; CricketFormat.T20 -> 22.0 }
        val winDecisionProbability = cdf(margin / sd)
        val lossDecisionProbability = cdf(-margin / sd)
        val tieBand = if (input.format == CricketFormat.TEST) 0.0 else (cdf((0.5 - margin) / sd) - cdf((-0.5 - margin) / sd)).coerceIn(0.0, 0.08)
        val draw = if (input.format == CricketFormat.TEST) {
            (input.testDrawPropensity + input.weatherLostOversFraction * 0.7).coerceIn(0.0, 0.9)
        } else tieBand
        val decisive = 1.0 - draw
        val home = if (input.format == CricketFormat.TEST) winDecisionProbability * decisive else cdf((margin - 0.5) / sd).coerceIn(0.0, decisive)
        val away = if (input.format == CricketFormat.TEST) 1.0 - draw - home else cdf((-margin - 0.5) / sd).coerceIn(0.0, decisive - home)
        val sample = minOf(input.homeMatchesUsed, input.awayMatchesUsed)
        val evidence = when { sample < 5 || input.dataAgeMinutes > 1440 -> EvidenceQuality.LIMITED; sample < 10 || input.dataAgeMinutes > 240 -> EvidenceQuality.MODERATE; else -> EvidenceQuality.GOOD }
        return CricketPredictionResult(input.format, homeRuns, awayRuns, homeRuns + awayRuns, margin, home, draw, away,
            overs, innings, evidence, when(input.format) {
                CricketFormat.TEST -> "Cricket Test innings baseline v1"
                CricketFormat.ODI -> "Cricket ODI innings baseline v1"
                CricketFormat.T20 -> "Cricket T20 innings baseline v1"
            })
    }

    private fun cdf(value: Double): Double {
        val x = value / sqrt(2.0); val sign = if (x < 0) -1.0 else 1.0; val z = kotlin.math.abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * z)
        val erf = 1.0 - (((((1.061405429*t-1.453152027)*t)+1.421413741)*t-0.284496736)*t+0.254829592)*t*exp(-z*z)
        return (0.5 * (1.0 + sign * erf)).coerceIn(0.0, 1.0)
    }
}
