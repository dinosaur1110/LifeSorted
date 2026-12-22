package com.lifesorted.app.appfunctions

import com.lifesorted.app.appfunctions.model.ClassPackSummaryResult
import com.lifesorted.app.appfunctions.model.ConfiguredTrackersResult
import com.lifesorted.app.appfunctions.model.DailyCycleSummaryResult
import com.lifesorted.app.appfunctions.model.ExpenseForecastResult
import com.lifesorted.app.appfunctions.model.ExpenseSummaryResult
import com.lifesorted.app.appfunctions.model.LifeSortedActionResult
import com.lifesorted.app.appfunctions.model.PersonalDuesSummaryResult
import com.lifesorted.app.appfunctions.model.UpcomingItemsResult
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringStatus
import com.lifesorted.app.domain.bills.repository.RecurringBillsRepository
import com.lifesorted.app.domain.bills.util.RecurringScheduleUtils
import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.dashboard.util.ExpenseDashboardCalculator
import com.lifesorted.app.domain.dashboard.util.ExpenseForecastCalculator
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.repository.DuesRepository
import com.lifesorted.app.domain.dues.util.DuesCalculator
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import com.lifesorted.app.domain.milk.repository.MilkRepository
import com.lifesorted.app.domain.milk.util.MilkCalculator
import com.lifesorted.app.domain.milk.util.SessionPackCalculator
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure, unit-testable domain handler executing all 20 Android AppFunctions (Android MCP)
 * endpoints exposed to the system Google Gemini agent.
 */
