package com.cndrih.aigaming

import com.cndrih.aigaming.domain.EvidenceQuality
import com.cndrih.aigaming.domain.MarketOutcomeQuote
import com.cndrih.aigaming.domain.MarketReviewStatus
import com.cndrih.aigaming.domain.MarketValueAnalyzer
import org.junit.Assert.*
import org.junit.Test

class MarketValueAnalyzerTest {
    @Test fun removesMarginAndCalculatesModelEdgeAndExpectedReturn() {
        val report = MarketValueAnalyzer.analyze(
            quotes = listOf(MarketOutcomeQuote("A", 2.10), MarketOutcomeQuote("B", 1.80)),
            modelProbabilities = listOf(0.55, 0.45),
            evidenceQuality = EvidenceQuality.GOOD,
            modelCalibrationVerified = true
        )
        assertEquals(1.0, report.outcomes.sumOf { it.noVigMarketProbability }, 1e-10)
        assertTrue(report.overround > 0.0)
        assertTrue(report.outcomes[0].probabilityEdge > 0.0)
        assertEquals(0.155, report.outcomes[0].expectedReturnPerUnitStake, 1e-10)
        assertEquals(1.0 / 0.55, report.outcomes[0].modelFairOdds!!, 1e-10)
        assertEquals(MarketReviewStatus.POSITIVE_EDGE_REQUIRES_REVIEW, report.status)
    }

    @Test fun positiveEdgeCannotBecomeReviewSignalWithoutCalibration() {
        val report = MarketValueAnalyzer.analyze(
            listOf(MarketOutcomeQuote("A", 2.2), MarketOutcomeQuote("B", 1.8)),
            listOf(0.6, 0.4),
            EvidenceQuality.GOOD,
            modelCalibrationVerified = false
        )
        assertEquals(MarketReviewStatus.MODEL_NOT_CALIBRATED, report.status)
    }

    @Test fun limitedEvidenceOverridesPositiveEdge() {
        val report = MarketValueAnalyzer.analyze(
            listOf(MarketOutcomeQuote("A", 3.0), MarketOutcomeQuote("B", 1.4)),
            listOf(0.6, 0.4),
            EvidenceQuality.LIMITED,
            modelCalibrationVerified = true
        )
        assertEquals(MarketReviewStatus.LIMITED_EVIDENCE, report.status)
    }

    @Test fun identifiesNoPositiveExpectedReturn() {
        val report = MarketValueAnalyzer.analyze(
            listOf(MarketOutcomeQuote("A", 1.5), MarketOutcomeQuote("B", 1.4)),
            listOf(0.4, 0.6),
            EvidenceQuality.GOOD,
            modelCalibrationVerified = true
        )
        assertEquals(MarketReviewStatus.NO_POSITIVE_EDGE, report.status)
        assertTrue(report.outcomes.all { it.expectedReturnPerUnitStake < 0.0 })
    }

    @Test fun supportsThreeWayMarkets() {
        val report = MarketValueAnalyzer.analyze(
            listOf(
                MarketOutcomeQuote("Home", 2.0),
                MarketOutcomeQuote("Draw", 3.4),
                MarketOutcomeQuote("Away", 4.2)
            ),
            listOf(0.5, 0.28, 0.22),
            EvidenceQuality.MODERATE
        )
        assertEquals(3, report.outcomes.size)
        assertEquals(1.0, report.outcomes.sumOf { it.noVigMarketProbability }, 1e-10)
    }

    @Test fun rejectsInvalidProbabilitiesAndMarketShapes() {
        assertInvalid {
            MarketValueAnalyzer.analyze(
                listOf(MarketOutcomeQuote("A", 2.0), MarketOutcomeQuote("B", 2.0)),
                listOf(0.5, 0.4),
                EvidenceQuality.GOOD
            )
        }
        assertInvalid {
            MarketValueAnalyzer.analyze(
                listOf(MarketOutcomeQuote("A", 2.0), MarketOutcomeQuote("B", 2.0)),
                listOf(0.5, 0.5, 0.0),
                EvidenceQuality.GOOD
            )
        }
        assertInvalid {
            MarketValueAnalyzer.analyze(
                listOf(MarketOutcomeQuote("A", 2.0), MarketOutcomeQuote("a", 2.0)),
                listOf(0.5, 0.5),
                EvidenceQuality.GOOD
            )
        }
        assertInvalid {
            MarketOutcomeQuote("A", Double.NaN)
        }
    }

    private fun assertInvalid(block: () -> Any) {
        try {
            block()
            fail("Invalid market input should be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
