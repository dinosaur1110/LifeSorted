package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.milk.model.DayDeliveryStatus
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class MilkCalendarGridUtilsTest {

    @Test
    fun buildCycleWeeks_alignsEighthToSeventhCycleToMondayStartWeeks() {
        // Dec 8, 2026 is a Tuesday -> 1 leading null (Monday)
        // Jan 7, 2027 is a Thursday -> 3 trailing nulls (Fri, Sat, Sun)
        val cycle = BillingCycleUtils.buildCycle(YearMonth.of(2026, 12), cycleStartDay = 8)
        val days = BillingCycleUtils.datesInCycle(cycle).map { date ->
            MilkDayRecord(
                date = date,
                status = DayDeliveryStatus.DEFAULT,
                quantityKg = BigDecimal.ONE,
                ratePerKg = BigDecimal("70"),
                cost = BigDecimal("70"),
                isOverride = false,
                isRateChangeDate = false,
                isUpcomingPrelogged = false,
                isToday = false,
                isIncludedInTotals = true,
                showMonthTag = date == cycle.startDate || date.dayOfMonth == 1
            )
        }

        val weeks = MilkCalendarGridUtils.buildCycleWeeks(days)

        assertEquals(5, weeks.size)
        weeks.forEach { week -> assertEquals(7, week.size) }
        assertNull(weeks.first()[0])
        assertNotNull(weeks.first()[1])
        assertEquals(LocalDate.of(2026, 12, 8), weeks.first()[1]?.date)
        assertEquals(LocalDate.of(2027, 1, 7), weeks.last()[3]?.date)
        assertNull(weeks.last()[4])
        assertNull(weeks.last()[5])
        assertNull(weeks.last()[6])
    }
}
