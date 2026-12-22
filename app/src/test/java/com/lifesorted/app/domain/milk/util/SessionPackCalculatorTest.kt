package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.dashboard.util.ExpenseDashboardCalculator
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import com.lifesorted.app.domain.settings.DataCleanupSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class SessionPackCalculatorTest {

    @Test
    fun alternateDayTwelveClassPack_countsSkipAsPaidAndInstructorOffAsZeroWithSundayMakeUp() {
        // Tuition: Mon · Wed · Fri (Sunday off), 12 classes = ₹2,400, starting Wed Dec 2, 2026
        // Scheduled MWF days in Dec 2026:
        // Dec 2 (Wed), 4 (Fri), 7 (Mon), 9 (Wed), 11 (Fri), 14 (Mon),
        // 16 (Wed), 18 (Fri), 21 (Mon), 23 (Wed), 25 (Fri), 28 (Mon), 30 (Wed) = 13 MWF days
        val tuition = MilkConfigModel(
            id = 5L,
            name = "Tuition",
            unit = "class",
            startDate = LocalDate.of(2026, 12, 2),
            defaultQuantityKg = 1.0,
            trackingMode = DailyTrackingMode.SESSION_PACK,
            scheduledDaysMask = WeekdayScheduleMask.MWF,
            packSessionCount = 12,
            isSetupComplete = true
        )
        val rates = listOf(
            RateEntry(id = 1, itemId = 5L, effectiveFrom = LocalDate.of(2026, 12, 2), ratePerKg = 2400.0)
        )

        // Overrides:
        // - Dec 9 (Wed): Instructor Off (Free -> counts 0!)
        // - Dec 14 (Mon): Skip — Student took leave (Paid -> counts +1!)
        // - Dec 20 (Sun): Make-up class held on Sunday (Attended -> counts +1!)
        // - Dec 25 (Fri): Instructor Off for Christmas (Free -> counts 0!)
        // Total billable classes through Dec 28:
        //   Dec 2(#1), 4(#2), 7(#3), [9 Off], 11(#4), 14(#5 Skip-Paid), 16(#6),
        //   18(#7), 20-Sun(#8 Make-up), 21(#9), 23(#10), [25 Off], 28(#11), 30(#12 -> Pack #1 Complete!)
        val overrides = listOf(
            DayOverride(5L, LocalDate.of(2026, 12, 9), 0.0, SessionOverrideType.INSTRUCTOR_OFF),
            DayOverride(5L, LocalDate.of(2026, 12, 14), 1.0, SessionOverrideType.SKIP_PAID),
            DayOverride(5L, LocalDate.of(2026, 12, 20), 1.0, SessionOverrideType.ATTENDED),
            DayOverride(5L, LocalDate.of(2026, 12, 25), 0.0, SessionOverrideType.INSTRUCTOR_OFF)
        )

        // Mid-month check on Dec 22 -> 9 / 12 billable classes (8 attended + 1 skip_paid, 1 instructor_off)
        val midMonth = SessionPackCalculator.calculateMonthView(
            month = YearMonth.of(2026, 12),
            config = tuition,
            rates = rates,
            allOverrides = overrides,
            settlements = emptyList(),
            asOfDate = LocalDate.of(2026, 12, 22)
        )
        val packMid = midMonth.selectedPack!!
        assertEquals(1, packMid.packNumber)
        assertEquals(9, packMid.billableCount)
        assertEquals(8, packMid.attendedDates.size)
        assertEquals(1, packMid.skipPaidDates.size)
        assertEquals(1, packMid.instructorOffDates.size)
        assertEquals(3, packMid.remainingClasses)
        // Projected 12th class respects pre-logged Dec 25 Instructor Off -> lands on Dec 30!
        assertEquals(LocalDate.of(2026, 12, 30), packMid.projectedCompletionDate)

        // End-of-month check on Dec 31 -> Pack #1 completes on Dec 30 (12/12: 11 attended + 1 skip_paid, 2 instructor_off)
        val endMonth = SessionPackCalculator.calculateMonthView(
            month = YearMonth.of(2026, 12),
            config = tuition,
            rates = rates,
            allOverrides = overrides,
            settlements = emptyList(),
            asOfDate = LocalDate.of(2026, 12, 31),
            requestedPackNumber = 1
        )
        val pack1 = endMonth.selectedPack!!
        assertTrue(pack1.isComplete)
        assertEquals(12, pack1.billableCount)
        assertEquals(11, pack1.attendedDates.size)
        assertEquals(1, pack1.skipPaidDates.size)
        assertEquals(2, pack1.instructorOffDates.size)
        assertEquals(LocalDate.of(2026, 12, 30), pack1.completedOnDate)

        val dec30Cell = endMonth.days.first { it.date == LocalDate.of(2026, 12, 30) }
        assertTrue(dec30Cell.isPackCompletionDay)
        assertEquals(12, dec30Cell.sessionIndexInPack)

        // WhatsApp summary includes Attended, Skipped (Paid), and Instructor Off (Free)
        val waText = SessionPackFormatter.formatWhatsAppSummary(tuition, pack1)
        assertTrue(waText.contains("12 / 12 billable classes"))
        assertTrue(waText.contains("Skipped — Paid Leave (1)"))
        assertTrue(waText.contains("Instructor Off — Free (2)"))
        assertTrue(waText.contains("₹2,400"))

        // Dashboard aggregation counts Pack #1 ₹2,400 once in December 2026
        val decWindow = ExpenseDashboardCalculator.buildWindow(
            horizon = DashboardHorizon.MONTHLY,
            referenceMonth = YearMonth.of(2026, 12)
        )
        val settlement = CycleSettlementInfo(
            itemId = 5L,
            cycleStartDate = SessionPackCalculator.settlementKeyForPack(1),
            cycleEndDate = LocalDate.of(2026, 12, 30),
            settledOnDate = LocalDate.of(2026, 12, 30),
            settledAmount = 2400.0
        )
        val dash = ExpenseDashboardCalculator.calculateMultiItem(
            window = decWindow,
            dailyItems = listOf(tuition),
            allDailyRates = rates,
            allDailyOverrides = overrides,
            allDailySettlements = listOf(settlement),
            recurringExpenses = emptyList(),
            recurringPayments = emptyList(),
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(0, dash.totalExpense.compareTo(BigDecimal("2400")))
        assertEquals(0, dash.paidTotal.compareTo(BigDecimal("2400")))
        assertNotNull(dash.slices.firstOrNull { it.label == "Tuition (Classes)" })
    }

    @Test
    fun dataCleanupSelection_distinguishesSelectiveCleanupFromFullReset() {
        val partial = DataCleanupSelection(
            clearOneTimeExpenses = true,
            clearSettledDuesOnly = true
        )
        assertTrue(partial.hasAnySelected)
        assertFalse(partial.isFullReset)
        assertEquals(2, partial.selectedDescriptions().size)

        val full = DataCleanupSelection.selectAll()
        assertTrue(full.hasAnySelected)
        assertTrue(full.isFullReset)
    }
}
