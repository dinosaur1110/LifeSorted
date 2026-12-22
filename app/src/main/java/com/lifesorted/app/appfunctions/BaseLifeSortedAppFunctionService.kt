package com.lifesorted.app.appfunctions

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.lifesorted.app.LifeSortedApp
import com.lifesorted.app.appfunctions.model.ClassPackSummaryResult
import com.lifesorted.app.appfunctions.model.ConfiguredTrackersResult
import com.lifesorted.app.appfunctions.model.DailyCycleSummaryResult
import com.lifesorted.app.appfunctions.model.ExpenseForecastResult
import com.lifesorted.app.appfunctions.model.ExpenseSummaryResult
import com.lifesorted.app.appfunctions.model.LifeSortedActionResult
import com.lifesorted.app.appfunctions.model.PersonalDuesSummaryResult
import com.lifesorted.app.appfunctions.model.UpcomingItemsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android AppFunctions (Android MCP) bound service exposing LifeSorted's 20 capabilities
 * directly to the Android OS intelligence layer and Google Gemini app.
 *
 * KSP generates the concrete `LifeSortedAppFunctionService` class and
 * `assets/lifesorted_app_function_service.xml` schema manifest at compile time.
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@AppFunctionServiceEntryPoint(
    serviceName = "LifeSortedAppFunctionService",
    appFunctionXmlFileName = "lifesorted_app_function_service"
)
abstract class BaseLifeSortedAppFunctionService : AppFunctionService() {

    private val handler: LifeSortedAppFunctionsHandler
        get() = (applicationContext as LifeSortedApp).container.appFunctionsHandler

    // -------------------------------------------------------------------------
    // 1–5: One-Time & Recurring Household Expenses
    // -------------------------------------------------------------------------

