package com.lifesorted.app.core.util

import java.time.LocalDate
import java.time.YearMonth

/**
 * Represents a single household billing cycle (e.g., Dec 1–31 or Dec 8 – Jan 7).
 *
 * Shared across features so future modules (maid salary cycles, water jars,
 * credit card statements) can reuse the exact same cycle math.
 */
data class BillingCycle(
    val anchorMonth: YearMonth,
    val cycleStartDay: Int,
    val startDate: LocalDate,
    val endDate: LocalDate
) {
    val isStandardMonth: Boolean
        get() = cycleStartDay == 1

    val totalDays: Int
        get() = (endDate.toEpochDay() - startDate.toEpochDay()).toInt() + 1
}

object BillingCycleUtils {

    const val MIN_CYCLE_DAY = 1
    const val MAX_CYCLE_DAY = 31
    const val DEFAULT_CYCLE_DAY = 1

    fun clampCycleDay(day: Int): Int = day.coerceIn(MIN_CYCLE_DAY, MAX_CYCLE_DAY)

    /**
     * Computes the start date of the cycle anchored in [anchorMonth].
     * Clamps [cycleStartDay] to the month's length (e.g., 31 -> Feb 28/29).
     */
    fun startOfCycle(anchorMonth: YearMonth, cycleStartDay: Int): LocalDate {
        val safeDay = clampCycleDay(cycleStartDay)
        val actualDay = minOf(safeDay, anchorMonth.lengthOfMonth())
        return anchorMonth.atDay(actualDay)
    }

    /**
     * Builds the [BillingCycle] anchored in [anchorMonth].
     *
     * `endDate` is always `nextCycleStart - 1 day`, guaranteeing adjacent
     * cycles never overlap and never leave gaps.
     */
    fun buildCycle(anchorMonth: YearMonth, cycleStartDay: Int): BillingCycle {
        val safeDay = clampCycleDay(cycleStartDay)
        val start = startOfCycle(anchorMonth, safeDay)
        val nextStart = startOfCycle(anchorMonth.plusMonths(1), safeDay)
        val end = nextStart.minusDays(1)
        return BillingCycle(
            anchorMonth = anchorMonth,
            cycleStartDay = safeDay,
            startDate = start,
            endDate = end
        )
    }

    /**
     * Determines which [anchorMonth] owns [date] for a given [cycleStartDay].
     * For example, with `cycleStartDay = 8`:
     * - `Dec 21` belongs to `Dec` (`Dec 8 – Jan 7`)
     * - `Dec 5` belongs to `Nov` (`Nov 8 – Dec 7`)
     */
    fun anchorMonthForDate(date: LocalDate, cycleStartDay: Int): YearMonth {
        val candidate = YearMonth.from(date)
        val candidateStart = startOfCycle(candidate, cycleStartDay)
        return if (date.isBefore(candidateStart)) candidate.minusMonths(1) else candidate
    }

    fun currentCycle(today: LocalDate, cycleStartDay: Int): BillingCycle {
        val anchor = anchorMonthForDate(today, cycleStartDay)
        return buildCycle(anchor, cycleStartDay)
    }

    fun datesInCycle(cycle: BillingCycle): List<LocalDate> = buildList(cycle.totalDays) {
        var cursor = cycle.startDate
        while (!cursor.isAfter(cycle.endDate)) {
            add(cursor)
            cursor = cursor.plusDays(1)
        }
    }

    /** Human-readable cycle rule description (e.g., "1st to end of month" or "8th to 7th of next month"). */
    fun describeCycleRule(cycleStartDay: Int): String {
        val day = clampCycleDay(cycleStartDay)
        if (day == 1) return "1st to end of month (Standard)"
        val endDay = if (day == 2) 1 else day - 1
        return "${Formatters.formatOrdinal(day)} to ${Formatters.formatOrdinal(endDay)} of next month"
    }
}
