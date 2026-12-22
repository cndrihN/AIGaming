package com.cndrih.aigaming.domain

import kotlin.math.abs

data class MarketOutcomeQuote(
    val outcomeName: String,
    val decimalOdds: Double
) {
    init {
        require(outcomeName.isNotBlank()) { "Outcome name is required." }
        require(decimalOdds.isFinite() && decimalOdds > 1.0) {
            "Decimal odds must be finite and greater than 1.0."
        }
    }
}

data class MarketOutcomeAssessment(
    val outcomeName: String,
    val decimalOdds: Double,
    val rawImpliedProbability: Double,
    val noVigMarketProbability: Double,
    val modelProbability: Double,
    val probabilityEdge: Double,
    val expectedReturnPerUnitStake: Double,
    val modelFairOdds: Double?
)

enum class MarketReviewStatus {
    LIMITED_EVIDENCE,
    MODEL_NOT_CALIBRATED,
    POSITIVE_EDGE_REQUIRES_REVIEW,
    NO_POSITIVE_EDGE
}

data class MarketValueReport(
    val overround: Double,
    val outcomes: List<MarketOutcomeAssessment>,
    val status: MarketReviewStatus,
    val modelCalibrationVerified: Boolean
)

/**
 * Compares independent model probabilities with offered decimal prices.
 *
 * A positive expected return is only a mathematical screen. Unless the model has
 * passed time-ordered validation and evidence is at least MODERATE, this class
 * never upgrades a positive edge into a review-ready signal.
 */
object MarketValueAnalyzer {
    const val MODEL_NAME = "No-vig price and expected-value comparison v1"
    private const val PROBABILITY_SUM_TOLERANCE = 1e-6

    fun analyze(
        quotes: List<MarketOutcomeQuote>,
        modelProbabilities: List<Double>,
        evidenceQuality: EvidenceQuality,
        modelCalibrationVerified: Boolean = false
    ): MarketValueReport {
        require(quotes.size >= 2) { "At least two mutually exclusive outcomes are required." }
        require(quotes.size == modelProbabilities.size) {
            "Each market outcome must have one corresponding model probability."
        }
        require(quotes.map { it.outcomeName.lowercase() }.toSet().size == quotes.size) {
            "Outcome names must be unique."
        }
        require(modelProbabilities.all { it.isFinite() && it in 0.0..1.0 }) {
            "Model probabilities must be finite and between 0 and 1."
        }
        val probabilityTotal = modelProbabilities.sum()
        require(abs(probabilityTotal - 1.0) <= PROBABILITY_SUM_TOLERANCE) {
            "Model probabilities must sum to 1."
        }

        val noVig = OddsMath.fairProbabilities(quotes.map { it.decimalOdds })
        val assessments = quotes.mapIndexed { index, quote ->
            val modelProbability = modelProbabilities[index]
            val fairOdds = if (modelProbability > 0.0) 1.0 / modelProbability else null
            MarketOutcomeAssessment(
                outcomeName = quote.outcomeName,
                decimalOdds = quote.decimalOdds,
                rawImpliedProbability = 1.0 / quote.decimalOdds,
                noVigMarketProbability = noVig[index],
                modelProbability = modelProbability,
                probabilityEdge = modelProbability - noVig[index],
                expectedReturnPerUnitStake = (modelProbability * quote.decimalOdds) - 1.0,
                modelFairOdds = fairOdds
            )
        }

        val status = when {
            evidenceQuality == EvidenceQuality.LIMITED -> MarketReviewStatus.LIMITED_EVIDENCE
            !modelCalibrationVerified -> MarketReviewStatus.MODEL_NOT_CALIBRATED
            assessments.any { it.expectedReturnPerUnitStake > 0.0 } ->
                MarketReviewStatus.POSITIVE_EDGE_REQUIRES_REVIEW
            else -> MarketReviewStatus.NO_POSITIVE_EDGE
        }

        return MarketValueReport(
            overround = OddsMath.overround(quotes.map { it.decimalOdds }),
            outcomes = assessments,
            status = status,
            modelCalibrationVerified = modelCalibrationVerified
        )
    }
}
