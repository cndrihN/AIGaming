package com.cndrih.aigaming.domain

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Head-to-head rating snapshot for a two-participant contest.
 *
 * Ratings and ratingScale must use the same points system. Rating deviations express
 * uncertainty in each rating. Context advantage is an optional rating-points adjustment
 * for participant A (for example, a verified home/venue advantage).
 */
data class EloContestInput(
    val participantA: String,
    val participantB: String,
    val ratingA: Double,
    val ratingB: Double,
    val ratingDeviationA: Double,
    val ratingDeviationB: Double,
    val matchesRatedA: Int,
    val matchesRatedB: Int,
    val dataAgeMinutes: Int,
    val ratingScale: Double = 400.0,
    val participantAContextAdvantage: Double = 0.0
) {
    init {
        require(participantA.isNotBlank() && participantB.isNotBlank()) {
            "Both participant names are required."
        }
        require(!participantA.equals(participantB, ignoreCase = true)) {
            "A participant cannot compete against itself."
        }
        require(ratingA.isFinite() && ratingB.isFinite()) { "Ratings must be finite." }
        require(ratingDeviationA.isFinite() && ratingDeviationA >= 0.0) {
            "Participant A rating deviation must be finite and non-negative."
        }
        require(ratingDeviationB.isFinite() && ratingDeviationB >= 0.0) {
            "Participant B rating deviation must be finite and non-negative."
        }
        require(matchesRatedA >= 0 && matchesRatedB >= 0) { "Rated match counts cannot be negative." }
        require(dataAgeMinutes >= 0) { "Data age cannot be negative." }
        require(ratingScale.isFinite() && ratingScale > 0.0) { "Rating scale must be positive and finite." }
        require(participantAContextAdvantage.isFinite()) { "Context advantage must be finite." }
    }
}

data class EloContestPrediction(
    val participantAWinProbability: Double,
    val participantBWinProbability: Double,
    val adjustedRatingDifference: Double,
    val effectiveRatingScale: Double,
    val evidenceQuality: EvidenceQuality,
    val modelName: String = EloRatingPredictionEngine.MODEL_NAME
) {
    init {
        require(participantAWinProbability in 0.0..1.0)
        require(participantBWinProbability in 0.0..1.0)
        require(kotlin.math.abs(participantAWinProbability + participantBWinProbability - 1.0) < 1e-9)
    }
}

/**
 * Transparent Elo-style baseline for two-outcome head-to-head contests.
 *
 * This is suitable as an initial rating baseline for player-versus-player categories.
 * It does not currently model sets, maps, rounds, player availability, surface, fatigue,
 * or sport-specific scoring. Those require sport-specific features and calibration.
 */
object EloRatingPredictionEngine {
    const val MODEL_NAME = "Uncertainty-adjusted Elo head-to-head baseline v1"

    fun predict(input: EloContestInput): EloContestPrediction {
        val ratingDifference = input.ratingA + input.participantAContextAdvantage - input.ratingB
        // Combining both rating deviations widens the predictive scale for uncertain ratings.
        val combinedDeviation = sqrt(
            input.ratingDeviationA * input.ratingDeviationA +
                input.ratingDeviationB * input.ratingDeviationB
        )
        val effectiveScale = sqrt(
            input.ratingScale * input.ratingScale + combinedDeviation * combinedDeviation
        )
        val exponent = (ratingDifference / effectiveScale).coerceIn(-20.0, 20.0)
        val probabilityA = 1.0 / (1.0 + 10.0.pow(-exponent))
        val quality = evidenceQuality(input)

        return EloContestPrediction(
            participantAWinProbability = probabilityA,
            participantBWinProbability = 1.0 - probabilityA,
            adjustedRatingDifference = ratingDifference,
            effectiveRatingScale = effectiveScale,
            evidenceQuality = quality
        )
    }

    private fun evidenceQuality(input: EloContestInput): EvidenceQuality {
        val minimumMatches = minOf(input.matchesRatedA, input.matchesRatedB)
        val maximumDeviation = maxOf(input.ratingDeviationA, input.ratingDeviationB)
        return when {
            minimumMatches < 10 || input.dataAgeMinutes > 24 * 60 -> EvidenceQuality.LIMITED
            minimumMatches < 30 || input.dataAgeMinutes > 4 * 60 || maximumDeviation > 150.0 ->
                EvidenceQuality.MODERATE
            else -> EvidenceQuality.GOOD
        }
    }
}

enum class EloObservedResult(val score: Double) {
    A_WIN(1.0),
    DRAW(0.5),
    B_WIN(0.0)
}

data class EloRatingUpdate(
    val updatedRatingA: Double,
    val updatedRatingB: Double,
    val expectedScoreA: Double,
    val actualScoreA: Double
)

/** Symmetric Elo update for a settled head-to-head result; DRAW is 0.5 for each side. */
object EloRatingUpdater {
    fun update(
        ratingA: Double,
        ratingB: Double,
        result: EloObservedResult,
        kFactor: Double,
        ratingScale: Double = 400.0
    ): EloRatingUpdate {
        require(ratingA.isFinite() && ratingB.isFinite()) { "Ratings must be finite." }
        require(kFactor.isFinite() && kFactor > 0.0) { "K factor must be positive and finite." }
        require(ratingScale.isFinite() && ratingScale > 0.0) { "Rating scale must be positive and finite." }

        val exponent = ((ratingA - ratingB) / ratingScale).coerceIn(-20.0, 20.0)
        val expectedA = 1.0 / (1.0 + 10.0.pow(-exponent))
        val delta = kFactor * (result.score - expectedA)
        return EloRatingUpdate(
            updatedRatingA = ratingA + delta,
            updatedRatingB = ratingB - delta,
            expectedScoreA = expectedA,
            actualScoreA = result.score
        )
    }
}
