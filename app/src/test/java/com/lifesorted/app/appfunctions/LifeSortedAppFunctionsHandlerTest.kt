package com.lifesorted.app.appfunctions

import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.model.RecurringStatus
import com.lifesorted.app.domain.bills.repository.RecurringBillsRepository
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.dues.repository.DuesRepository
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.repository.MilkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LifeSortedAppFunctionsHandlerTest {

    @Test
    fun appFunctionsHandler_executesOneTimePetrolClassPacksDailyAndForecastCleanly() = runBlocking {
        val milkRepo = FakeMilkRepository()
        val billsRepo = FakeRecurringBillsRepository()
        val duesRepo = FakeDuesRepository()
        val handler = LifeSortedAppFunctionsHandler(milkRepo, billsRepo, duesRepo)
        val today = LocalDate.of(2026, 12, 21)

        // 1. Add One-Time Expense: Petrol ₹2,500
        val petrolRes = handler.addOneTimeExpense(
            title = "Petrol",
            amount = 2500.0,
            dateIso = "today",
            isPaid = true,
            today = today
        )
        assertTrue(petrolRes.success)
        assertEquals("Petrol", petrolRes.itemOrTitle)
        assertEquals("₹2,500", petrolRes.formattedAmount)
        val savedPetrol = billsRepo.getAllExpensesSnapshot().first { it.title == "Petrol" }
        assertEquals(ExpenseCategory.VEHICLE_TRAVEL, savedPetrol.category)
        assertEquals(RecurrenceFrequency.ONE_TIME, savedPetrol.frequency)

        // 2. Add Custom Daily Essential: Coconut Water (1 pc/day @ ₹60)
        val coconutRes = handler.addDailyEssentialItem(
            name = "Coconut Water",
            unit = "pc",
            defaultDailyQuantity = 1.0,
            ratePerUnit = 60.0,
            startDateIso = "2026-12-01",
            today = today
        )
        assertTrue(coconutRes.success)

        // 3. Add Class / Session Pack: Tuition (12 classes @ ₹2,000, MWF) & log Instructor Off + Student Skip
        val tuitionAdd = handler.addClassSessionPack(
            name = "Tuition",
            packSize = 12,
            packFee = 2000.0,
            schedulePreset = "MWF",
            startDateIso = "2026-12-02",
            today = today
        )
        assertTrue(tuitionAdd.success)
        handler.logClassSessionStatus(
            className = "Tuition",
            status = "INSTRUCTOR_OFF",
            dateIso = "2026-12-09",
            today = today
        )
        handler.logClassSessionStatus(
            className = "Tuition",
            status = "SKIP_PAID",
            dateIso = "2026-12-14",
            today = today
        )
        val packSummary = handler.getClassPackSummary(className = "Tuition", today = today)
        assertEquals("Tuition", packSummary.itemName)
        assertEquals(12, packSummary.packSize)
        assertEquals(1, packSummary.instructorOffCount)
        assertEquals(1, packSummary.skipPaidCount)

        // 4. Log Daily Milk Quantity (1.5 kg today) & Rate Change (₹80 from tomorrow)
        val milkLogRes = handler.logDailyItemQuantity(
            quantity = 1.5,
            itemName = "Milk",
            dateIso = "today",
            today = today
        )
        assertTrue(milkLogRes.success)

        val rateRes = handler.addDailyItemRateChange(
            newRatePerUnit = 80.0,
            effectiveFromDateIso = "tomorrow",
            itemName = "Milk",
            today = today
        )
        assertTrue(rateRes.success)
        assertTrue(milkRepo.getRatesForItemSnapshot(1L).any { it.effectiveFrom == today.plusDays(1) && it.ratePerKg == 80.0 })

        // 5. Add Recurring Mobile Bill ₹1,500 & Personal Due Rahul ₹2,500
        handler.addRecurringExpense(
            title = "Mobile Bill",
            amount = 1500.0,
            frequency = "MONTHLY",
            startDateIso = "today",
            today = today
        )
        handler.addPersonalDue(
            personName = "Rahul",
            amount = 2500.0,
            direction = "OWED_TO_ME",
            note = "Trip split",
            today = today
        )

        // 6. Query Expected Monthly Expense Forecast & Dues Summary
        val forecast = handler.getExpectedExpenseForecast(monthOffset = 0, today = today)
        assertEquals("December 2026", forecast.monthLabel)
        assertEquals("₹2,500", forecast.oneTimeExpensesFormatted)
        assertEquals("₹1,500", forecast.recurringBillsFormatted)

        val duesSummary = handler.getPersonalDuesSummary(today = today)
        assertEquals("₹2,500", duesSummary.totalOwedToUserFormatted)
        assertNotNull(duesSummary.owedToUserEntries.firstOrNull { "Rahul" in it })
    }

    private class FakeMilkRepository : MilkRepository {
        private var nextItemId = 2L
        private var nextRateId = 2L
        private val items = mutableListOf(
            MilkConfigModel(
                id = 1L,
                name = "Milk",
                unit = "kg",
                startDate = LocalDate.of(2026, 12, 1),
                defaultQuantityKg = 1.0,
                billingCycleDay = 1,
                isSetupComplete = true
            )
        )
        private val rates = mutableListOf(
            RateEntry(id = 1L, itemId = 1L, effectiveFrom = LocalDate.of(2026, 12, 1), ratePerKg = 70.0)
        )
        private val overrides = mutableListOf<DayOverride>()
        private val settlements = mutableListOf<CycleSettlementInfo>()

        override fun observeActiveItems(): Flow<List<MilkConfigModel>> = MutableStateFlow(items.toList())
        override fun observeAllItems(): Flow<List<MilkConfigModel>> = MutableStateFlow(items.toList())
        override fun observeRatesForItem(itemId: Long): Flow<List<RateEntry>> =
            MutableStateFlow(rates.filter { it.itemId == itemId })
        override fun observeAllRates(): Flow<List<RateEntry>> = MutableStateFlow(rates.toList())
        override fun observeOverridesInRange(itemId: Long, startDate: LocalDate, endDate: LocalDate): Flow<List<DayOverride>> =
            MutableStateFlow(overrides.filter { it.itemId == itemId && !it.date.isBefore(startDate) && !it.date.isAfter(endDate) })
        override fun observeAllOverridesForItem(itemId: Long): Flow<List<DayOverride>> =
            MutableStateFlow(overrides.filter { it.itemId == itemId })
        override fun observeAllOverrides(): Flow<List<DayOverride>> = MutableStateFlow(overrides.toList())
        override fun observeSettlementForCycle(itemId: Long, cycleStartDate: LocalDate): Flow<CycleSettlementInfo?> =
            MutableStateFlow(settlements.firstOrNull { it.itemId == itemId && it.cycleStartDate == cycleStartDate })
        override fun observeSettlementsForItem(itemId: Long): Flow<List<CycleSettlementInfo>> =
            MutableStateFlow(settlements.filter { it.itemId == itemId })
        override fun observeAllSettlements(): Flow<List<CycleSettlementInfo>> = MutableStateFlow(settlements.toList())

        override suspend fun getActiveItemsSnapshot(): List<MilkConfigModel> = items.filter { !it.isArchived }
        override suspend fun getAllRatesSnapshot(): List<RateEntry> = rates.toList()
        override suspend fun getRatesForItemSnapshot(itemId: Long): List<RateEntry> = rates.filter { it.itemId == itemId }
        override suspend fun getOverridesInRangeSnapshot(itemId: Long, startDate: LocalDate, endDate: LocalDate): List<DayOverride> =
            overrides.filter { it.itemId == itemId && !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
        override suspend fun getAllOverridesForItemSnapshot(itemId: Long): List<DayOverride> =
            overrides.filter { it.itemId == itemId }
        override suspend fun getAllOverridesSnapshot(): List<DayOverride> = overrides.toList()
        override suspend fun getSettlementSnapshot(itemId: Long, cycleStartDate: LocalDate): CycleSettlementInfo? =
            settlements.firstOrNull { it.itemId == itemId && it.cycleStartDate == cycleStartDate }
        override suspend fun getAllSettlementsSnapshot(): List<CycleSettlementInfo> = settlements.toList()

        override suspend fun addDailyItem(
            name: String,
            unit: String,
            startDate: LocalDate,
            defaultQuantity: Double,
            initialRatePerUnit: Double,
            billingCycleDay: Int,
            trackingMode: DailyTrackingMode,
            scheduledDaysMask: Int,
            packSessionCount: Int
        ): Long {
            val id = nextItemId++
            items.add(
                MilkConfigModel(
                    id = id,
                    name = name,
                    unit = unit,
                    startDate = startDate,
                    defaultQuantityKg = defaultQuantity,
                    billingCycleDay = billingCycleDay,
                    trackingMode = trackingMode,
                    scheduledDaysMask = scheduledDaysMask,
                    packSessionCount = packSessionCount,
                    isSetupComplete = true
                )
            )
            rates.add(RateEntry(id = nextRateId++, itemId = id, effectiveFrom = startDate, ratePerKg = initialRatePerUnit))
            return id
        }

        override suspend fun completeInitialSetup(
            itemId: Long,
            name: String,
            unit: String,
            startDate: LocalDate,
            defaultQuantity: Double,
            initialRatePerUnit: Double,
            billingCycleDay: Int,
            trackingMode: DailyTrackingMode,
            scheduledDaysMask: Int,
            packSessionCount: Int
        ) {
            updateItemConfig(itemId, name, unit, startDate, defaultQuantity, billingCycleDay, trackingMode, scheduledDaysMask, packSessionCount)
            addRate(itemId, startDate, initialRatePerUnit)
        }

        override suspend fun updateItemConfig(
            itemId: Long,
            name: String,
            unit: String,
            startDate: LocalDate,
            defaultQuantity: Double,
            billingCycleDay: Int,
            trackingMode: DailyTrackingMode,
            scheduledDaysMask: Int,
            packSessionCount: Int
        ) {
            val idx = items.indexOfFirst { it.id == itemId }
            if (idx >= 0) {
                items[idx] = items[idx].copy(
                    name = name,
                    unit = unit,
                    startDate = startDate,
                    defaultQuantityKg = defaultQuantity,
                    billingCycleDay = billingCycleDay,
                    trackingMode = trackingMode,
                    scheduledDaysMask = scheduledDaysMask,
                    packSessionCount = packSessionCount,
                    isSetupComplete = true
                )
            }
        }

        override suspend fun deleteDailyItem(itemId: Long) {
            items.removeAll { it.id == itemId }
        }

        override suspend fun setDayQuantityOverride(itemId: Long, date: LocalDate, quantity: Double) {
            overrides.removeAll { it.itemId == itemId && it.date == date }
            overrides.add(DayOverride(itemId = itemId, date = date, quantityKg = quantity))
        }

        override suspend fun setSessionDayOverride(itemId: Long, date: LocalDate, status: SessionOverrideType) {
            overrides.removeAll { it.itemId == itemId && it.date == date }
            overrides.add(DayOverride(itemId = itemId, date = date, quantityKg = 1.0, sessionOverride = status))
        }

        override suspend fun resetDayToDefault(itemId: Long, date: LocalDate) {
            overrides.removeAll { it.itemId == itemId && it.date == date }
        }

        override suspend fun markCycleSettled(
            itemId: Long,
            cycleStartDate: LocalDate,
            cycleEndDate: LocalDate,
            settledAmount: Double,
            settledOnDate: LocalDate
        ) {
            settlements.removeAll { it.itemId == itemId && it.cycleStartDate == cycleStartDate }
            settlements.add(CycleSettlementInfo(itemId, cycleStartDate, cycleEndDate, settledOnDate, settledAmount))
        }

        override suspend fun unmarkCycleSettled(itemId: Long, cycleStartDate: LocalDate) {
            settlements.removeAll { it.itemId == itemId && it.cycleStartDate == cycleStartDate }
        }

        override suspend fun addRate(itemId: Long, effectiveFrom: LocalDate, ratePerUnit: Double, note: String) {
            rates.add(RateEntry(id = nextRateId++, itemId = itemId, effectiveFrom = effectiveFrom, ratePerKg = ratePerUnit, note = note))
        }

        override suspend fun updateRate(id: Long, itemId: Long, effectiveFrom: LocalDate, ratePerUnit: Double, note: String) {
            val idx = rates.indexOfFirst { it.id == id }
            if (idx >= 0) {
                rates[idx] = RateEntry(id = id, itemId = itemId, effectiveFrom = effectiveFrom, ratePerKg = ratePerUnit, note = note)
            }
        }

        override suspend fun deleteRate(itemId: Long, rateId: Long) {
            rates.removeAll { it.id == rateId && it.itemId == itemId }
        }
    }

    private class FakeRecurringBillsRepository : RecurringBillsRepository {
        private var nextId = 1L
        private val expenses = mutableListOf<RecurringExpense>()
        private val payments = mutableListOf<RecurringPaymentRecord>()

        override fun observeAllExpenses(): Flow<List<RecurringExpense>> = MutableStateFlow(expenses.toList())
        override fun observeAllPayments(): Flow<List<RecurringPaymentRecord>> = MutableStateFlow(payments.toList())
        override suspend fun getAllExpensesSnapshot(): List<RecurringExpense> = expenses.toList()
        override suspend fun getAllPaymentsSnapshot(): List<RecurringPaymentRecord> = payments.toList()

        override suspend fun addExpense(
            title: String,
            category: ExpenseCategory,
            amount: Double,
            frequency: RecurrenceFrequency,
            startDate: LocalDate,
            note: String,
            markPaidImmediately: Boolean
        ): Long {
            val id = nextId++
            expenses.add(RecurringExpense(id, title, category, amount, frequency, startDate, note))
            if (markPaidImmediately) {
                payments.add(RecurringPaymentRecord(id, startDate, startDate, amount))
            }
            return id
        }

        override suspend fun updateExpense(
            id: Long,
            title: String,
            category: ExpenseCategory,
            amount: Double,
            frequency: RecurrenceFrequency,
            startDate: LocalDate,
            note: String
        ) {
            val idx = expenses.indexOfFirst { it.id == id }
            if (idx >= 0) {
                expenses[idx] = expenses[idx].copy(
                    title = title,
                    category = category,
                    amount = amount,
                    frequency = frequency,
                    startDate = startDate,
                    note = note
                )
            }
        }

        override suspend fun pauseExpense(id: Long, pausedFromDate: LocalDate) {
            val idx = expenses.indexOfFirst { it.id == id }
            if (idx >= 0) expenses[idx] = expenses[idx].copy(status = RecurringStatus.PAUSED, pausedFromDate = pausedFromDate)
        }

        override suspend fun stopExpense(id: Long, stoppedOnDate: LocalDate) {
            val idx = expenses.indexOfFirst { it.id == id }
            if (idx >= 0) expenses[idx] = expenses[idx].copy(status = RecurringStatus.STOPPED, stoppedOnDate = stoppedOnDate)
        }

        override suspend fun resumeExpense(id: Long) {
            val idx = expenses.indexOfFirst { it.id == id }
            if (idx >= 0) expenses[idx] = expenses[idx].copy(status = RecurringStatus.ACTIVE, pausedFromDate = null, stoppedOnDate = null)
        }

        override suspend fun deleteExpense(id: Long) {
            expenses.removeAll { it.id == id }
        }

        override suspend fun markOccurrencePaid(expenseId: Long, dueDate: LocalDate, paidAmount: Double, paidOnDate: LocalDate) {
            payments.removeAll { it.expenseId == expenseId && it.dueDate == dueDate }
            payments.add(RecurringPaymentRecord(expenseId, dueDate, paidOnDate, paidAmount))
        }

        override suspend fun unmarkOccurrencePaid(expenseId: Long, dueDate: LocalDate) {
            payments.removeAll { it.expenseId == expenseId && it.dueDate == dueDate }
        }
    }

    private class FakeDuesRepository : DuesRepository {
        private var nextId = 1L
        private val dues = mutableListOf<DueItem>()

        override fun observeAllDues(): Flow<List<DueItem>> = MutableStateFlow(dues.toList())
        override suspend fun getPendingDuesSnapshot(): List<DueItem> = dues.filter { !it.isSettled }

        override suspend fun addDue(
            personName: String,
            amount: Double,
            direction: DueDirection,
            note: String,
            reminderDate: LocalDate?,
            createdDate: LocalDate
        ): Long {
            val id = nextId++
            dues.add(DueItem(id, personName, amount, direction, note, createdDate, reminderDate))
            return id
        }

        override suspend fun updateDue(
            id: Long,
            personName: String,
            amount: Double,
            direction: DueDirection,
            note: String,
            reminderDate: LocalDate?
        ) {
            val idx = dues.indexOfFirst { it.id == id }
            if (idx >= 0) {
                dues[idx] = dues[idx].copy(
                    personName = personName,
                    amount = amount,
                    direction = direction,
                    note = note,
                    reminderDate = reminderDate
                )
            }
        }

        override suspend fun markSettled(id: Long, settledOnDate: LocalDate) {
            val idx = dues.indexOfFirst { it.id == id }
            if (idx >= 0) dues[idx] = dues[idx].copy(isSettled = true, settledOnDate = settledOnDate)
        }

        override suspend fun reopenDue(id: Long) {
            val idx = dues.indexOfFirst { it.id == id }
            if (idx >= 0) dues[idx] = dues[idx].copy(isSettled = false, settledOnDate = null)
        }

        override suspend fun snoozeReminder(id: Long, newReminderDate: LocalDate) {
            val idx = dues.indexOfFirst { it.id == id }
            if (idx >= 0) dues[idx] = dues[idx].copy(reminderDate = newReminderDate)
        }

        override suspend fun deleteDue(id: Long) {
            dues.removeAll { it.id == id }
        }
    }
}
