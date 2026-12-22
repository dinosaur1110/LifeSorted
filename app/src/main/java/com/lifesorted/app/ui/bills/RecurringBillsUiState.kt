package com.lifesorted.app.ui.bills

import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringExpenseOverviewItem

enum class BillsListTab {
    RECURRING,
    ONE_TIME,
    INACTIVE
}

data class RecurringBillsUiState(
    val selectedTab: BillsListTab = BillsListTab.RECURRING,
    val recurringItems: List<RecurringExpenseOverviewItem> = emptyList(),
    val oneTimeItems: List<RecurringExpenseOverviewItem> = emptyList(),
    val inactiveItems: List<RecurringExpenseOverviewItem> = emptyList(),
    val showAddDialog: Boolean = false,
    val addDialogDefaultOneTime: Boolean = false,
    val editingExpense: RecurringExpense? = null,
    val snackbarMessage: String? = null
) {
    val visibleItems: List<RecurringExpenseOverviewItem>
        get() = when (selectedTab) {
            BillsListTab.RECURRING -> recurringItems
            BillsListTab.ONE_TIME -> oneTimeItems
            BillsListTab.INACTIVE -> inactiveItems
        }
}
