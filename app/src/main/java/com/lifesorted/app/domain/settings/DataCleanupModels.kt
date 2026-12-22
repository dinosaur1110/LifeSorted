package com.lifesorted.app.domain.settings

data class DataCountsSummary(
    val oneTimeExpensesCount: Int = 0,
    val recurringBillsCount: Int = 0,
    val pendingDuesCount: Int = 0,
    val settledDuesCount: Int = 0,
    val dailyItemsCount: Int = 0,
    val dailyLogsAndSettlementsCount: Int = 0
) {
    val totalDuesCount: Int
        get() = pendingDuesCount + settledDuesCount
}

data class DataCleanupSelection(
    val clearOneTimeExpenses: Boolean = false,
    val clearRecurringBills: Boolean = false,
    val clearSettledDuesOnly: Boolean = false,
    val clearAllDues: Boolean = false,
    val clearDailyLogsOnly: Boolean = false,
    val resetAllDailyTrackers: Boolean = false
) {
    val hasAnySelected: Boolean
        get() = clearOneTimeExpenses ||
            clearRecurringBills ||
            clearSettledDuesOnly ||
            clearAllDues ||
            clearDailyLogsOnly ||
            resetAllDailyTrackers

    val isFullReset: Boolean
        get() = clearOneTimeExpenses &&
            clearRecurringBills &&
            clearAllDues &&
            resetAllDailyTrackers

    fun selectedDescriptions(): List<String> = buildList {
        if (clearOneTimeExpenses) add("All One-Time Expenses")
        if (clearRecurringBills) add("All Recurring Bills & payment logs")
        if (clearAllDues) {
            add("All Personal Dues (Pending & Settled)")
        } else if (clearSettledDuesOnly) {
            add("Settled Personal Dues only (keeps Pending dues)")
        }
        if (resetAllDailyTrackers) {
            add("All Daily & Class Pack trackers (resets to fresh default)")
        } else if (clearDailyLogsOnly) {
            add("Daily & Class calendar overrides/settlements (keeps items & rates)")
        }
    }

    companion object {
        fun selectAll(): DataCleanupSelection = DataCleanupSelection(
            clearOneTimeExpenses = true,
            clearRecurringBills = true,
            clearSettledDuesOnly = true,
            clearAllDues = true,
            clearDailyLogsOnly = true,
            resetAllDailyTrackers = true
        )
    }
}
