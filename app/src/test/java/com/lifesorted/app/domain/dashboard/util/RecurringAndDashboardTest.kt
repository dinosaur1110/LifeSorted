package com.lifesorted.app.domain.dashboard.util

import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.model.RecurringStatus
import com.lifesorted.app.domain.bills.util.RecurringScheduleUtils
import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class RecurringAndDashboardTest {

    @Test
    fun pausedOrStoppedRecurringExpense_keepsHistoricalOccurrencesBeforePauseOrStopDate() {
        val skating = RecurringExpense(
            id = 1,
            title = "Skating",
            category = ExpenseCategory.SKATING,
            amount = 1500.0,
            frequency = RecurrenceFrequency.MONTHLY,
            startDate = LocalDate.of(2026, 10, 10),
            status = RecurringStatus.PAUSED,
            pausedFromDate = LocalDate.of(2026, 12, 1)
        )

        val occs = RecurringScheduleUtils.occurrencesInRange(
            expense = skating,
            rangeStart = LocalDate.of(2026, 10, 1),
            rangeEnd = LocalDate.of(2027, 1, 31),
            paymentsForExpense = emptyMap()
        )

        assertEquals(
            listOf(LocalDate.of(2026, 10, 10), LocalDate.of(2026, 11, 10)),
            occs.map { it.dueDate }
        )
    }

    @Test
    fun oneTimeExpense_occursOnlyOnItsSingleDateAndNeverRepeatsNextMonth() {
        val acRepair = RecurringExpense(
            id = 99,
            title = "AC Service",
            category = ExpenseCategory.HOME_REPAIR,
            amount = 1800.0,
            frequency = RecurrenceFrequency.ONE_TIME,
            startDate = LocalDate.of(2026, 12, 18)
        )

        // Full year 2026–2027 span -> strictly 1 occurrence on 2026-12-18
        val occsAcrossTwoYears = RecurringScheduleUtils.occurrencesInRange(
            expense = acRepair,
            rangeStart = LocalDate.of(2026, 1, 1),
            rangeEnd = LocalDate.of(2027, 12, 31),
            paymentsForExpense = emptyMap()
        )
        assertEquals(1, occsAcrossTwoYears.size)
        assertEquals(LocalDate.of(2026, 12, 18), occsAcrossTwoYears.first().dueDate)

        // Jan 2027 window -> 0 occurrences
        val janOccs = RecurringScheduleUtils.occurrencesInRange(
            expense = acRepair,
            rangeStart = LocalDate.of(2027, 1, 1),
            rangeEnd = LocalDate.of(2027, 1, 31),
            paymentsForExpense = emptyMap()
        )
        assertTrue(janOccs.isEmpty())
    }

    @Test
    fun dashboardCalculator_aggregatesMilkRecurringAndOneTimeExpensesSeparatelyAndCombined() {
        val milkConfig = MilkConfigModel(
            startDate = LocalDate.of(2026, 12, 1),
            defaultQuantityKg = 1.0,
            billingCycleDay = 1,
            isSetupComplete = true
        )
        val milkRates = listOf(
            RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 1), ratePerKg = 70.0)
        )
        // As of Dec 20 -> 20 days × ₹70 = ₹1,400 Milk

        val expenses = listOf(
            RecurringExpense(
                id = 1,
                title = "Tuition",
                category = ExpenseCategory.TUITION,
                amount = 2000.0,
                frequency = RecurrenceFrequency.MONTHLY,
                startDate = LocalDate.of(2026, 10, 5)
            ),
            RecurringExpense(
                id = 2,
                title = "School Fee",
                category = ExpenseCategory.SCHOOL_FEE,
                amount = 15000.0,
                frequency = RecurrenceFrequency.QUARTERLY,
                startDate = LocalDate.of(2026, 10, 15)
            ),
            RecurringExpense(
                id = 3,
                title = "Insurance",
                category = ExpenseCategory.INSURANCE,
                amount = 12000.0,
                frequency = RecurrenceFrequency.YEARLY,
                startDate = LocalDate.of(2026, 6, 1)
            ),
            RecurringExpense(
                id = 4,
                title = "Doctor Visit",
                category = ExpenseCategory.MEDICAL_HEALTH,
                amount = 850.0,
                frequency = RecurrenceFrequency.ONE_TIME,
                startDate = LocalDate.of(2026, 12, 14)
            )
        )
        val payments = listOf(
            RecurringPaymentRecord(
                expenseId = 1,
                dueDate = LocalDate.of(2026, 12, 5),
                paidOnDate = LocalDate.of(2026, 12, 5),
                paidAmount = 2000.0
            ),
            RecurringPaymentRecord(
                expenseId = 4,
                dueDate = LocalDate.of(2026, 12, 14),
                paidOnDate = LocalDate.of(2026, 12, 14),
                paidAmount = 850.0
            )
        )

        val today = LocalDate.of(2026, 12, 20)

        // 1. Monthly (Dec 2026): Milk ₹1,400 + Recurring ₹2,000 + One-Time ₹850 = ₹4,250
        val decWindow = ExpenseDashboardCalculator.buildWindow(
            horizon = DashboardHorizon.MONTHLY,
            referenceMonth = YearMonth.of(2026, 12)
        )
        val decSummary = ExpenseDashboardCalculator.calculate(
            window = decWindow,
            milkConfig = milkConfig,
            milkRates = milkRates,
            allMilkOverrides = emptyList(),
            settledMilkCycleStarts = emptySet(),
            recurringExpenses = expenses,
            recurringPayments = payments,
            today = today
        )
        assertEquals(0, decSummary.milkTotal.compareTo(BigDecimal("1400")))
        assertEquals(0, decSummary.recurringBillsTotal.compareTo(BigDecimal("2000")))
        assertEquals(0, decSummary.oneTimeExpensesTotal.compareTo(BigDecimal("850")))
        assertEquals(0, decSummary.totalExpense.compareTo(BigDecimal("4250")))
        assertEquals(0, decSummary.paidTotal.compareTo(BigDecimal("2850")))
        assertEquals(0, decSummary.pendingTotal.compareTo(BigDecimal("1400")))

        // 2. Quarterly (Q4: Oct–Dec 2026): Milk ₹1,400 + 3× Tuition (₹6,000) + School Fee (₹15,000) + 1× Doctor (₹850) = ₹23,250
        val q4Window = ExpenseDashboardCalculator.buildWindow(
            horizon = DashboardHorizon.QUARTERLY,
            referenceMonth = YearMonth.of(2026, 12)
        )
        val q4Summary = ExpenseDashboardCalculator.calculate(
            window = q4Window,
            milkConfig = milkConfig,
            milkRates = milkRates,
            allMilkOverrides = emptyList(),
            settledMilkCycleStarts = emptySet(),
            recurringExpenses = expenses,
            recurringPayments = payments,
            today = today
        )
        assertEquals(0, q4Summary.oneTimeExpensesTotal.compareTo(BigDecimal("850")))
        assertEquals(0, q4Summary.totalExpense.compareTo(BigDecimal("23250")))

        // 3. Yearly (2026): Q4 ₹23,250 + Jun Insurance ₹12,000 = ₹35,250
        val yrWindow = ExpenseDashboardCalculator.buildWindow(
            horizon = DashboardHorizon.YEARLY,
            referenceMonth = YearMonth.of(2026, 12)
        )
        val yrSummary = ExpenseDashboardCalculator.calculate(
            window = yrWindow,
            milkConfig = milkConfig,
            milkRates = milkRates,
            allMilkOverrides = emptyList(),
            settledMilkCycleStarts = emptySet(),
            recurringExpenses = expenses,
            recurringPayments = payments,
            today = today
        )
        assertEquals(0, yrSummary.totalExpense.compareTo(BigDecimal("35250")))
    }

    @Test
    fun multiItemDailyAndForecast_projectsRemainingDaysPlusBillsAccurately() {
        val milk = MilkConfigModel(
            id = 1L,
            name = "Milk",
            unit = "kg",
            startDate = LocalDate.of(2026, 12, 1),
            defaultQuantityKg = 1.0,
            billingCycleDay = 1,
            isSetupComplete = true
        )
        val coconutWater = MilkConfigModel(
            id = 2L,
            name = "Coconut Water",
            unit = "pc",
            startDate = LocalDate.of(2026, 12, 1),
            defaultQuantityKg = 2.0,
            billingCycleDay = 1,
            isSetupComplete = true
        )
        val rates = listOf(
            RateEntry(id = 1, itemId = 1L, effectiveFrom = LocalDate.of(2026, 12, 1), ratePerKg = 70.0),
            RateEntry(id = 2, itemId = 2L, effectiveFrom = LocalDate.of(2026, 12, 1), ratePerKg = 55.0)
        )
        // Today = Dec 10, 2026:
        // Milk logged so far (10 days × 1 kg × ₹70) = ₹700; full Dec (31 days) = ₹2,170
        // Coconut Water logged so far (10 days × 2 pc × ₹55) = ₹1,100; full Dec (31 days × ₹110) = ₹3,410
        // Combined Daily so far = ₹1,800; Combined Daily projected = ₹5,580 (remaining = ₹3,780)
        val today = LocalDate.of(2026, 12, 10)
        val decWindow = ExpenseDashboardCalculator.buildWindow(
            horizon = DashboardHorizon.MONTHLY,
            referenceMonth = YearMonth.of(2026, 12)
        )
        val mobileBill = RecurringExpense(
            id = 10,
            title = "Mobile Bill",
            category = ExpenseCategory.MOBILE_DTH,
            amount = 1500.0,
            frequency = RecurrenceFrequency.MONTHLY,
            startDate = LocalDate.of(2026, 12, 5)
        )

        val multiSummary = ExpenseDashboardCalculator.calculateMultiItem(
            window = decWindow,
            dailyItems = listOf(milk, coconutWater),
            allDailyRates = rates,
            allDailyOverrides = emptyList(),
            allDailySettlements = emptyList(),
            recurringExpenses = listOf(mobileBill),
            recurringPayments = emptyList(),
            today = today
        )
        assertEquals(0, multiSummary.milkTotal.compareTo(BigDecimal("1800")))
        assertEquals(0, multiSummary.recurringBillsTotal.compareTo(BigDecimal("1500")))
        assertEquals(0, multiSummary.totalExpense.compareTo(BigDecimal("3300")))
        assertTrue(multiSummary.slices.any { it.label == "Milk (Daily)" })
        assertTrue(multiSummary.slices.any { it.label == "Coconut Water (Daily)" })

        val forecast = ExpenseForecastCalculator.forecastMonth(
            targetMonth = YearMonth.of(2026, 12),
            dailyItems = listOf(milk, coconutWater),
            allDailyRates = rates,
            allDailyOverrides = emptyList(),
            recurringExpenses = listOf(mobileBill),
            recurringPayments = emptyList(),
            today = today
        )
        // Full Dec expected = ₹5,580 daily + ₹1,500 mobile bill = ₹7,080
        assertEquals(0, forecast.loggedDailySoFar.compareTo(BigDecimal("1800")))
        assertEquals(0, forecast.projectedRemainingDaily.compareTo(BigDecimal("3780")))
        assertEquals(0, forecast.scheduledRecurringTotal.compareTo(BigDecimal("1500")))
        assertEquals(0, forecast.totalExpected.compareTo(BigDecimal("7080")))
    }
}
