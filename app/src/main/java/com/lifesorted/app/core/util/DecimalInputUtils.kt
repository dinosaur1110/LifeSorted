package com.lifesorted.app.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Pure utility functions for decimal numeric input filtering, parsing,
 * stepping, and floating-point-safe equality checks.
 */
object DecimalInputUtils {

    private const val EPSILON = 0.0001

    /** Returns true if [raw] is empty or a valid decimal with at most [maxDecimals] places. */
    fun isValidDecimalInput(raw: String, maxDecimals: Int = 3): Boolean {
        if (raw.isEmpty()) return true
        return raw.matches(Regex("^\\d*\\.?\\d{0,$maxDecimals}$"))
    }

    fun parseNonNegative(raw: String): Double? =
        raw.toDoubleOrNull()?.takeIf { it >= 0.0 }

    fun parsePositive(raw: String): Double? =
        raw.toDoubleOrNull()?.takeIf { it > 0.0 }

    fun stepQuantity(current: Double, delta: Double, maxDecimals: Int = 3): Double {
        val clamped = (current + delta).coerceAtLeast(0.0)
        return BigDecimal.valueOf(clamped)
            .setScale(maxDecimals, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun almostEquals(a: Double, b: Double): Boolean = abs(a - b) < EPSILON

    fun calculateCost(quantityKg: Double, ratePerKg: BigDecimal): BigDecimal =
        (BigDecimal.valueOf(quantityKg.coerceAtLeast(0.0)) * ratePerKg)
            .setScale(2, RoundingMode.HALF_UP)
}
