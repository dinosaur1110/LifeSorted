package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.milk.model.DayDeliveryStatus
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class MilkCalculatorTest {

    @Test
    fun midMonthRateChange_matchesPromptExampleExactly() {
        val month = YearMonth.of(2026, 12)
        val config = MilkConfigModel(
            startDate = LocalDate.of(2026, 12, 1),
            defaultQuantityKg = 1.0,
            billingCycleDay = 1,
            isSetupComplete = true
        )
        val rates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 1), ratePerKg = 70.0),
            RateEntry(id = 2, effectiveFrom = LocalDate.of(2026, 12, 15), ratePerKg = 74.0)
        )
        val overrides = listOf(
            DayOverride(date = LocalDate.of(2026, 12, 10), quantityKg = 0.5),
            DayOverride(date = LocalDate.of(2026, 12, 20), quantityKg = 0.0)
        )

        val summary = MilkCalculator.calculateMonth(
            month = month,
            config = config,
            rates = rates,
            overrides = overrides,
            asOfDate = LocalDate.of(2026, 12, 31)
        )

        assertEquals(2, summary.ratePeriods.size)

        val period1 = summary.ratePeriods[0]
        assertEquals(LocalDate.of(2026, 12, 1), period1.startDate)
        assertEquals(LocalDate.of(2026, 12, 14), period1.endDate)
        assertEquals(0, period1.ratePerKg.compareTo(BigDecimal("70")))
        assertEquals(0, period1.totalQuantityKg.compareTo(BigDecimal("13.5")))
        assertEquals(0, period1.totalAmount.compareTo(BigDecimal("945")))

        val period2 = summary.ratePeriods[1]
        assertEquals(LocalDate.of(2026, 12, 15), period2.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), period2.endDate)
        assertEquals(0, period2.ratePerKg.compareTo(BigDecimal("74")))
        assertEquals(0, period2.totalQuantityKg.compareTo(BigDecimal("16")))
        assertEquals(0, period2.totalAmount.compareTo(BigDecimal("1184")))

        assertEquals(0, summary.totalQuantityKg.compareTo(BigDecimal("29.5")))
        assertEquals(0, summary.totalAmount.compareTo(BigDecimal("2129")))
        assertEquals(30, summary.daysDelivered)
        assertEquals(1, summary.daysSkipped)
        assertFalse(summary.days[0].isRateChangeDate)
        assertTrue(summary.days[14].isRateChangeDate)
    }

    @Test
    fun customEighthToSeventhBillingCycle_calculatesAcrossMonthBoundaryWithRateSplit() {
        // Cycle: Dec 8, 2026 – Jan 7, 2027 (31 days total)
        // Dec 8–31 (24 days @ ₹70/kg): 1 skip on Dec 25 -> 23 kg × ₹70 = ₹1,610
        // Jan 1–7 (7 days @ ₹75/kg, new year rate change): 7 kg × ₹75 = ₹525
        // Total: 30 kg, ₹2,135
        val config = MilkConfigModel(
            startDate = LocalDate.of(2026, 12, 8),
            defaultQuantityKg = 1.0,
            billingCycleDay = 8,
            isSetupComplete = true
        )
        val cycle = BillingCycleUtils.buildCycle(YearMonth.of(2026, 12), cycleStartDay = 8)
        val rates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 8), ratePerKg = 70.0),
            RateEntry(id = 2, effectiveFrom = LocalDate.of(2027, 1, 1), ratePerKg = 75.0)
        )
        val overrides = listOf(
            DayOverride(date = LocalDate.of(2026, 12, 25), quantityKg = 0.0)
        )

        val summary = MilkCalculator.calculateCycle(
            cycle = cycle,
            config = config,
            rates = rates,
            overrides = overrides,
            asOfDate = LocalDate.of(2027, 1, 7)
        )

        assertEquals(31, summary.days.size)
        assertEquals(2, summary.ratePeriods.size)

        // Month tags shown on Dec 8 (cycle start) and Jan 1 (new month boundary)
        assertTrue(summary.days.first { it.date == LocalDate.of(2026, 12, 8) }.showMonthTag)
        assertTrue(summary.days.first { it.date == LocalDate.of(2027, 1, 1) }.showMonthTag)
        assertFalse(summary.days.first { it.date == LocalDate.of(2026, 12, 9) }.showMonthTag)

        assertEquals(0, summary.ratePeriods[0].totalAmount.compareTo(BigDecimal("1610")))
        assertEquals(0, summary.ratePeriods[1].totalAmount.compareTo(BigDecimal("525")))
        assertEquals(0, summary.totalQuantityKg.compareTo(BigDecimal("30")))
        assertEquals(0, summary.totalAmount.compareTo(BigDecimal("2135")))
        assertEquals(30, summary.daysDelivered)
        assertEquals(1, summary.daysSkipped)
    }

    @Test
    fun rateChangeInLaterMonth_doesNotAlterPreviousMonthTotals() {
        val config = MilkConfigModel(
            startDate = LocalDate.of(2026, 11, 1),
            defaultQuantityKg = 1.0,
            isSetupComplete = true
        )
        val rates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 11, 1), ratePerKg = 68.0),
            RateEntry(id = 2, effectiveFrom = LocalDate.of(2026, 12, 10), ratePerKg = 75.0)
        )

        val novSummary = MilkCalculator.calculateMonth(
            month = YearMonth.of(2026, 11),
            config = config,
            rates = rates,
            overrides = emptyList(),
            asOfDate = LocalDate.of(2026, 12, 21)
        )

        assertEquals(1, novSummary.ratePeriods.size)
        assertEquals(0, novSummary.ratePeriods.first().ratePerKg.compareTo(BigDecimal("68")))
        assertEquals(0, novSummary.totalQuantityKg.compareTo(BigDecimal("30")))
        assertEquals(0, novSummary.totalAmount.compareTo(BigDecimal("2040")))
    }

    @Test
    fun startDateMidMonth_excludesEarlierDaysFromTotals() {
        val config = MilkConfigModel(
            startDate = LocalDate.of(2026, 12, 11),
            defaultQuantityKg = 1.5,
            isSetupComplete = true
        )
        val rates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 11), ratePerKg = 70.0)
        )

        val summary = MilkCalculator.calculateMonth(
            month = YearMonth.of(2026, 12),
            config = config,
            rates = rates,
            overrides = emptyList(),
            asOfDate = LocalDate.of(2026, 12, 15)
        )

        assertEquals(DayDeliveryStatus.BEFORE_START, summary.days[9].status)
        assertEquals(DayDeliveryStatus.DEFAULT, summary.days[10].status)
        assertEquals(DayDeliveryStatus.UPCOMING, summary.days[15].status)
        assertEquals(5, summary.activeDayCount)
        assertEquals(0, summary.totalQuantityKg.compareTo(BigDecimal("7.5")))
        assertEquals(0, summary.totalAmount.compareTo(BigDecimal("525")))
    }

    @Test
    fun upcomingPreloggedOverride_isNotCountedUntilDateArrives() {
        val config = MilkConfigModel(
            startDate = LocalDate.of(2026, 12, 1),
            defaultQuantityKg = 1.0,
            isSetupComplete = true
        )
        val rates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 1), ratePerKg = 70.0)
        )
        val overrides = listOf(
            DayOverride(date = LocalDate.of(2026, 12, 25), quantityKg = 0.0)
        )

        val summary = MilkCalculator.calculateMonth(
            month = YearMonth.of(2026, 12),
            config = config,
            rates = rates,
            overrides = overrides,
            asOfDate = LocalDate.of(2026, 12, 21)
        )

        val christmas = summary.days[24]
        assertEquals(DayDeliveryStatus.UPCOMING, christmas.status)
        assertTrue(christmas.isUpcomingPrelogged)
        assertFalse(christmas.isIncludedInTotals)
        assertEquals(21, summary.daysDelivered)
        assertEquals(0, summary.daysSkipped)
        assertEquals(0, summary.totalAmount.compareTo(BigDecimal("1470")))
    }

    @Test
    fun multipleRateChangesInOneMonth_splitIntoThreePeriodsWithDecimalPrecision() {
        val config = MilkConfigModel(
            startDate = LocalDate.of(2026, 12, 1),
            defaultQuantityKg = 1.0,
            isSetupComplete = true
        )
        val rates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 1), ratePerKg = 68.5),
            RateEntry(id = 2, effectiveFrom = LocalDate.of(2026, 12, 11), ratePerKg = 70.0),
            RateEntry(id = 3, effectiveFrom = LocalDate.of(2026, 12, 21), ratePerKg = 72.25)
        )
        val overrides = listOf(
            DayOverride(date = LocalDate.of(2026, 12, 5), quantityKg = 1.25)
        )

        val summary = MilkCalculator.calculateMonth(
            month = YearMonth.of(2026, 12),
            config = config,
            rates = rates,
            overrides = overrides,
            asOfDate = LocalDate.of(2026, 12, 31)
        )

        assertEquals(3, summary.ratePeriods.size)
        assertEquals(0, summary.ratePeriods[0].totalAmount.compareTo(BigDecimal("702.13")))
        assertEquals(0, summary.ratePeriods[1].totalAmount.compareTo(BigDecimal("700.00")))
        assertEquals(0, summary.ratePeriods[2].totalAmount.compareTo(BigDecimal("794.75")))
        assertEquals(0, summary.totalAmount.compareTo(BigDecimal("2196.88")))
        assertEquals(0, summary.totalQuantityKg.compareTo(BigDecimal("31.25")))
    }
}
