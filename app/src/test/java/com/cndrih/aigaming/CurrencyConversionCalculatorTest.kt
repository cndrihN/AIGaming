package com.cndrih.aigaming

import com.cndrih.aigaming.data.CurrencyRateSnapshot
import com.cndrih.aigaming.domain.CurrencyConversionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CurrencyConversionCalculatorTest {
    private val rates = CurrencyRateSnapshot(
        baseCode = "PGK",
        rates = mapOf("PGK" to 1.0, "USD" to 0.32, "AUD" to 0.48, "EUR" to 0.29),
        lastUpdateUnixSeconds = 1_800_000_000L,
        nextUpdateUnixSeconds = 1_800_086_400L,
        retrievedAtEpochMs = 1_800_000_100_000L
    )

    @Test
    fun convertsForeignCurrencyToKinaUsingInvertedPgkBaseRate() {
        val usd = CurrencyConversionCalculator.toTarget(100.0, "USD", "PGK", rates)
        assertEquals(312.5, usd.targetAmount, 1e-9)
        assertEquals(3.125, usd.effectiveRate, 1e-9)
        assertEquals("PGK", usd.targetCode)
    }

    @Test
    fun leavesPgkAmountUnchanged() {
        val kina = CurrencyConversionCalculator.toTarget(25.0, "PGK", "PGK", rates)
        assertEquals(25.0, kina.targetAmount, 1e-9)
    }

    @Test
    fun rejectsUnsupportedCurrencyAndInvalidAmount() {
        assertThrows(IllegalArgumentException::class.java) {
            CurrencyConversionCalculator.toTarget(5.0, "XYZ", "PGK", rates)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CurrencyConversionCalculator.toTarget(Double.NaN, "USD", "PGK", rates)
        }
    }
}
