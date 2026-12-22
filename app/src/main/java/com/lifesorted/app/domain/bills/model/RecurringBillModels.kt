package com.lifesorted.app.domain.bills.model

import java.time.LocalDate

/**
 * Curated household expense categories (covering both recurring bills and one-time expenses)
 * plus [OTHER] for any custom user-named expense.
 */
enum class ExpenseCategory(
    val defaultLabel: String,
    val groupLabel: String,
    val suggestedForOneTime: Boolean = false
) {
    TUITION("Tuition", "Kids & Learning"),
    SCHOOL_FEE("School Fee", "Kids & Learning", suggestedForOneTime = true),
    SKATING("Skating", "Kids & Learning"),
    COACHING_ACTIVITY("Sports / Activity", "Kids & Learning"),
    SOCIETY_MAINTENANCE("Society Maintenance", "Home & Utilities"),
    WIFI_INTERNET("Wi-Fi / Internet", "Home & Utilities"),
    ELECTRICITY("Electricity", "Home & Utilities"),
    MOBILE_DTH("Mobile / DTH", "Home & Utilities"),
    COOKING_GAS("Gas / Cylinder", "Home & Utilities", suggestedForOneTime = true),
    RENT_EMI("Rent / EMI", "Home & Utilities"),
    HOUSE_HELP("Maid / House Help", "Home & Utilities"),
    HOME_REPAIR("Repair / Service", "One-Time & Upkeep", suggestedForOneTime = true),
    MEDICAL_HEALTH("Medical / Health", "One-Time & Upkeep", suggestedForOneTime = true),
    SHOPPING_GROCERY("Shopping / Household", "One-Time & Upkeep", suggestedForOneTime = true),
    VEHICLE_TRAVEL("Vehicle / Travel", "One-Time & Upkeep", suggestedForOneTime = true),
    CREDIT_CARD("Credit Card", "Finance & Subscriptions"),
    INSURANCE("Insurance", "Finance & Subscriptions"),
    SUBSCRIPTION("OTT / Subscription", "Finance & Subscriptions"),
    OTHER("Other", "Custom", suggestedForOneTime = true)
}

enum class RecurrenceFrequency(val label: String, val shortLabel: String, val monthsStep: Int) {
    ONE_TIME("One-Time", "Once", 0),
    MONTHLY("Monthly", "/ mo", 1),
    QUARTERLY("Quarterly", "/ qtr", 3),
    BI_ANNUALLY("Bi-Annually", "/ 6 mos", 6),
    YEARLY("Yearly", "/ yr", 12);

    val isOneTime: Boolean
        get() = this == ONE_TIME

    companion object {
        val recurringEntries: List<RecurrenceFrequency> =
            listOf(MONTHLY, QUARTERLY, BI_ANNUALLY, YEARLY)
    }
}

enum class RecurringStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    STOPPED("Stopped")
}

data class RecurringExpense(
    val id: Long = 0,
    val title: String,
    val category: ExpenseCategory,
    val amount: Double,
    val frequency: RecurrenceFrequency,
    val startDate: LocalDate,
    val note: String = "",
    val status: RecurringStatus = RecurringStatus.ACTIVE,
    val pausedFromDate: LocalDate? = null,
    val stoppedOnDate: LocalDate? = null
) {
    val isOneTime: Boolean
        get() = frequency.isOneTime
}

data class RecurringPaymentRecord(
    val expenseId: Long,
    val dueDate: LocalDate,
    val paidOnDate: LocalDate,
    val paidAmount: Double
)

/**
 * Resolved view of a [RecurringExpense] alongside its single or current/next scheduled occurrence.
 */
data class RecurringExpenseOverviewItem(
    val expense: RecurringExpense,
    val currentOrNextDueDate: LocalDate?,
    val isCurrentCyclePaid: Boolean,
    val paidRecordForCurrentCycle: RecurringPaymentRecord?,
    val isDueSoonOrOverdue: Boolean
)