class LifeSortedAppFunctionsHandler(
    private val milkRepository: MilkRepository,
    private val billsRepository: RecurringBillsRepository,
    private val duesRepository: DuesRepository
) {

    // -------------------------------------------------------------------------
    // 1–5: One-Time & Recurring Household Expenses
    // -------------------------------------------------------------------------

    suspend fun addOneTimeExpense(
        title: String,
        amount: Double,
        dateIso: String? = null,
        isPaid: Boolean = true,
        note: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val cleanTitle = title.trim().ifEmpty { "Expense" }
        val cleanAmount = amount.coerceAtLeast(0.0)
        val date = parseDateOrDefault(dateIso, today)
        val category = inferCategory(cleanTitle, isOneTime = true)

        billsRepository.addExpense(
            title = cleanTitle,
            category = category,
            amount = cleanAmount,
            frequency = RecurrenceFrequency.ONE_TIME,
            startDate = date,
            note = note?.trim().orEmpty(),
            markPaidImmediately = isPaid
        )
        val amtText = Formatters.formatRupees(cleanAmount)
        return LifeSortedActionResult(
            success = true,
            summary = "Logged one-time expense '$cleanTitle' for $amtText on ${Formatters.formatFullDate(date)} (${category.defaultLabel}).",
            itemOrTitle = cleanTitle,
            formattedAmount = amtText,
            effectiveDate = date.toString()
        )
    }

    suspend fun addRecurringExpense(
        title: String,
        amount: Double,
        frequency: String,
        startDateIso: String? = null,
        isPaid: Boolean = false,
        note: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val cleanTitle = title.trim().ifEmpty { "Recurring Bill" }
        val cleanAmount = amount.coerceAtLeast(0.0)
        val parsedFreq = parseRecurringFrequency(frequency)
        val startDate = parseDateOrDefault(startDateIso, today)
        val category = inferCategory(cleanTitle, isOneTime = false)

        billsRepository.addExpense(
            title = cleanTitle,
            category = category,
            amount = cleanAmount,
            frequency = parsedFreq,
            startDate = startDate,
            note = note?.trim().orEmpty(),
            markPaidImmediately = isPaid
        )
        val amtText = Formatters.formatRupees(cleanAmount)
        return LifeSortedActionResult(
            success = true,
            summary = "Added ${parsedFreq.label.lowercase()} recurring expense '$cleanTitle' for $amtText starting ${Formatters.formatFullDate(startDate)}.",
            itemOrTitle = cleanTitle,
            formattedAmount = amtText,
            effectiveDate = startDate.toString()
        )
    }

    suspend fun markExpensePaid(
        titleQuery: String,
        isPaid: Boolean = true,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val query = titleQuery.trim()
        val overviewItems = RecurringScheduleUtils.buildOverviewItems(
            expenses = billsRepository.getAllExpensesSnapshot(),
            allPayments = billsRepository.getAllPaymentsSnapshot(),
            today = today
        )
        val match = overviewItems.firstOrNull {
            it.expense.title.contains(query, ignoreCase = true) ||
                query.contains(it.expense.title, ignoreCase = true)
        } ?: throw IllegalArgumentException("No expense matching '$query' found in LifeSorted.")

        val dueDate = match.currentOrNextDueDate ?: match.expense.startDate
        if (isPaid) {
            billsRepository.markOccurrencePaid(match.expense.id, dueDate, match.expense.amount, today)
        } else {
            billsRepository.unmarkOccurrencePaid(match.expense.id, dueDate)
        }
        val amtText = Formatters.formatRupees(match.expense.amount)
        val statusVerb = if (isPaid) "Marked '${match.expense.title}' ($amtText) as paid" else "Marked '${match.expense.title}' as unpaid"
        return LifeSortedActionResult(
            success = true,
            summary = "$statusVerb for due date ${Formatters.formatFullDate(dueDate)}.",
            itemOrTitle = match.expense.title,
            formattedAmount = amtText,
            effectiveDate = dueDate.toString()
        )
    }

    suspend fun changeRecurringExpenseStatus(
        titleQuery: String,
        status: String,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val query = titleQuery.trim()
        val targetStatus = when (status.trim().uppercase()) {
            "PAUSED", "PAUSE" -> RecurringStatus.PAUSED
            "STOPPED", "STOP" -> RecurringStatus.STOPPED
            else -> RecurringStatus.ACTIVE
        }
        val match = billsRepository.getAllExpensesSnapshot().firstOrNull {
            !it.isOneTime && (it.title.contains(query, ignoreCase = true) || query.contains(it.title, ignoreCase = true))
        } ?: throw IllegalArgumentException("No recurring bill matching '$query' found in LifeSorted.")

        when (targetStatus) {
            RecurringStatus.ACTIVE -> billsRepository.resumeExpense(match.id)
            RecurringStatus.PAUSED -> billsRepository.pauseExpense(match.id, today)
            RecurringStatus.STOPPED -> billsRepository.stopExpense(match.id, today)
        }
        val amtText = Formatters.formatRupees(match.amount)
        return LifeSortedActionResult(
            success = true,
            summary = "Updated '${match.title}' status to ${targetStatus.label} (past history preserved).",
            itemOrTitle = match.title,
            formattedAmount = amtText,
            effectiveDate = today.toString()
        )
    }

    suspend fun deleteExpense(
        titleQuery: String,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val query = titleQuery.trim()
        val match = billsRepository.getAllExpensesSnapshot().firstOrNull {
            it.title.contains(query, ignoreCase = true) || query.contains(it.title, ignoreCase = true)
        } ?: throw IllegalArgumentException("No expense matching '$query' found in LifeSorted.")

        billsRepository.deleteExpense(match.id)
        val amtText = Formatters.formatRupees(match.amount)
        return LifeSortedActionResult(
            success = true,
            summary = "Deleted '${match.title}' ($amtText) from LifeSorted.",
            itemOrTitle = match.title,
            formattedAmount = amtText,
            effectiveDate = today.toString()
        )
    }

    // -------------------------------------------------------------------------
    // 6–12: Multi-Item Daily Essentials (Milk, Coconut Water, Water Jars, etc.)
    // -------------------------------------------------------------------------

    suspend fun addDailyEssentialItem(
        name: String,
        unit: String,
        defaultDailyQuantity: Double,
        ratePerUnit: Double,
        startDateIso: String? = null,
        billingCycleDay: Int = 1,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val cleanName = name.trim().ifEmpty { "Daily Item" }
        val cleanUnit = unit.trim().ifEmpty { "unit" }
        val startDate = parseDateOrDefault(startDateIso, today)
        val cycleDay = BillingCycleUtils.clampCycleDay(billingCycleDay)

        milkRepository.addDailyItem(
            name = cleanName,
            unit = cleanUnit,
            startDate = startDate,
            defaultQuantity = defaultDailyQuantity.coerceAtLeast(0.0),
            initialRatePerUnit = ratePerUnit.coerceAtLeast(0.0),
            billingCycleDay = cycleDay
        )
        val rateText = "${Formatters.formatRupees(ratePerUnit)}/$cleanUnit"
        return LifeSortedActionResult(
            success = true,
            summary = "Added Daily Essential '$cleanName' (${Formatters.formatQty(defaultDailyQuantity)} $cleanUnit/day at $rateText, cycle day $cycleDay).",
            itemOrTitle = cleanName,
            formattedAmount = rateText,
            effectiveDate = startDate.toString()
        )
    }

    suspend fun logDailyItemQuantity(
        quantity: Double,
        itemName: String? = null,
        dateIso: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val item = resolveDailyItem(itemName)
        val date = parseDateOrDefault(dateIso, today)
        val cleanQty = quantity.coerceAtLeast(0.0)

        if (!item.isSetupComplete) {
            milkRepository.completeInitialSetup(
                itemId = item.id,
                name = item.name,
                unit = item.unit,
                startDate = minOf(item.startDate, date),
                defaultQuantity = item.defaultQuantityKg,
                initialRatePerUnit = 70.0,
                billingCycleDay = item.billingCycleDay
            )
        } else if (date.isBefore(item.startDate)) {
            milkRepository.updateItemConfig(
                itemId = item.id,
                name = item.name,
                unit = item.unit,
                startDate = date,
                defaultQuantity = item.defaultQuantityKg,
                billingCycleDay = item.billingCycleDay
            )
        }

        milkRepository.setDayQuantityOverride(item.id, date, cleanQty)
        val qtyText = "${Formatters.formatQty(cleanQty)} ${item.unit}"
        return LifeSortedActionResult(
            success = true,
            summary = "Logged $qtyText of ${item.name} for ${Formatters.formatFullDate(date)}.",
            itemOrTitle = item.name,
            formattedAmount = qtyText,
            effectiveDate = date.toString()
        )
    }

    suspend fun skipDailyItemDates(
        itemName: String? = null,
        startDateIso: String? = null,
        endDateIso: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val item = resolveDailyItem(itemName)
        val start = parseDateOrDefault(startDateIso, today)
        val end = parseDateOrDefault(endDateIso, start)
        require(!end.isBefore(start)) { "endDateIso cannot be earlier than startDateIso." }

        var cursor = start
        var count = 0
        while (!cursor.isAfter(end) && count < 62) {
            milkRepository.setDayQuantityOverride(item.id, cursor, 0.0)
            cursor = cursor.plusDays(1)
            count++
        }
        val rangeLabel = Formatters.formatDateRange(start, end)
        return LifeSortedActionResult(
            success = true,
            summary = "Marked ${item.name} as skipped (0 ${item.unit}) for $rangeLabel ($count day(s)).",
            itemOrTitle = item.name,
            formattedAmount = "0 ${item.unit}",
            effectiveDate = start.toString()
        )
    }

    suspend fun resetDailyItemDate(
        itemName: String? = null,
        dateIso: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val item = resolveDailyItem(itemName)
        val date = parseDateOrDefault(dateIso, today)
        milkRepository.resetDayToDefault(item.id, date)
        val defaultText = "${Formatters.formatQty(item.defaultQuantityKg)} ${item.unit}"
        return LifeSortedActionResult(
            success = true,
            summary = "Reset ${item.name} on ${Formatters.formatFullDate(date)} back to default ($defaultText).",
            itemOrTitle = item.name,
            formattedAmount = defaultText,
            effectiveDate = date.toString()
        )
    }

    suspend fun addDailyItemRateChange(
        newRatePerUnit: Double,
        effectiveFromDateIso: String? = null,
        itemName: String? = null,
        note: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val item = resolveDailyItem(itemName)
        val effectiveDate = parseDateOrDefault(
            raw = effectiveFromDateIso,
            fallback = today.plusDays(1),
            today = today
        )
        val cleanNote = note?.trim().orEmpty()

        val existing = milkRepository.getRatesForItemSnapshot(item.id)
            .firstOrNull { it.effectiveFrom == effectiveDate }
        if (existing != null) {
            milkRepository.updateRate(existing.id, item.id, effectiveDate, newRatePerUnit, cleanNote)
        } else {
            milkRepository.addRate(item.id, effectiveDate, newRatePerUnit, cleanNote)
        }
        val rateText = "${Formatters.formatRupees(newRatePerUnit)}/${item.unit}"
        return LifeSortedActionResult(
            success = true,
            summary = "Updated ${item.name} rate to $rateText effective from ${Formatters.formatFullDate(effectiveDate)} onward (earlier dates unchanged).",
            itemOrTitle = item.name,
            formattedAmount = rateText,
            effectiveDate = effectiveDate.toString()
        )
    }

    suspend fun updateDailyItemDefaults(
        itemName: String? = null,
        defaultDailyQuantity: Double = -1.0,
        billingCycleDay: Int = -1
    ): LifeSortedActionResult {
        val item = resolveDailyItem(itemName)
        val newQty = if (defaultDailyQuantity >= 0.0) defaultDailyQuantity else item.defaultQuantityKg
        val newCycleDay = if (billingCycleDay in 1..31) billingCycleDay else item.billingCycleDay

        milkRepository.updateItemConfig(
            itemId = item.id,
            name = item.name,
            unit = item.unit,
            startDate = item.startDate,
            defaultQuantity = newQty,
            billingCycleDay = newCycleDay
        )
        val qtyText = "${Formatters.formatQty(newQty)} ${item.unit}/day"
        return LifeSortedActionResult(
            success = true,
            summary = "Updated ${item.name} defaults to $qtyText (billing cycle day $newCycleDay).",
            itemOrTitle = item.name,
            formattedAmount = qtyText,
            effectiveDate = item.startDate.toString()
        )
    }

    suspend fun getDailyItemCycleSummary(
        itemName: String? = null,
        cycleOffset: Int = 0,
        markSettled: Boolean = false,
        today: LocalDate = LocalDate.now()
    ): DailyCycleSummaryResult {
        val item = resolveDailyItem(itemName)
        val currentAnchor = BillingCycleUtils.anchorMonthForDate(today, item.billingCycleDay)
        val cycle = BillingCycleUtils.buildCycle(currentAnchor.plusMonths(cycleOffset.toLong()), item.billingCycleDay)
        val rates = milkRepository.getRatesForItemSnapshot(item.id)
        val overrides = milkRepository.getOverridesInRangeSnapshot(item.id, cycle.startDate, cycle.endDate)
        var settlement = milkRepository.getSettlementSnapshot(item.id, cycle.startDate)

        val summary = MilkCalculator.calculateCycle(
            cycle = cycle,
            config = item,
            rates = rates,
            overrides = overrides,
            asOfDate = today,
            settlement = settlement
        )

        if (markSettled && summary.activeDayCount > 0) {
            milkRepository.markCycleSettled(
                itemId = item.id,
                cycleStartDate = cycle.startDate,
                cycleEndDate = cycle.endDate,
                settledAmount = summary.totalAmount.toDouble(),
                settledOnDate = today
            )
            settlement = milkRepository.getSettlementSnapshot(item.id, cycle.startDate)
        }

        val breakdownLines = summary.ratePeriods.map { p ->
            "${Formatters.formatDateRange(p.startDate, p.endDate)}: ${Formatters.formatQty(p.totalQuantityKg)} ${item.unit} × ${Formatters.formatRupees(p.ratePerKg)} = ${Formatters.formatRupees(p.totalAmount)}"
        }

        return DailyCycleSummaryResult(
            itemName = item.name,
            cycleTitle = Formatters.formatCycleTitle(cycle),
            totalQuantityFormatted = "${Formatters.formatQty(summary.totalQuantityKg)} ${item.unit}",
            totalAmountFormatted = Formatters.formatRupees(summary.totalAmount),
            daysDelivered = summary.daysDelivered,
            daysSkipped = summary.daysSkipped,
            isSettled = settlement != null,
            rateBreakdownLines = breakdownLines
        )
    }

    // -------------------------------------------------------------------------
    // 13–16: Personal Dues ("Owed to Me" & "I Owe")
    // -------------------------------------------------------------------------

    suspend fun addPersonalDue(
        personName: String,
        amount: Double,
        direction: String,
        note: String? = null,
        reminderDateIso: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val cleanPerson = personName.trim().ifEmpty { "Contact" }
        val cleanAmount = amount.coerceAtLeast(0.0)
        val parsedDir = when (direction.trim().uppercase()) {
            "I_OWE", "OWE", "PAYABLE", "LIABILITY" -> DueDirection.I_OWE
            else -> DueDirection.OWED_TO_ME
        }
        val reminderDate = reminderDateIso?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { parseDateOrDefault(it, today.plusDays(3)) }

        duesRepository.addDue(
            personName = cleanPerson,
            amount = cleanAmount,
            direction = parsedDir,
            note = note?.trim().orEmpty(),
            reminderDate = reminderDate,
            createdDate = today
        )
        val amtText = Formatters.formatRupees(cleanAmount)
        val summaryVerb = if (parsedDir == DueDirection.OWED_TO_ME) {
            "Recorded that $cleanPerson owes you $amtText"
        } else {
            "Recorded that you owe $cleanPerson $amtText"
        }
        return LifeSortedActionResult(
            success = true,
            summary = "$summaryVerb${reminderDate?.let { " (reminder on ${Formatters.formatFullDate(it)})" } ?: ""}.",
            itemOrTitle = cleanPerson,
            formattedAmount = amtText,
            effectiveDate = (reminderDate ?: today).toString()
        )
    }

    suspend fun getPersonalDuesSummary(
        today: LocalDate = LocalDate.now()
    ): PersonalDuesSummaryResult {
        val pending = duesRepository.getPendingDuesSnapshot()
        val overview = DuesCalculator.summarize(pending, today)
        return PersonalDuesSummaryResult(
            totalOwedToUserFormatted = Formatters.formatRupees(overview.totalOwedToMe),
            totalUserOwesFormatted = Formatters.formatRupees(overview.totalIOwe),
            netBalanceFormatted = Formatters.formatRupees(overview.netBalance),
            owedToUserEntries = pending.filter { it.direction == DueDirection.OWED_TO_ME }
                .map { "${it.personName}: ${Formatters.formatRupees(it.amount)}${if (it.note.isNotBlank()) " (${it.note})" else ""}" },
            userOwesEntries = pending.filter { it.direction == DueDirection.I_OWE }
                .map { "${it.personName}: ${Formatters.formatRupees(it.amount)}${if (it.note.isNotBlank()) " (${it.note})" else ""}" }
        )
    }

    suspend fun settlePersonalDue(
        personNameQuery: String,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val query = personNameQuery.trim()
        val match = duesRepository.getPendingDuesSnapshot().firstOrNull {
            it.personName.contains(query, ignoreCase = true) || query.contains(it.personName, ignoreCase = true)
        } ?: throw IllegalArgumentException("No pending due found for '$query' in LifeSorted.")

        duesRepository.markSettled(match.id, today)
        val amtText = Formatters.formatRupees(match.amount)
        return LifeSortedActionResult(
            success = true,
            summary = "Marked personal due with ${match.personName} ($amtText) as settled.",
            itemOrTitle = match.personName,
            formattedAmount = amtText,
            effectiveDate = today.toString()
        )
    }

    suspend fun snoozePersonalDueReminder(
        personNameQuery: String,
        snoozeDays: Int = 3,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val query = personNameQuery.trim()
        val days = snoozeDays.coerceIn(1, 90)
        val match = duesRepository.getPendingDuesSnapshot().firstOrNull {
            it.personName.contains(query, ignoreCase = true) || query.contains(it.personName, ignoreCase = true)
        } ?: throw IllegalArgumentException("No pending due found for '$query' in LifeSorted.")

        val base = maxOf(match.reminderDate ?: today, today)
        val newDate = base.plusDays(days.toLong())
        duesRepository.snoozeReminder(match.id, newDate)
        val amtText = Formatters.formatRupees(match.amount)
        return LifeSortedActionResult(
            success = true,
            summary = "Snoozed reminder for ${match.personName} ($amtText) to ${Formatters.formatFullDate(newDate)}.",
            itemOrTitle = match.personName,
            formattedAmount = amtText,
            effectiveDate = newDate.toString()
        )
    }

    // -------------------------------------------------------------------------
    // 17–20: Expense Forecast, Historical Horizons & Tracker Discovery
    // -------------------------------------------------------------------------

    suspend fun getExpectedExpenseForecast(
        monthOffset: Int = 0,
        today: LocalDate = LocalDate.now()
    ): ExpenseForecastResult {
        val targetMonth = YearMonth.from(today).plusMonths(monthOffset.toLong())
        val forecast = ExpenseForecastCalculator.forecastMonth(
            targetMonth = targetMonth,
            dailyItems = milkRepository.getActiveItemsSnapshot(),
            allDailyRates = milkRepository.getAllRatesSnapshot(),
            allDailyOverrides = milkRepository.getAllOverridesSnapshot(),
            recurringExpenses = billsRepository.getAllExpensesSnapshot(),
            recurringPayments = billsRepository.getAllPaymentsSnapshot(),
            today = today
        )
        return ExpenseForecastResult(
            monthLabel = Formatters.formatMonthYear(forecast.month),
            totalExpectedFormatted = Formatters.formatRupees(forecast.totalExpected),
            loggedDailySoFarFormatted = Formatters.formatRupees(forecast.loggedDailySoFar),
            projectedRemainingDailyFormatted = Formatters.formatRupees(forecast.projectedRemainingDaily),
            recurringBillsFormatted = Formatters.formatRupees(forecast.scheduledRecurringTotal),
            oneTimeExpensesFormatted = Formatters.formatRupees(forecast.oneTimeTotal),
            paidSoFarFormatted = Formatters.formatRupees(forecast.paidSoFar),
            remainingToPayFormatted = Formatters.formatRupees(forecast.remainingToPay),
            breakdownLines = forecast.lineItems.map { "${it.first}: ${Formatters.formatRupees(it.second)}" }
        )
    }

    suspend fun getHistoricalExpenseSummary(
        horizon: String = "MONTHLY",
        periodOffset: Int = 0,
        today: LocalDate = LocalDate.now()
    ): ExpenseSummaryResult {
        val parsedHorizon = parseHorizon(horizon)
        val window = ExpenseDashboardCalculator.buildWindow(
            horizon = parsedHorizon,
            referenceMonth = YearMonth.from(today),
            periodOffset = periodOffset
        )
        val summary = ExpenseDashboardCalculator.calculateMultiItem(
            window = window,
            dailyItems = milkRepository.getActiveItemsSnapshot(),
            allDailyRates = milkRepository.getAllRatesSnapshot(),
            allDailyOverrides = milkRepository.getAllOverridesSnapshot(),
            allDailySettlements = milkRepository.getAllSettlementsSnapshot(),
            recurringExpenses = billsRepository.getAllExpensesSnapshot(),
            recurringPayments = billsRepository.getAllPaymentsSnapshot(),
            today = today
        )
        return ExpenseSummaryResult(
            periodTitle = ExpenseDashboardCalculator.formatWindowTitle(window),
            horizon = parsedHorizon.label,
            totalExpenseFormatted = Formatters.formatRupees(summary.totalExpense),
            monthlyAverageFormatted = Formatters.formatRupees(summary.monthlyAverage),
            recurringBillsFormatted = Formatters.formatRupees(summary.recurringBillsTotal),
            oneTimeExpensesFormatted = Formatters.formatRupees(summary.oneTimeExpensesTotal),
            dailyEssentialsFormatted = Formatters.formatRupees(summary.milkTotal),
            paidTotalFormatted = Formatters.formatRupees(summary.paidTotal),
            pendingTotalFormatted = Formatters.formatRupees(summary.pendingTotal),
            topCategories = summary.slices.take(8).map { "${it.label}: ${Formatters.formatRupees(it.amount)}" }
        )
    }

    suspend fun getUpcomingBillsAndDues(
        daysAhead: Int = 7,
        today: LocalDate = LocalDate.now()
    ): UpcomingItemsResult {
        val endDate = today.plusDays(daysAhead.coerceIn(1, 60).toLong())
        val overviewBills = RecurringScheduleUtils.buildOverviewItems(
            expenses = billsRepository.getAllExpensesSnapshot(),
            allPayments = billsRepository.getAllPaymentsSnapshot(),
            today = today
        ).filter {
            !it.isCurrentCyclePaid &&
                it.currentOrNextDueDate != null &&
                !it.currentOrNextDueDate.isAfter(endDate)
        }
        val upcomingDues = duesRepository.getPendingDuesSnapshot().filter {
            it.reminderDate != null && !it.reminderDate.isAfter(endDate)
        }
        return UpcomingItemsResult(
            windowEndDateIso = endDate.toString(),
            upcomingExpenses = overviewBills.map {
                "${it.expense.title}: ${Formatters.formatRupees(it.expense.amount)} due ${it.currentOrNextDueDate}"
            },
            upcomingDueReminders = upcomingDues.map {
                "${it.personName} (${it.direction.name}): ${Formatters.formatRupees(it.amount)} on ${it.reminderDate}"
            }
        )
    }

    suspend fun listConfiguredTrackers(
        today: LocalDate = LocalDate.now()
    ): ConfiguredTrackersResult {
        val daily = milkRepository.getActiveItemsSnapshot()
        val expenses = billsRepository.getAllExpensesSnapshot()
        val dues = duesRepository.getPendingDuesSnapshot()
        val duesOverview = DuesCalculator.summarize(dues, today)

        return ConfiguredTrackersResult(
            dailyEssentials = daily.map { item ->
                if (item.isSessionPack) {
                    "${item.name} (Class Pack: ${item.packSessionCount} classes, ${WeekdayScheduleMask.formatShort(item.scheduledDaysMask)})"
                } else {
                    "${item.name} (${Formatters.formatQty(item.defaultQuantityKg)} ${item.unit}/day, cycle day ${item.billingCycleDay})"
                }
            },
            activeRecurringBills = expenses.filter { !it.isOneTime && it.status == RecurringStatus.ACTIVE }
                .map { "${it.title}: ${Formatters.formatRupees(it.amount)} (${it.frequency.label})" },
            pendingDuesCount = dues.size,
            totalOwedToUserFormatted = Formatters.formatRupees(duesOverview.totalOwedToMe),
            totalUserOwesFormatted = Formatters.formatRupees(duesOverview.totalIOwe)
        )
    }

    // -------------------------------------------------------------------------
    // 21–23: Class / Session Pack Trackers (Tuition, Skating, Music, etc.)
    // -------------------------------------------------------------------------

    suspend fun addClassSessionPack(
        name: String,
        packSize: Int,
        packFee: Double,
        schedulePreset: String? = null,
        startDateIso: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val cleanName = name.trim().ifEmpty { "Tuition" }
        val safePackSize = packSize.coerceIn(1, 365)
        val startDate = parseDateOrDefault(startDateIso, today)
        val mask = when (schedulePreset?.trim()?.uppercase()) {
            "TTS", "TUE_THU_SAT" -> WeekdayScheduleMask.TTS
            "MON_TO_SAT", "DAILY_EXCEPT_SUN" -> WeekdayScheduleMask.MON_TO_SAT
            "MON_TO_FRI", "WEEKDAYS" -> WeekdayScheduleMask.MON_TO_FRI
            else -> WeekdayScheduleMask.MWF
        }

        milkRepository.addDailyItem(
            name = cleanName,
            unit = "class",
            startDate = startDate,
            defaultQuantity = 1.0,
            initialRatePerUnit = packFee.coerceAtLeast(0.0),
            billingCycleDay = 1,
            trackingMode = DailyTrackingMode.SESSION_PACK,
            scheduledDaysMask = mask,
            packSessionCount = safePackSize
        )
        val feeText = "${Formatters.formatRupees(packFee)} / $safePackSize classes"
        return LifeSortedActionResult(
            success = true,
            summary = "Added Class Pack '$cleanName' ($feeText, ${WeekdayScheduleMask.formatShort(mask)}).",
            itemOrTitle = cleanName,
            formattedAmount = feeText,
            effectiveDate = startDate.toString()
        )
    }

    suspend fun logClassSessionStatus(
        className: String,
        status: String,
        dateIso: String? = null,
        today: LocalDate = LocalDate.now()
    ): LifeSortedActionResult {
        val items = milkRepository.getActiveItemsSnapshot().filter { it.isSessionPack }
        val item = items.firstOrNull {
            it.name.contains(className.trim(), ignoreCase = true) ||
                className.trim().contains(it.name, ignoreCase = true)
        } ?: items.firstOrNull()
            ?: throw IllegalArgumentException("No Class/Session Pack matching '$className' found.")

        val date = parseDateOrDefault(dateIso, today, today)
        val parsedStatus = when (status.trim().uppercase()) {
            "SKIP", "SKIP_PAID", "PAID_LEAVE", "STUDENT_SKIP" -> SessionOverrideType.SKIP_PAID
            "OFF", "INSTRUCTOR_OFF", "TEACHER_OFF", "FREE_OFF", "CANCELLED" -> SessionOverrideType.INSTRUCTOR_OFF
            else -> SessionOverrideType.ATTENDED
        }
        milkRepository.setSessionDayOverride(item.id, date, parsedStatus)
        val label = when (parsedStatus) {
            SessionOverrideType.ATTENDED -> "Attended (+1 class)"
            SessionOverrideType.SKIP_PAID -> "Skip — Your Leave, Paid (+1 class)"
            SessionOverrideType.INSTRUCTOR_OFF -> "Off — Instructor Off, Free (0 classes)"
            SessionOverrideType.REST_DAY -> "Rest Day (0 classes)"
        }
        return LifeSortedActionResult(
            success = true,
            summary = "Marked ${item.name} on ${Formatters.formatFullDate(date)} as $label.",
            itemOrTitle = item.name,
            formattedAmount = label,
            effectiveDate = date.toString()
        )
    }

    suspend fun getClassPackSummary(
        className: String? = null,
        markSettled: Boolean = false,
        today: LocalDate = LocalDate.now()
    ): ClassPackSummaryResult {
        val items = milkRepository.getActiveItemsSnapshot().filter { it.isSessionPack }
        require(items.isNotEmpty()) { "No Class/Session Pack trackers exist yet." }
        val query = className?.trim().orEmpty()
        val item = if (query.isEmpty()) items.first() else {
            items.firstOrNull { it.name.contains(query, ignoreCase = true) || query.contains(it.name, ignoreCase = true) }
                ?: items.first()
        }
        val rates = milkRepository.getRatesForItemSnapshot(item.id)
        val overrides = milkRepository.getAllOverridesForItemSnapshot(item.id)
        var settlements = milkRepository.getAllSettlementsSnapshot().filter { it.itemId == item.id }
        var packs = SessionPackCalculator.calculateAllPacks(item, rates, overrides, settlements, today)
        var active = packs.lastOrNull { it.billableCount > 0 } ?: packs.first()

        if (markSettled) {
            val endDate = active.completedOnDate ?: active.projectedCompletionDate ?: today
            milkRepository.markCycleSettled(
                itemId = item.id,
                cycleStartDate = active.settlementKeyDate,
                cycleEndDate = endDate,
                settledAmount = active.packFee.toDouble(),
                settledOnDate = today
            )
            settlements = milkRepository.getAllSettlementsSnapshot().filter { it.itemId == item.id }
            packs = SessionPackCalculator.calculateAllPacks(item, rates, overrides, settlements, today)
            active = packs.first { it.packNumber == active.packNumber }
        }

        return ClassPackSummaryResult(
            itemName = item.name,
            packNumber = active.packNumber,
            billableCount = active.billableCount,
            packSize = active.packSize,
            remainingClasses = active.remainingClasses,
            attendedCount = active.attendedDates.size,
            skipPaidCount = active.skipPaidDates.size,
            instructorOffCount = active.instructorOffDates.size,
            packFeeFormatted = Formatters.formatRupees(active.packFee),
            isSettled = active.isSettled
        )
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private suspend fun resolveDailyItem(nameQuery: String?): MilkConfigModel {
        val items = milkRepository.getActiveItemsSnapshot()
        require(items.isNotEmpty()) { "No Daily Essential items exist yet in LifeSorted." }
        val clean = nameQuery?.trim().orEmpty()
        if (clean.isEmpty()) return items.first()
        return items.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            ?: items.firstOrNull {
                it.name.contains(clean, ignoreCase = true) || clean.contains(it.name, ignoreCase = true)
            }
            ?: items.first()
    }

    private fun parseDateOrDefault(
        raw: String?,
        fallback: LocalDate,
        today: LocalDate = fallback
    ): LocalDate {
        val text = raw?.trim()?.lowercase().orEmpty()
        if (text.isEmpty()) return fallback
        return when (text) {
            "today" -> today
            "tomorrow" -> today.plusDays(1)
            "yesterday" -> today.minusDays(1)
            else -> runCatching { LocalDate.parse(text) }.getOrDefault(fallback)
        }
    }

    private fun parseRecurringFrequency(raw: String): RecurrenceFrequency {
        val clean = raw.trim().uppercase()
        return when {
            "QUARTER" in clean || "QTR" in clean -> RecurrenceFrequency.QUARTERLY
            "BI" in clean || "HALF" in clean || "SEMI" in clean -> RecurrenceFrequency.BI_ANNUALLY
            "YEAR" in clean || "ANNUAL" in clean -> RecurrenceFrequency.YEARLY
            else -> RecurrenceFrequency.MONTHLY
        }
    }

    private fun parseHorizon(raw: String): DashboardHorizon {
        val clean = raw.trim().uppercase()
        return when {
            "QUARTER" in clean || "QTR" in clean -> DashboardHorizon.QUARTERLY
            "BI" in clean || "HALF" in clean || "SEMI" in clean -> DashboardHorizon.BI_ANNUAL
            "YEAR" in clean || "ANNUAL" in clean -> DashboardHorizon.YEARLY
            else -> DashboardHorizon.MONTHLY
        }
    }

    private fun inferCategory(title: String, isOneTime: Boolean): ExpenseCategory {
        val lower = title.lowercase()
        return when {
            "tuition" in lower || "tution" in lower -> ExpenseCategory.TUITION
            "school" in lower -> ExpenseCategory.SCHOOL_FEE
            "skat" in lower -> ExpenseCategory.SKATING
            "sport" in lower || "coach" in lower || "music" in lower -> ExpenseCategory.COACHING_ACTIVITY
            "maintenance" in lower || "society" in lower -> ExpenseCategory.SOCIETY_MAINTENANCE
            "wifi" in lower || "wi-fi" in lower || "internet" in lower || "broadband" in lower -> ExpenseCategory.WIFI_INTERNET
            "electric" in lower || "power" in lower -> ExpenseCategory.ELECTRICITY
            "mobile" in lower || "phone" in lower || "recharge" in lower || "dth" in lower -> ExpenseCategory.MOBILE_DTH
            "gas" in lower || "cylinder" in lower -> ExpenseCategory.COOKING_GAS
            "rent" in lower || "emi" in lower || "mortgage" in lower -> ExpenseCategory.RENT_EMI
            "maid" in lower || "cook" in lower || "help" in lower -> ExpenseCategory.HOUSE_HELP
            "repair" in lower || "service" in lower || "ac " in lower || "plumb" in lower -> ExpenseCategory.HOME_REPAIR
            "doctor" in lower || "medic" in lower || "health" in lower || "pharma" in lower -> ExpenseCategory.MEDICAL_HEALTH
            "shop" in lower || "grocer" in lower -> ExpenseCategory.SHOPPING_GROCERY
            "petrol" in lower || "fuel" in lower || "diesel" in lower || "cab" in lower || "travel" in lower -> ExpenseCategory.VEHICLE_TRAVEL
            "card" in lower -> ExpenseCategory.CREDIT_CARD
            "insur" in lower -> ExpenseCategory.INSURANCE
            "netflix" in lower || "ott" in lower || "prime" in lower || "sub" in lower -> ExpenseCategory.SUBSCRIPTION
            isOneTime -> ExpenseCategory.SHOPPING_GROCERY
            else -> ExpenseCategory.OTHER
        }
    }
}
