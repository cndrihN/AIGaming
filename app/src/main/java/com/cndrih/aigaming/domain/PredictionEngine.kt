package com.cndrih.aigaming.domain

import kotlin.math.exp

enum class MatchOutcome { HOME_WIN, DRAW, AWAY_WIN }
enum class EvidenceQuality { LIMITED, MODERATE, GOOD }

data class PredictionInput(
    val homeTeam: String,
    val awayTeam: String,
    val homeExpectedGoals: Double,
    val awayExpectedGoals: Double,
    val homeMatchesUsed: Int,
    val awayMatchesUsed: Int,
    val dataAgeMinutes: Int
) {
    init {
        require(homeTeam.isNotBlank() && awayTeam.isNotBlank()) { "Both team names are required." }
        require(homeExpectedGoals.isFinite() && homeExpectedGoals in 0.0..8.0) {
            "Home expected goals must be between 0 and 8."
        }
        require(awayExpectedGoals.isFinite() && awayExpectedGoals in 0.0..8.0) {
            "Away expected goals must be between 0 and 8."
        }
        require(homeMatchesUsed >= 0 && awayMatchesUsed >= 0) { "Sample counts cannot be negative." }
        require(dataAgeMinutes >= 0) { "Data age cannot be negative." }
    }
}

data class ScoreProbability(
    val homeGoals: Int,
    val awayGoals: Int,
    val probability: Double
)

data class PredictionResult(
    val homeWinProbability: Double,
    val drawProbability: Double,
    val awayWinProbability: Double,
    val over25Probability: Double,
    val bothTeamsToScoreProbability: Double,
    val mostLikelyScores: List<ScoreProbability>,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = PredictionEngine.MODEL_NAME
)

/**
 * Independent Poisson scoring baseline.
 *
 * Expected-goal inputs must come from a separately validated process. This engine
 * does not fetch team form, lineups, injuries, weather or bookmaker odds.
 */
object PredictionEngine {
    const val MODEL_NAME = "Poisson xG baseline v1"
    private const val MAX_GOALS_BUCKET = 20 // final bucket represents 20+ goals

    fun predict(input: PredictionInput): PredictionResult {
        val homeDistribution = poissonDistribution(input.homeExpectedGoals)
        val awayDistribution = poissonDistribution(input.awayExpectedGoals)

        var homeWin = 0.0
        var draw = 0.0
        var awayWin = 0.0
        var over25 = 0.0
        var bothTeamsScore = 0.0
        val scorelines = mutableListOf<ScoreProbability>()

        for (homeGoals in homeDistribution.indices) {
            for (awayGoals in awayDistribution.indices) {
                val probability = homeDistribution[homeGoals] * awayDistribution[awayGoals]
                when {
                    homeGoals > awayGoals -> homeWin += probability
                    homeGoals == awayGoals -> draw += probability
                    else -> awayWin += probability
                }
                if (homeGoals + awayGoals >= 3) over25 += probability
                if (homeGoals > 0 && awayGoals > 0) bothTeamsScore += probability
                if (homeGoals < MAX_GOALS_BUCKET && awayGoals < MAX_GOALS_BUCKET) {
                    scorelines += ScoreProbability(homeGoals, awayGoals, probability)
                }
            }
        }

        // Normalize only for floating-point accumulation drift.
        val outcomeTotal = homeWin + draw + awayWin
        val topScores = scorelines
            .sortedByDescending { it.probability }
            .take(3)

        return PredictionResult(
            homeWinProbability = homeWin / outcomeTotal,
            drawProbability = draw / outcomeTotal,
            awayWinProbability = awayWin / outcomeTotal,
            over25Probability = over25.coerceIn(0.0, 1.0),
            bothTeamsToScoreProbability = bothTeamsScore.coerceIn(0.0, 1.0),
            mostLikelyScores = topScores,
            evidenceQuality = evidenceQuality(input)
        )
    }

    private fun poissonDistribution(expectedGoals: Double): DoubleArray {
        val probabilities = DoubleArray(MAX_GOALS_BUCKET + 1)
        probabilities[0] = exp(-expectedGoals)
        for (goals in 1 until MAX_GOALS_BUCKET) {
            probabilities[goals] = probabilities[goals - 1] * expectedGoals / goals
        }
        val representedMass = probabilities.take(MAX_GOALS_BUCKET).sum()
        probabilities[MAX_GOALS_BUCKET] = (1.0 - representedMass).coerceAtLeast(0.0)
        return probabilities
    }

    private fun evidenceQuality(input: PredictionInput): EvidenceQuality {
        val minimumSample = minOf(input.homeMatchesUsed, input.awayMatchesUsed)
        return when {
            minimumSample < 5 || input.dataAgeMinutes > 24 * 60 -> EvidenceQuality.LIMITED
            minimumSample < 10 || input.dataAgeMinutes > 4 * 60 -> EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
    }
}

data class PredictionRecord(
    val id: String,
    val createdAtEpochMs: Long,
    val input: PredictionInput,
    val result: PredictionResult,
    val actualOutcome: MatchOutcome? = null
) {
    companion object {
        fun create(
            input: PredictionInput,
            result: PredictionResult,
            createdAtEpochMs: Long = System.currentTimeMillis()
        ) = PredictionRecord(
            id = java.util.UUID.randomUUID().toString(),
            createdAtEpochMs = createdAtEpochMs,
            input = input,
            result = result
        )
    }
}

data class PredictionMetrics(
    val settledCount: Int,
    val accuracy: Double?,
    val brierScore: Double?
) {
    companion object {
        /** Multiclass Brier score averaged per outcome and settled prediction (0 is best). */
        fun from(records: List<PredictionRecord>): PredictionMetrics {
            val settled = records.filter { it.actualOutcome != null }
            if (settled.isEmpty()) return PredictionMetrics(0, null, null)

            var correct = 0
            var squaredErrorTotal = 0.0
            settled.forEach { record ->
                val result = record.result
                val predicted = listOf(
                    MatchOutcome.HOME_WIN to result.homeWinProbability,
                    MatchOutcome.DRAW to result.drawProbability,
                    MatchOutcome.AWAY_WIN to result.awayWinProbability
                ).maxBy { it.second }.first
                if (predicted == record.actualOutcome) correct++

                val actual = record.actualOutcome
                squaredErrorTotal += square(result.homeWinProbability - if (actual == MatchOutcome.HOME_WIN) 1.0 else 0.0)
                squaredErrorTotal += square(result.drawProbability - if (actual == MatchOutcome.DRAW) 1.0 else 0.0)
                squaredErrorTotal += square(result.awayWinProbability - if (actual == MatchOutcome.AWAY_WIN) 1.0 else 0.0)
            }
            return PredictionMetrics(
                settledCount = settled.size,
                accuracy = correct.toDouble() / settled.size,
                brierScore = squaredErrorTotal / (settled.size * 3.0)
            )
        }

        private fun square(value: Double) = value * value
    }
}
