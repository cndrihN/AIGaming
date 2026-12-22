package com.cndrih.aigaming.domain

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max

fun interface WalkForwardProbabilityModel {
    fun predict(
        earlierTrainingEvents: List<SportHistoryFeatureSample>,
        targetEvent: SportHistoryFeatureSample
    ): Map<String, Double>
}

data class WalkForwardCalibrationBin(
    val lowerBound: Double,
    val upperBound: Double,
    val sampleCount: Int,
    val meanConfidence: Double,
    val observedAccuracy: Double
)

data class WalkForwardBacktestReport(
    val sportId: String,
    val eligibleEventCount: Int,
    val predictedEventCount: Int,
    val skippedBeforeWarmup: Int,
    val topOutcomeAccuracy: Double?,
    /** Multiclass squared error averaged over outcomes and events; lower is better. */
    val brierScore: Double?,
    val logLoss: Double?,
    val expectedCalibrationError: Double?,
    val calibrationBins: List<WalkForwardCalibrationBin>
)

/** Strict chronological evaluation; events with equal kickoff times never train one another. */
object WalkForwardBacktester {
    fun evaluate(
        samples: List<SportHistoryFeatureSample>,
        minimumTrainingEvents: Int = 20,
        calibrationBinCount: Int = 10,
        model: WalkForwardProbabilityModel
    ): WalkForwardBacktestReport {
        require(minimumTrainingEvents >= 1)
        require(calibrationBinCount in 2..50)
        val sportIds = samples.map { it.sportId }.toSet()
        require(sportIds.size <= 1) { "Run each sport's backtest separately." }
        val sportId = sportIds.singleOrNull() ?: "unknown"
        val eligible = samples.asSequence()
            .filter { it.outcomeParticipantId != null }
            .filter { it.participantFeatures.size >= 2 }
            .filter { it.outcomeParticipantId in it.participantFeatures.keys }
            .sortedWith(compareBy<SportHistoryFeatureSample> { it.startsAtEpochMs }.thenBy { it.eventId })
            .toList()
        require(eligible.map { it.eventId }.toSet().size == eligible.size) {
            "Backtest input contains duplicate canonical event IDs."
        }

        val outcomes = mutableListOf<Pair<Double, Boolean>>()
        var correct = 0
        var brierTotal = 0.0
        var logLossTotal = 0.0
        var predictedCount = 0

        eligible.forEach { target ->
            val training = eligible.filter { it.startsAtEpochMs < target.startsAtEpochMs }
            if (training.size < minimumTrainingEvents) return@forEach
            val probabilities = model.predict(training, target)
            val participantIds = target.participantFeatures.keys
            require(probabilities.keys == participantIds) {
                "The model must return exactly one probability for every target participant."
            }
            require(probabilities.values.all { it.isFinite() && it in 0.0..1.0 }) {
                "Model probabilities must be finite values between zero and one."
            }
            require(kotlin.math.abs(probabilities.values.sum() - 1.0) <= 1e-6) {
                "Model probabilities must sum to one."
            }
            val winner = target.outcomeParticipantId!!
            val predictedWinner = probabilities.maxBy { it.value }.key
            if (predictedWinner == winner) correct++
            val classCount = participantIds.size
            probabilities.forEach { (participantId, probability) ->
                val observed = participantId == winner
                val delta = probability - if (observed) 1.0 else 0.0
                brierTotal += delta * delta / classCount
                if (observed) logLossTotal -= ln(max(probability, 1e-15))
                if (predictedWinner == participantId) outcomes += probability to observed
            }
            predictedCount++
        }

        val bins = (0 until calibrationBinCount).map { index ->
            val lower = index.toDouble() / calibrationBinCount
            val upper = (index + 1).toDouble() / calibrationBinCount
            val bucket = outcomes.filter { (confidence, _) ->
                confidence >= lower && (confidence < upper || index == calibrationBinCount - 1)
            }
            WalkForwardCalibrationBin(
                lowerBound = lower,
                upperBound = upper,
                sampleCount = bucket.size,
                meanConfidence = bucket.map { it.first }.average().takeIf { bucket.isNotEmpty() } ?: 0.0,
                observedAccuracy = bucket.count { it.second }.toDouble() / bucket.size.coerceAtLeast(1)
            )
        }
        val ece = if (predictedCount == 0) null else bins.sumOf { bin ->
            bin.sampleCount.toDouble() / predictedCount *
                kotlin.math.abs(bin.meanConfidence - bin.observedAccuracy)
        }

        return WalkForwardBacktestReport(
            sportId = sportId,
            eligibleEventCount = eligible.size,
            predictedEventCount = predictedCount,
            skippedBeforeWarmup = eligible.size - predictedCount,
            topOutcomeAccuracy = if (predictedCount == 0) null else correct.toDouble() / predictedCount,
            brierScore = if (predictedCount == 0) null else brierTotal / predictedCount,
            logLoss = if (predictedCount == 0) null else logLossTotal / predictedCount,
            expectedCalibrationError = ece,
            calibrationBins = bins
        )
    }

    /** Transparent equal-probability reference for every event and field size. */
    val uniformBaseline = WalkForwardProbabilityModel { _, target ->
        val probability = 1.0 / target.participantFeatures.size
        target.participantFeatures.keys.associateWith { probability }
    }
}

data class MulticlassCalibrationObservation(
    val probabilities: Map<String, Double>,
    val actualOutcome: String
)

data class TemperatureCalibrationResult(
    val temperature: Double,
    val observationCount: Int,
    val logLossBefore: Double,
    val logLossAfter: Double
) {
    fun apply(probabilities: Map<String, Double>): Map<String, Double> {
        require(probabilities.isNotEmpty() && probabilities.values.all { it.isFinite() && it >= 0.0 })
        val logits = probabilities.mapValues { (_, value) -> ln(max(value, 1e-15)) / temperature }
        val maximum = logits.values.maxOrNull() ?: 0.0
        val exponents = logits.mapValues { exp(it.value - maximum) }
        val total = exponents.values.sum()
        return exponents.mapValues { it.value / total }
    }
}

/** Fit only on a separate chronological calibration window, never on the final test window. */
object MulticlassTemperatureCalibrator {
    fun fit(
        observations: List<MulticlassCalibrationObservation>,
        minimumObservations: Int = 50
    ): TemperatureCalibrationResult {
        require(minimumObservations >= 20)
        require(observations.size >= minimumObservations) {
            "At least " + minimumObservations + " independent calibration observations are required."
        }
        observations.forEach { observation ->
            require(observation.actualOutcome in observation.probabilities.keys)
            require(observation.probabilities.isNotEmpty() &&
                observation.probabilities.values.all { it.isFinite() && it >= 0.0 } &&
                kotlin.math.abs(observation.probabilities.values.sum() - 1.0) <= 1e-6)
        }
        fun loss(temperature: Double): Double = observations.map { observation ->
            val logits = observation.probabilities.mapValues { (_, probability) ->
                ln(max(probability, 1e-15)) / temperature
            }
            val maxLogit = logits.values.maxOrNull() ?: 0.0
            val denominator = logits.values.sumOf { exp(it - maxLogit) }
            ln(denominator) + maxLogit - logits.getValue(observation.actualOutcome)
        }.average()

        val before = loss(1.0)
        val best = (10..60).map { it / 20.0 }.minBy { loss(it) }
        return TemperatureCalibrationResult(best, observations.size, before, loss(best))
    }
}
