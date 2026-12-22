package com.lifesorted.app.ui.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringExpenseOverviewItem
import com.lifesorted.app.ui.bills.components.RecurringBillEntryDialog
import com.lifesorted.app.ui.bills.components.RecurringBillFilterBar
import com.lifesorted.app.ui.bills.components.RecurringBillItemCard
import com.lifesorted.app.ui.bills.components.RecurringBillsEmptyState
import java.time.LocalDate

@Composable
fun RecurringBillsScreen(
    uiState: RecurringBillsUiState,
    onSelectTab: (BillsListTab) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onOpenEditDialog: (RecurringExpense) -> Unit,
    onDismissEditDialog: () -> Unit,
    onAddExpense: suspend (
        String,
        ExpenseCategory,
        Double,
        RecurrenceFrequency,
        LocalDate,
        String,
        Boolean
    ) -> Result<Unit>,
    onUpdateExpense: suspend (
        Long,
        String,
        ExpenseCategory,
        Double,
        RecurrenceFrequency,
        LocalDate,
        String
    ) -> Result<Unit>,
    onMarkPaid: (RecurringExpenseOverviewItem) -> Unit,
    onUndoPaid: (RecurringExpenseOverviewItem) -> Unit,
    onPauseExpense: (RecurringExpense) -> Unit,
    onStopExpense: (RecurringExpense) -> Unit,
    onResumeExpense: (RecurringExpense) -> Unit,
    onDeleteExpense: (RecurringExpense) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                RecurringBillFilterBar(
                    selectedTab = uiState.selectedTab,
                    recurringCount = uiState.recurringItems.size,
                    oneTimeCount = uiState.oneTimeItems.size,
                    inactiveCount = uiState.inactiveItems.size,
                    onSelectTab = onSelectTab
                )
            }

            if (uiState.visibleItems.isEmpty()) {
                item {
                    RecurringBillsEmptyState(selectedTab = uiState.selectedTab)
                }
            } else {
                items(
                    items = uiState.visibleItems,
                    key = { it.expense.id }
                ) { item ->
                    RecurringBillItemCard(
                        item = item,
                        onMarkPaid = { onMarkPaid(item) },
                        onUndoPaid = { onUndoPaid(item) },
                        onEdit = { onOpenEditDialog(item.expense) },
                        onPause = { onPauseExpense(item.expense) },
                        onStop = { onStopExpense(item.expense) },
                        onResume = { onResumeExpense(item.expense) },
                        onDelete = { onDeleteExpense(item.expense) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }

        ExtendedFloatingActionButton(
            onClick = onOpenAddDialog,
            icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
            text = {
                Text(
                    if (uiState.selectedTab == BillsListTab.ONE_TIME) {
                        "Add One-Time"
                    } else {
                        "Add Expense"
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (uiState.showAddDialog) {
        RecurringBillEntryDialog(
            existingExpense = null,
            defaultOneTime = uiState.addDialogDefaultOneTime,
            onSave = onAddExpense,
            onDismiss = onDismissAddDialog
        )
    }

    uiState.editingExpense?.let { expense ->
        RecurringBillEntryDialog(
            existingExpense = expense,
            defaultOneTime = expense.isOneTime,
            onSave = { title, cat, amount, freq, startDate, note, _ ->
                onUpdateExpense(expense.id, title, cat, amount, freq, startDate, note)
            },
            onDismiss = onDismissEditDialog
        )
    }
}
