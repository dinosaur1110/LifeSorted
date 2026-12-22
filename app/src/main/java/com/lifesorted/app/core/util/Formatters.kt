package com.lifesorted.app.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val indianLocale = Locale.forLanguageTag("en-IN")

    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    private val shortMonthDayFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val dayShortMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val dayWithWeekdayFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

    fun formatMonthYear(month: YearMonth): String = month.format(monthYearFormatter)

    fun formatShortMonth(date: LocalDate): String = date.format(shortMonthFormatter)

    fun formatDayMonth(date: LocalDate): String = date.format(dayShortMonthFormatter)

    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatDayWithWeekday(date: LocalDate): String = date.format(dayWithWeekdayFormatter)

    /** Formats a billing cycle header cleanly (e.g., "December 2026" or "8 Dec 2026 – 7 Jan 2027"). */
    fun formatCycleTitle(cycle: BillingCycle): String {
        if (cycle.isStandardMonth) {
            return formatMonthYear(cycle.anchorMonth)
        }
        return if (cycle.startDate.year == cycle.endDate.year) {
            "${cycle.startDate.format(dayShortMonthFormatter)} – ${cycle.endDate.format(fullDateFormatter)}"
        } else {
            "${cycle.startDate.format(fullDateFormatter)} – ${cycle.endDate.format(fullDateFormatter)}"
        }
    }

    fun formatDateRange(start: LocalDate, end: LocalDate): String {
        if (start == end) return start.format(shortMonthDayFormatter)
        return if (start.month == end.month && start.year == end.year) {
            "${start.format(shortMonthDayFormatter)}–${end.dayOfMonth}"
        } else {
            "${start.format(shortMonthDayFormatter)} – ${end.format(shortMonthDayFormatter)}"
        }
    }

    fun formatOrdinal(day: Int): String {
        val mod100 = day % 100
        val suffix = if (mod100 in 11..13) {
            "th"
        } else {
            when (day % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$day$suffix"
    }

    /** Formats quantities cleanly without trailing .00 noise (e.g., 1, 1.5, 13.25). */
    fun formatQty(value: BigDecimal): String {
        val stripped = value.stripTrailingZeros()
        return if (stripped.compareTo(BigDecimal.ZERO) == 0) {
            "0"
        } else {
            stripped.toPlainString()
        }
    }

    fun formatQty(value: Double): String = formatQty(BigDecimal.valueOf(value))

    fun formatQtyCompact(value: BigDecimal): String {
        val rounded = value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) "0" else rounded.toPlainString()
    }

    /** Formats rupee amounts with Indian grouping (e.g. ₹2,129 or ₹1,184.50). */
    fun formatRupees(value: BigDecimal): String {
        val rounded = value.setScale(2, RoundingMode.HALF_UP)
        val hasFraction = rounded.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0
        val symbols = DecimalFormatSymbols(indianLocale)
        val pattern = if (hasFraction) "#,##,##0.00" else "#,##,##0"
        val df = DecimalFormat(pattern, symbols)
        return "₹${df.format(rounded)}"
    }

    fun formatRupees(value: Double): String = formatRupees(BigDecimal.valueOf(value))
}