    /**
     * Logs a one-time / ad-hoc household or personal expense in LifeSorted (for example: petrol,
     * fuel, groceries, AC repair, doctor visit, shopping, or cab fare).
     *
     * @param title Name of the expense, such as "Petrol", "Groceries", or "AC Repair".
     * @param amount Expense amount in Indian Rupees (₹), such as 2500.0.
     * @param dateIso Optional expense date in YYYY-MM-DD format (or "today", "yesterday"). Defaults to today when null.
     * @param isPaid True if the expense has already been paid (defaults to true).
     * @param note Optional short note or description.
     * @return Confirmation summary of the logged one-time expense.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addOneTimeExpense(
        title: String,
        amount: Double,
        dateIso: String? = null,
        isPaid: Boolean = true,
        note: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.addOneTimeExpense(title, amount, dateIso, isPaid, note)
    }

    /**
     * Adds a repeating recurring household bill or fee in LifeSorted (for example: Mobile Bill,
     * Tuition, School Fee, Skating, Wi-Fi, Electricity, Society Maintenance, or Rent/EMI).
     *
     * @param title Name of the recurring bill, such as "Mobile Bill" or "Skating".
     * @param amount Amount in Indian Rupees (₹) per billing cycle.
     * @param frequency Billing recurrence: "MONTHLY", "QUARTERLY", "BI_ANNUALLY", or "YEARLY".
     * @param startDateIso Optional first due date in YYYY-MM-DD format (defaults to today when null).
     * @param isPaid True if the initial cycle is already paid (defaults to false).
     * @param note Optional note.
     * @return Confirmation summary of the created recurring bill.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addRecurringExpense(
        title: String,
        amount: Double,
        frequency: String,
        startDateIso: String? = null,
        isPaid: Boolean = false,
        note: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.addRecurringExpense(title, amount, frequency, startDateIso, isPaid, note)
    }

    /**
     * Marks an existing recurring bill or one-time expense as paid (or unpaid) in LifeSorted.
     *
     * @param titleQuery Name or partial name of the expense to match, such as "Mobile Bill" or "Wi-Fi".
     * @param isPaid True to mark paid, false to reopen as unpaid.
     * @return Confirmation summary of the updated payment status.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun markExpensePaid(
        titleQuery: String,
        isPaid: Boolean = true
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.markExpensePaid(titleQuery, isPaid)
    }

    /**
     * Pauses, stops, or resumes an existing recurring bill in LifeSorted while preserving all past history.
     *
     * @param titleQuery Name of the recurring bill to match, such as "Skating" or "Tuition".
     * @param status Target status: "PAUSED", "STOPPED", or "ACTIVE".
     * @return Confirmation summary of the updated recurring status.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun changeRecurringExpenseStatus(
        titleQuery: String,
        status: String
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.changeRecurringExpenseStatus(titleQuery, status)
    }

    /**
     * Deletes a recurring bill or one-time expense matching the provided title from LifeSorted.
     *
     * @param titleQuery Name of the expense to delete.
     * @return Confirmation summary of the deleted expense.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun deleteExpense(
        titleQuery: String
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.deleteExpense(titleQuery)
    }

    // -------------------------------------------------------------------------
    // 6–12: Multi-Item Daily Essentials (Milk, Coconut Water, Water Jars, etc.)
    // -------------------------------------------------------------------------

    /**
     * Adds a new custom Daily Essential delivery tracker item in LifeSorted (such as Coconut Water,
     * Milk, Water Jars, Tiffin, Flowers, or Newspaper).
     *
     * @param name Item name, such as "Coconut Water" or "Water Jars".
     * @param unit Quantity unit label, such as "pc", "kg", "L", "jar", or "pkt".
     * @param defaultDailyQuantity Default quantity delivered each day when not overridden.
     * @param ratePerUnit Price in Indian Rupees (₹) per unit.
     * @param startDateIso Optional tracking start date in YYYY-MM-DD format (defaults to today).
     * @param billingCycleDay Day of month (1..31) when each billing cycle starts, e.g. 1 for 1st–31st or 8 for 8th–7th.
     * @return Confirmation summary of the newly created Daily Essential tracker.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addDailyEssentialItem(
        name: String,
        unit: String,
        defaultDailyQuantity: Double,
        ratePerUnit: Double,
        startDateIso: String? = null,
        billingCycleDay: Int = 1
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.addDailyEssentialItem(name, unit, defaultDailyQuantity, ratePerUnit, startDateIso, billingCycleDay)
    }

    /**
     * Logs or overrides the delivered quantity for a Daily Essential item (such as Milk or Coconut Water)
     * on a specific date.
     *
     * @param quantity Delivered quantity on that date (pass 0.0 if skipped).
     * @param itemName Optional Daily Essential item name (e.g. "Milk" or "Coconut Water"; defaults to primary item if omitted).
     * @param dateIso Optional date in YYYY-MM-DD format (or "today", "tomorrow", "yesterday"; defaults to today).
     * @return Confirmation summary of the logged quantity.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun logDailyItemQuantity(
        quantity: Double,
        itemName: String? = null,
        dateIso: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.logDailyItemQuantity(quantity, itemName, dateIso)
    }

    /**
     * Marks a Daily Essential delivery item (such as Milk or Coconut Water) as skipped (0 quantity)
     * on a single date or an inclusive date range.
     *
     * @param itemName Optional Daily Essential item name (defaults to primary item when null).
     * @param startDateIso Start date to skip in YYYY-MM-DD format (or "today", "tomorrow"; defaults to today).
     * @param endDateIso Optional inclusive end date in YYYY-MM-DD format (defaults to startDateIso).
     * @return Confirmation summary of the skipped date(s).
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun skipDailyItemDates(
        itemName: String? = null,
        startDateIso: String? = null,
        endDateIso: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.skipDailyItemDates(itemName, startDateIso, endDateIso)
    }

    /**
     * Resets an overridden date for a Daily Essential item back to its standard default daily quantity.
     *
     * @param itemName Optional Daily Essential item name (defaults to primary item when null).
     * @param dateIso Optional date in YYYY-MM-DD format (defaults to today).
     * @return Confirmation summary of the reset date.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun resetDailyItemDate(
        itemName: String? = null,
        dateIso: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.resetDailyItemDate(itemName, dateIso)
    }

    /**
     * Adds an effective-dated price/rate change for a Daily Essential item (such as Milk or Coconut Water)
     * from a specific date onward without altering earlier dates or past months.
     *
     * @param newRatePerUnit New price in Indian Rupees (₹) per unit, such as 80.0.
     * @param effectiveFromDateIso Effective start date in YYYY-MM-DD format (or "today", "tomorrow"; defaults to tomorrow).
     * @param itemName Optional Daily Essential item name, such as "Milk" (defaults to primary item).
     * @param note Optional note for the rate change.
     * @return Confirmation summary of the saved rate change.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addDailyItemRateChange(
        newRatePerUnit: Double,
        effectiveFromDateIso: String? = null,
        itemName: String? = null,
        note: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.addDailyItemRateChange(newRatePerUnit, effectiveFromDateIso, itemName, note)
    }

    /**
     * Updates a Daily Essential item's default daily quantity or billing cycle start day of month (1..31).
     *
     * @param itemName Optional Daily Essential item name (defaults to primary item).
     * @param defaultDailyQuantity New default daily quantity (pass -1.0 to keep unchanged).
     * @param billingCycleDay New billing cycle start day 1..31, e.g. 8 for 8th-to-7th (pass -1 to keep unchanged).
     * @return Confirmation summary of the updated defaults.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun updateDailyItemDefaults(
        itemName: String? = null,
        defaultDailyQuantity: Double = -1.0,
        billingCycleDay: Int = -1
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.updateDailyItemDefaults(itemName, defaultDailyQuantity, billingCycleDay)
    }

    /**
     * Retrieves the billing cycle bill summary (total quantity, ₹ amount, skipped days, and rate-period breakdown)
     * for a Daily Essential item, and optionally marks the cycle settled.
     *
     * @param itemName Optional Daily Essential item name, such as "Milk" or "Coconut Water".
     * @param cycleOffset 0 for current billing cycle, -1 for previous cycle.
     * @param markSettled Set true to mark the queried billing cycle as settled/paid.
     * @return Structured billing cycle summary and rate breakdown.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getDailyItemCycleSummary(
        itemName: String? = null,
        cycleOffset: Int = 0,
        markSettled: Boolean = false
    ): DailyCycleSummaryResult = withContext(Dispatchers.IO) {
        handler.getDailyItemCycleSummary(itemName, cycleOffset, markSettled)
    }

    // -------------------------------------------------------------------------
    // 13–16: Personal Dues ("Owed to Me" & "I Owe")
    // -------------------------------------------------------------------------

    /**
     * Records money someone owes the user ("OWED_TO_ME") or money the user owes someone else ("I_OWE"),
     * with an optional follow-up reminder date.
     *
     * @param personName Name of the person, such as "Rahul" or "Aman".
     * @param amount Amount in Indian Rupees (₹).
     * @param direction "OWED_TO_ME" if the person owes the user; "I_OWE" if the user owes the person.
     * @param note Optional reason or context, such as "Dinner split".
     * @param reminderDateIso Optional follow-up reminder date in YYYY-MM-DD format.
     * @return Confirmation summary of the recorded due.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addPersonalDue(
        personName: String,
        amount: Double,
        direction: String,
        note: String? = null,
        reminderDateIso: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.addPersonalDue(personName, amount, direction, note, reminderDateIso)
    }

    /**
     * Retrieves all pending personal dues in LifeSorted (total owed to the user, total the user owes others,
     * net balance, and individual entries).
     *
     * @return Structured summary of pending receivables and liabilities.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getPersonalDuesSummary(): PersonalDuesSummaryResult = withContext(Dispatchers.IO) {
        handler.getPersonalDuesSummary()
    }

    /**
     * Marks a pending personal due for a person as settled/completed.
     *
     * @param personNameQuery Name of the person whose due should be settled.
     * @return Confirmation summary of the settled due.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun settlePersonalDue(
        personNameQuery: String
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.settlePersonalDue(personNameQuery)
    }

    /**
     * Snoozes a person's pending due reminder date forward by a number of days.
     *
     * @param personNameQuery Name of the person whose reminder should be snoozed.
     * @param snoozeDays Number of days to push the reminder forward (defaults to 3).
     * @return Confirmation summary with the new reminder date.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun snoozePersonalDueReminder(
        personNameQuery: String,
        snoozeDays: Int = 3
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.snoozePersonalDueReminder(personNameQuery, snoozeDays)
    }

    // -------------------------------------------------------------------------
    // 17–20: Expense Forecast, Historical Horizons & Tracker Discovery
    // -------------------------------------------------------------------------

    /**
     * Forecasts expected full-month household expenses in LifeSorted (combining logged daily deliveries,
     * projected remaining days in the month, scheduled recurring bills, and one-time expenses).
     *
     * @param monthOffset 0 for the current month, 1 for next month, -1 for last month.
     * @return Structured expected monthly expense forecast with per-item breakdown.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getExpectedExpenseForecast(
        monthOffset: Int = 0
    ): ExpenseForecastResult = withContext(Dispatchers.IO) {
        handler.getExpectedExpenseForecast(monthOffset)
    }

    /**
     * Retrieves household expense totals and category breakdown for a Monthly, Quarterly,
     * Bi-Annual, or Yearly horizon.
     *
     * @param horizon Period horizon: "MONTHLY", "QUARTERLY", "BI_ANNUAL", or "YEARLY".
     * @param periodOffset 0 for the current period, -1 for the previous period (e.g. last month / last quarter / last year).
     * @return Structured expense summary for the requested period.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getHistoricalExpenseSummary(
        horizon: String? = null,
        periodOffset: Int = 0
    ): ExpenseSummaryResult = withContext(Dispatchers.IO) {
        handler.getHistoricalExpenseSummary(horizon ?: "MONTHLY", periodOffset)
    }

    /**
     * Lists unpaid recurring/one-time bills and personal due reminders coming up within the next N days.
     *
     * @param daysAhead Lookahead window in days (1..60, defaults to 7).
     * @return Upcoming bills and due reminders.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getUpcomingBillsAndDues(
        daysAhead: Int = 7
    ): UpcomingItemsResult = withContext(Dispatchers.IO) {
        handler.getUpcomingBillsAndDues(daysAhead)
    }

    /**
     * Lists all configured Daily Essential items, active recurring household bills, and pending personal
     * dues balances currently tracked in LifeSorted.
     *
     * @return Overview of all active trackers in LifeSorted.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun listConfiguredTrackers(): ConfiguredTrackersResult = withContext(Dispatchers.IO) {
        handler.listConfiguredTrackers()
    }

    // -------------------------------------------------------------------------
    // 21–23: Class / Session Pack Trackers (Tuition, Skating, Music, Yoga)
    // -------------------------------------------------------------------------

    /**
     * Adds a Class / Session Pack tracker (for example: Tuition, Skating, Music, Swimming, or Yoga)
     * where every N billable classes equal 1 pack fee, with Sunday off by default.
     *
     * @param name Class or activity name, such as "Tuition" or "Skating".
     * @param packSize Number of billable classes per pack, such as 12.
     * @param packFee Fee per completed pack in Indian Rupees (₹), such as 2000.0.
     * @param schedulePreset Weekday schedule preset: "MWF" (Mon/Wed/Fri), "TTS" (Tue/Thu/Sat), or "MON_TO_SAT".
     * @param startDateIso Optional start date in YYYY-MM-DD format (defaults to today).
     * @return Confirmation summary of the created Class Pack tracker.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addClassSessionPack(
        name: String,
        packSize: Int,
        packFee: Double,
        schedulePreset: String? = null,
        startDateIso: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.addClassSessionPack(name, packSize, packFee, schedulePreset, startDateIso)
    }

    /**
     * Marks a specific date on a Class / Session Pack (such as Tuition or Skating) as Attended (+1),
     * Skip — Student Leave, Paid (+1), or Off — Instructor Off, Free (0).
     *
     * @param className Name of the class tracker, such as "Tuition" or "Skating".
     * @param status Target status: "ATTENDED", "SKIP_PAID" (student skipped, still counts +1), or "INSTRUCTOR_OFF" (teacher off, counts 0).
     * @param dateIso Optional date in YYYY-MM-DD format (or "today", "tomorrow", "yesterday"; defaults to today).
     * @return Confirmation summary of the logged class status.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun logClassSessionStatus(
        className: String,
        status: String,
        dateIso: String? = null
    ): LifeSortedActionResult = withContext(Dispatchers.IO) {
        handler.logClassSessionStatus(className, status, dateIso)
    }

    /**
     * Retrieves progress and attendance counts for a Class / Session Pack (e.g. "8 / 12 classes completed")
     * and optionally marks the pack settled/paid.
     *
     * @param className Optional name of the class tracker, such as "Tuition".
     * @param markSettled Set true to mark the active class pack as paid/settled.
     * @return Structured class pack progress and attendance summary.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getClassPackSummary(
        className: String? = null,
        markSettled: Boolean = false
    ): ClassPackSummaryResult = withContext(Dispatchers.IO) {
        handler.getClassPackSummary(className, markSettled)
    }
}
