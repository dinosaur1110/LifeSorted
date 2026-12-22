package com.lifesorted.app.appfunctions.model

import androidx.appfunctions.AppFunctionSerializable

/**
 * Confirmation returned after creating, updating, skipping, settling, or deleting a record in LifeSorted.
 *
 * @property success True when the requested mutation succeeded.
 * @property summary Concise human-readable confirmation message with ₹ amounts and dates.
 * @property itemOrTitle Title of the affected expense, daily delivery item, or person.
 * @property formattedAmount Formatted rupee or quantity summary for the affected record.
 * @property effectiveDate ISO YYYY-MM-DD date associated with the action.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class LifeSortedActionResult(
    val success: Boolean,
    val summary: String,
    val itemOrTitle: String,
    val formattedAmount: String,
    val effectiveDate: String
)

/**
 * Full-month expected household expense forecast combining logged daily deliveries,
 * projected remaining daily deliveries, scheduled recurring bills, and one-time expenses.
 *
 * @property monthLabel Human-readable target month, such as "December 2026".
 * @property totalExpectedFormatted Total projected household expense for the entire month in ₹.
 * @property loggedDailySoFarFormatted Daily essentials cost already accrued up to today in ₹.
 * @property projectedRemainingDailyFormatted Estimated cost for remaining days in the month in ₹.
 * @property recurringBillsFormatted Scheduled recurring bills total in the month in ₹.
 * @property oneTimeExpensesFormatted Logged one-time expenses in the month in ₹.
 * @property paidSoFarFormatted Amount already marked paid/settled in the month in ₹.
 * @property remainingToPayFormatted Unpaid expected outflow remaining in the month in ₹.
 * @property breakdownLines Per-item breakdown lines formatted as "Name: ₹Amount".
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ExpenseForecastResult(
    val monthLabel: String,
    val totalExpectedFormatted: String,
    val loggedDailySoFarFormatted: String,
    val projectedRemainingDailyFormatted: String,
    val recurringBillsFormatted: String,
    val oneTimeExpensesFormatted: String,
    val paidSoFarFormatted: String,
    val remainingToPayFormatted: String,
    val breakdownLines: List<String>
)

/**
 * Historical or current-period household expense summary across Monthly, Quarterly,
 * Bi-Annual, or Yearly horizons.
 *
 * @property periodTitle Period label such as "December 2026", "Oct – Dec 2026", or "2026 (Jan – Dec)".
 * @property horizon Selected horizon label ("Monthly", "Quarterly", "Bi-Annual", or "Yearly").
 * @property totalExpenseFormatted Combined household expense for the window in ₹.
 * @property monthlyAverageFormatted Average monthly spend across the window in ₹.
 * @property recurringBillsFormatted Recurring bills subtotal in ₹.
 * @property oneTimeExpensesFormatted One-time expenses subtotal in ₹.
 * @property dailyEssentialsFormatted Daily essential deliveries subtotal in ₹.
 * @property paidTotalFormatted Paid and settled subtotal in ₹.
 * @property pendingTotalFormatted Unpaid/unsettled subtotal in ₹.
 * @property topCategories Top spending items formatted as "Label: ₹Amount".
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ExpenseSummaryResult(
    val periodTitle: String,
    val horizon: String,
    val totalExpenseFormatted: String,
    val monthlyAverageFormatted: String,
    val recurringBillsFormatted: String,
    val oneTimeExpensesFormatted: String,
    val dailyEssentialsFormatted: String,
    val paidTotalFormatted: String,
    val pendingTotalFormatted: String,
    val topCategories: List<String>
)

/**
 * Summary of a Daily Essential item's billing cycle (such as Milk or Coconut Water).
 *
 * @property itemName Name of the daily delivery item (e.g. "Milk", "Coconut Water").
 * @property cycleTitle Human-readable billing cycle date range.
 * @property totalQuantityFormatted Total delivered quantity with unit (e.g. "29.5 kg").
 * @property totalAmountFormatted Total calculated cycle bill in ₹.
 * @property daysDelivered Count of active days with delivery > 0.
 * @property daysSkipped Count of active days marked skipped (0 quantity).
 * @property isSettled Whether this billing cycle has been marked settled/paid.
 * @property rateBreakdownLines Rate-period split lines showing quantity × rate = subtotal.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class DailyCycleSummaryResult(
    val itemName: String,
    val cycleTitle: String,
    val totalQuantityFormatted: String,
    val totalAmountFormatted: String,
    val daysDelivered: Int,
    val daysSkipped: Int,
    val isSettled: Boolean,
    val rateBreakdownLines: List<String>
)

/**
 * Summary of pending personal dues ("Owed to Me" receivables and "I Owe" liabilities).
 *
 * @property totalOwedToUserFormatted Total money others currently owe the user in ₹.
 * @property totalUserOwesFormatted Total money/liability the user currently owes others in ₹.
 * @property netBalanceFormatted Net balance (Owed to User minus User Owes) in ₹.
 * @property owedToUserEntries Individual pending receivable lines ("Person: ₹Amount").
 * @property userOwesEntries Individual pending payable lines ("Person: ₹Amount").
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PersonalDuesSummaryResult(
    val totalOwedToUserFormatted: String,
    val totalUserOwesFormatted: String,
    val netBalanceFormatted: String,
    val owedToUserEntries: List<String>,
    val userOwesEntries: List<String>
)

/**
 * Upcoming unpaid bills and personal due reminders within a lookahead window.
 *
 * @property windowEndDateIso End date of the checked window in YYYY-MM-DD.
 * @property upcomingExpenses Unpaid recurring or one-time bills due on or before windowEndDateIso.
 * @property upcomingDueReminders Pending personal due reminders scheduled on or before windowEndDateIso.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class UpcomingItemsResult(
    val windowEndDateIso: String,
    val upcomingExpenses: List<String>,
    val upcomingDueReminders: List<String>
)

/**
 * Overview of all trackers currently configured in LifeSorted.
 *
 * @property dailyEssentials Active daily essential delivery trackers with unit and cycle day.
 * @property activeRecurringBills Active repeating household bills with ₹ amount and frequency.
 * @property pendingDuesCount Count of unsettled personal due records.
 * @property totalOwedToUserFormatted Total receivable amount owed to the user in ₹.
 * @property totalUserOwesFormatted Total liability amount the user owes others in ₹.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ConfiguredTrackersResult(
    val dailyEssentials: List<String>,
    val activeRecurringBills: List<String>,
    val pendingDuesCount: Int,
    val totalOwedToUserFormatted: String,
    val totalUserOwesFormatted: String
)

/**
 * Summary of an active or historical Class / Session Pack (such as Tuition or Skating).
 *
 * @property itemName Name of the class/activity (e.g. "Tuition", "Skating").
 * @property packNumber 1-based pack number.
 * @property billableCount Completed billable classes so far (Attended + Skipped Paid).
 * @property packSize Total billable classes in one pack (e.g. 12).
 * @property remainingClasses Billable classes remaining in this pack.
 * @property attendedCount Classes actually attended.
 * @property skipPaidCount Classes skipped by the user (paid leave, still counts toward pack).
 * @property instructorOffCount Classes cancelled by the teacher/instructor (free, 0 count).
 * @property packFeeFormatted Fee for this pack in ₹.
 * @property isSettled True when this pack has been marked paid.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ClassPackSummaryResult(
    val itemName: String,
    val packNumber: Int,
    val billableCount: Int,
    val packSize: Int,
    val remainingClasses: Int,
    val attendedCount: Int,
    val skipPaidCount: Int,
    val instructorOffCount: Int,
    val packFeeFormatted: String,
    val isSettled: Boolean
)
