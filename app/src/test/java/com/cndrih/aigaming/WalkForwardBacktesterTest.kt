package com.cndrih.aigaming

import com.cndrih.aigaming.domain.*
import org.junit.Assert.*
import org.junit.Test

class WalkForwardBacktesterTest {
    private fun sample(index: Int) = SportHistoryFeatureSample(
        eventId = "event-$index", sportId = "tennis",
        startsAtEpochMs = 1_700_000_000_000L + index * 86_400_000L,
        participantFeatures = mapOf(
            "player-a" to mapOf("serve" to (0.5 + index / 100.0)),
            "player-b" to mapOf("serve" to 0.5)
        ),
        outcomeParticipantId = if (index % 3 == 0) "player-b" else "player-a"
    )

    @Test
    fun walkForwardNeverTrainsOnSameTimeOrFutureEvents() {
        val report = WalkForwardBacktester.evaluate(
            (0 until 25).map(::sample), minimumTrainingEvents = 10,
            model = WalkForwardProbabilityModel { training, target ->
                assertTrue(training.all { it.startsAtEpochMs < target.startsAtEpochMs })
                val p = 1.0 / target.participantFeatures.size
                target.participantFeatures.keys.associateWith { p }
            }
        )
        assertEquals(15, report.predictedEventCount)
        assertEquals(10, report.skippedBeforeWarmup)
        assertNotNull(report.brierScore)
        assertEquals(10, report.calibrationBins.size)
    }

    @Test
    fun rejectsBadProbabilityVectors() {
        assertThrows(IllegalArgumentException::class.java) {
            WalkForwardBacktester.evaluate(
                (0 until 4).map(::sample), minimumTrainingEvents = 1,
                model = WalkForwardProbabilityModel { _, target ->
                    target.participantFeatures.keys.associateWith { 0.9 }
                }
            )
        }
    }

    @Test
    fun temperatureCalibrationProducesNormalizedProbabilities() {
        val observations = (0 until 60).map { index ->
            MulticlassCalibrationObservation(
                probabilities = mapOf("a" to 0.7, "b" to 0.3),
                actualOutcome = if (index < 54) "a" else "b"
            )
        }
        val calibration = MulticlassTemperatureCalibrator.fit(observations)
        val transformed = calibration.apply(mapOf("a" to 0.8, "b" to 0.2))
        assertEquals(1.0, transformed.values.sum(), 1e-9)
        assertTrue(calibration.logLossBefore.isFinite())
        assertTrue(calibration.logLossAfter.isFinite())
    }
}
