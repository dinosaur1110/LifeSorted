package com.lifesorted.app.ui.milk.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.DayDeliveryStatus
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.ui.theme.StatusColors
import java.math.BigDecimal

@Immutable
data class CalendarDayVisuals(
    val isEnabled: Boolean,
    val dateLabel: String,
    val monthTagLabel: String,
    val backgroundColor: Color,
    val quantityLabel: String,
    val quantityColor: Color,
    val isQuantityEmphasized: Boolean,
    val useDisabledDateColor: Boolean,
    val useMutedDateColor: Boolean,
    val cellAlpha: Float
)

/**
 * Pure presentation mapper converting a [MilkDayRecord] into calm visual tokens.
 */
fun resolveCalendarDayVisuals(
    day: MilkDayRecord,
    statusColors: StatusColors
): CalendarDayVisuals {
    val isZero = day.quantityKg.compareTo(BigDecimal.ZERO) == 0

    val bgColor = when (day.status) {
        DayDeliveryStatus.DEFAULT -> statusColors.deliveredBg
        DayDeliveryStatus.MODIFIED -> statusColors.modifiedBg
        DayDeliveryStatus.SKIPPED -> statusColors.skippedBg
        DayDeliveryStatus.UPCOMING -> when {
            day.isUpcomingPrelogged && isZero -> statusColors.skippedBg.copy(alpha = 0.55f)
            day.isUpcomingPrelogged -> statusColors.modifiedBg.copy(alpha = 0.55f)
            else -> Color.Transparent
        }
        DayDeliveryStatus.BEFORE_START -> Color.Transparent
    }

    val qtyLabel = when (day.status) {
        DayDeliveryStatus.BEFORE_START -> ""
        DayDeliveryStatus.SKIPPED -> "Skip"
        DayDeliveryStatus.UPCOMING -> when {
            !day.isUpcomingPrelogged -> ""
            isZero -> "Skip"
            else -> Formatters.formatQtyCompact(day.quantityKg)
        }
        DayDeliveryStatus.DEFAULT, DayDeliveryStatus.MODIFIED ->
            Formatters.formatQtyCompact(day.quantityKg)
    }

    val qtyColor = when (day.status) {
        DayDeliveryStatus.DEFAULT -> statusColors.deliveredFg
        DayDeliveryStatus.MODIFIED -> statusColors.modifiedFg
        DayDeliveryStatus.SKIPPED -> statusColors.skippedFg
        DayDeliveryStatus.UPCOMING -> if (isZero) statusColors.skippedFg else statusColors.modifiedFg
        DayDeliveryStatus.BEFORE_START -> statusColors.disabledFg
    }

    val isEmphasized =
        day.status == DayDeliveryStatus.MODIFIED || day.status == DayDeliveryStatus.SKIPPED

    return CalendarDayVisuals(
        isEnabled = day.status != DayDeliveryStatus.BEFORE_START,
        dateLabel = day.date.dayOfMonth.toString(),
        monthTagLabel = if (day.showMonthTag) Formatters.formatShortMonth(day.date) else "",
        backgroundColor = bgColor,
        quantityLabel = qtyLabel,
        quantityColor = qtyColor,
        isQuantityEmphasized = isEmphasized,
        useDisabledDateColor = day.status == DayDeliveryStatus.BEFORE_START,
        useMutedDateColor = day.status == DayDeliveryStatus.UPCOMING,
        cellAlpha = if (day.status == DayDeliveryStatus.BEFORE_START) 0.45f else 1f
    )
}
