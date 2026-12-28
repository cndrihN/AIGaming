package com.cndrih.aigaming.domain

data class AnalyticsSummary(
    val total: Int,
    val settled: Int,
    val correct: Int,
    val incorrect: Int,
    val pending: Int,
    val accuracyPercent: Double?
)

/**
 * Accuracy is calculated only from predictions with a recorded outcome.
 * Confidence values are intentionally not used as historical accuracy.
 */
fun summarizePredictions(results: List<SettledPrediction>): AnalyticsSummary {
    val settled = results.filter { it.correct != null }
    val correct = settled.count { it.correct == true }
    val incorrect = settled.count { it.correct == false }
    val accuracy = if (settled.isEmpty()) null else correct.toDouble() * 100.0 / settled.size.toDouble()

    return AnalyticsSummary(
        total = results.size,
        settled = settled.size,
        correct = correct,
        incorrect = incorrect,
        pending = results.count { it.correct == null },
        accuracyPercent = accuracy
    )
}
