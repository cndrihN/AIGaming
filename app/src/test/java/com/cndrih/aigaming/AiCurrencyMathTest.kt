package com.cndrih.aigaming

import com.cndrih.aigaming.data.AiCurrencyMath
import org.junit.Assert.assertEquals
import org.junit.Test

class AiCurrencyMathTest {
    @Test fun convertsUsingTargetPerSourceUnit() {
        assertEquals(380.0, AiCurrencyMath.convert(100.0, 3.8), 0.000001)
    }

    @Test fun allowsZeroAmount() {
        assertEquals(0.0, AiCurrencyMath.convert(0.0, 3.8), 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeAmount() {
        AiCurrencyMath.convert(-1.0, 3.8)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonFiniteRate() {
        AiCurrencyMath.convert(1.0, Double.NaN)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOverflow() {
        AiCurrencyMath.convert(Double.MAX_VALUE, 2.0)
    }
}
