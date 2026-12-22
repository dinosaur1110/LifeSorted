package com.lifesorted.app.ui.milk.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lifesorted.app.core.util.DecimalInputUtils
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import java.math.BigDecimal

/**
 * State holder (Compose equivalent of a React custom hook) for editing a day's milk quantity.
 */
@Stable
class DayEditState(
    initialQtyText: String,
    private val defaultQuantityKg: Double,
    private val ratePerKg: BigDecimal
) {
    var qtyText by mutableStateOf(initialQtyText)
        private set

    val parsedQty: Double?
        get() = DecimalInputUtils.parseNonNegative(qtyText)

    val isInputValid: Boolean
        get() = parsedQty != null

    val previewCost: BigDecimal
        get() = parsedQty?.let { DecimalInputUtils.calculateCost(it, ratePerKg) } ?: BigDecimal.ZERO

    fun onQtyTextChange(raw: String) {
        qtyText = raw
    }

    fun stepBy(delta: Double) {
        val base = parsedQty ?: defaultQuantityKg
        setPreset(DecimalInputUtils.stepQuantity(base, delta))
    }

    fun setPreset(value: Double) {
        qtyText = Formatters.formatQty(value.coerceAtLeast(0.0))
    }

    fun isPresetSelected(preset: Double): Boolean =
        parsedQty != null && DecimalInputUtils.almostEquals(parsedQty!!, preset)
}

@Composable
fun rememberDayEditState(
    day: MilkDayRecord,
    defaultQuantityKg: Double
): DayEditState = remember(day.date, day.quantityKg, day.ratePerKg, defaultQuantityKg) {
    DayEditState(
        initialQtyText = Formatters.formatQty(day.quantityKg),
        defaultQuantityKg = defaultQuantityKg,
        ratePerKg = day.ratePerKg
    )
}
