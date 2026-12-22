package com.lifesorted.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BillingCycleUtilsTest {

    @Test
    fun buildCycle_standardFirstOfMonth_spansExactCalendarMonth() {
        val cycle = BillingCycleUtils.buildCycle(YearMonth.of(2026, 12), cycleStartDay = 1)

        assertTrue(cycle.isStandardMonth)
        assertEquals(LocalDate.of(2026, 12, 1), cycle.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), cycle.endDate)
        assertEquals(31, cycle.totalDays)
        assertEquals("December 2026", Formatters.formatCycleTitle(cycle))
    }

    @Test
    fun buildCycle_eighthToSeventh_spansAcrossMonthAndYearBoundary() {
        val decCycle = BillingCycleUtils.buildCycle(YearMonth.of(2026, 12), cycleStartDay = 8)

        assertFalse(decCycle.isStandardMonth)
        assertEquals(LocalDate.of(2026, 12, 8), decCycle.startDate)
        assertEquals(LocalDate.of(2027, 1, 7), decCycle.endDate)
        assertEquals(31, decCycle.totalDays)
        assertEquals("8 Dec 2026 – 7 Jan 2027", Formatters.formatCycleTitle(decCycle))

        // Adjacent cycles never overlap or leave gaps
        val novCycle = BillingCycleUtils.buildCycle(YearMonth.of(2026, 11), cycleStartDay = 8)
        assertEquals(LocalDate.of(2026, 11, 8), novCycle.startDate)
        assertEquals(LocalDate.of(2026, 12, 7), novCycle.endDate)
        assertEquals(novCycle.endDate.plusDays(1), decCycle.startDate)
    }

    @Test
    fun anchorMonthForDate_placesDatesBeforeEighthIntoPreviousAnchorMonth() {
        // Dec 5 is still inside Nov 8 – Dec 7 cycle
        assertEquals(
            YearMonth.of(2026, 11),
            BillingCycleUtils.anchorMonthForDate(LocalDate.of(2026, 12, 5), cycleStartDay = 8)
        )
        // Dec 8 starts Dec 8 – Jan 7 cycle
        assertEquals(
            YearMonth.of(2026, 12),
            BillingCycleUtils.anchorMonthForDate(LocalDate.of(2026, 12, 8), cycleStartDay = 8)
        )
        // Jan 7, 2027 still belongs to Dec 8 – Jan 7 cycle
        assertEquals(
            YearMonth.of(2026, 12),
            BillingCycleUtils.anchorMonthForDate(LocalDate.of(2027, 1, 7), cycleStartDay = 8)
        )
    }

    @Test
    fun buildCycle_day31_clampsCleanlyAcrossFebruaryWithoutGaps() {
        val janCycle = BillingCycleUtils.buildCycle(YearMonth.of(2027, 1), cycleStartDay = 31)
        val febCycle = BillingCycleUtils.buildCycle(YearMonth.of(2027, 2), cycleStartDay = 31)

        assertEquals(LocalDate.of(2027, 1, 31), janCycle.startDate)
        assertEquals(LocalDate.of(2027, 2, 27), janCycle.endDate)
        assertEquals(LocalDate.of(2027, 2, 28), febCycle.startDate)
        assertEquals(LocalDate.of(2027, 3, 30), febCycle.endDate)
        assertEquals(janCycle.endDate.plusDays(1), febCycle.startDate)
    }
}
