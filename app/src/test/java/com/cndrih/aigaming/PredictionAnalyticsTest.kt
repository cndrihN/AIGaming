package com.cndrih.aigaming

import com.cndrih.aigaming.domain.SettledPrediction
import com.cndrih.aigaming.domain.summarizePredictions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PredictionAnalyticsTest {
    @Test
    fun accuracyUsesSettledOutcomesOnly() {
        val summary = summarizePredictions(
            listOf(
                SettledPrediction("a", true),
                SettledPrediction("b", false),
                SettledPrediction("c", true),
                SettledPrediction("d", null)
            )
        )

        assertEquals(4, summary.total)
        assertEquals(3, summary.settled)
        assertEquals(2, summary.correct)
        assertEquals(1, summary.incorrect)
        assertEquals(1, summary.pending)
        assertEquals(66.666, summary.accuracyPercent!!, 0.01)
    }

    @Test
    fun noSettledPredictionsHasNoAccuracy() {
        val summary = summarizePredictions(
            listOf(
                SettledPrediction("a", null),
                SettledPrediction("b", null)
            )
        )

        assertEquals(2, summary.total)
        assertEquals(0, summary.settled)
        assertEquals(2, summary.pending)
        assertNull(summary.accuracyPercent)
    }

    @Test
    fun emptyHistoryIsZeroAndUnrated() {
        val summary = summarizePredictions(emptyList())
        assertEquals(0, summary.total)
        assertEquals(0, summary.correct)
        assertEquals(0, summary.incorrect)
        assertNull(summary.accuracyPercent)
    }
}
