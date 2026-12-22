package com.lifesorted.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class DecimalInputUtilsTest {

    @Test
    fun isValidDecimalInput_enforcesMaxDecimalsAndDigitsOnly() {
        assertTrue(DecimalInputUtils.isValidDecimalInput("", maxDecimals = 3))
        assertTrue(DecimalInputUtils.isValidDecimalInput("1", maxDecimals = 3))
        assertTrue(DecimalInputUtils.isValidDecimalInput("1.5", maxDecimals = 3))
        assertTrue(DecimalInputUtils.isValidDecimalInput("1.255", maxDecimals = 3))
        assertTrue(DecimalInputUtils.isValidDecimalInput(".5", maxDecimals = 3))

        assertFalse(DecimalInputUtils.isValidDecimalInput("1.2555", maxDecimals = 3))
        assertFalse(DecimalInputUtils.isValidDecimalInput("1.255", maxDecimals = 2))
        assertFalse(DecimalInputUtils.isValidDecimalInput("-1", maxDecimals = 3))
        assertFalse(DecimalInputUtils.isValidDecimalInput("abc", maxDecimals = 3))
        assertFalse(DecimalInputUtils.isValidDecimalInput("1.2.3", maxDecimals = 3))
    }

    @Test
    fun parseHelpers_handleZeroNegativesAndPartialInputs() {
        assertEquals(0.0, DecimalInputUtils.parseNonNegative("0")!!, 0.0001)
        assertNull(DecimalInputUtils.parsePositive("0"))
        assertEquals(1.5, DecimalInputUtils.parsePositive("1.5")!!, 0.0001)
        assertNull(DecimalInputUtils.parseNonNegative("."))
        assertNull(DecimalInputUtils.parseNonNegative("-0.5"))
    }

    @Test
    fun stepQuantity_clampsAtZeroAndAvoidsFloatDrift() {
        assertEquals(0.0, DecimalInputUtils.stepQuantity(0.25, -0.5), 0.0001)
        assertEquals(1.5, DecimalInputUtils.stepQuantity(1.0, 0.5), 0.0001)
        assertEquals(0.3, DecimalInputUtils.stepQuantity(0.1, 0.2), 0.0001)
    }

    @Test
    fun calculateCost_roundsHalfUpToTwoDecimals() {
        val cost = DecimalInputUtils.calculateCost(1.25, BigDecimal("70.50"))
        assertEquals(0, cost.compareTo(BigDecimal("88.13")))
    }
}
