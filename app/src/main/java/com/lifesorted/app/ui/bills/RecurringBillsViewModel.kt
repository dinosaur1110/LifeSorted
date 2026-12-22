package com.lifesorted.app.ui.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringExpenseOverviewItem
import com.lifesorted.app.domain.bills.model.RecurringStatus
import com.lifesorted.app.domain.bills.repository.RecurringBillsRepository
import com.lifesorted.app.domain.bills.util.RecurringScheduleUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate

class RecurringBillsViewModel(
    private val repository: RecurringBillsRepository
) : ViewModel() {

    private val tabFlow = MutableStateFlow(BillsListTab.RECURRING)
    private val showAddFlow = MutableStateFlow(false)
    private val editingFlow = MutableStateFlow<RecurringExpense?>(null)
    private val snackbarFlow = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow(RecurringBillsUiState())
    val uiState: StateFlow<RecurringBillsUiState> = _uiState.asStateFlow()

    init {
        val uiControlsFlow = combine(
            tabFlow,
            showAddFlow,
            editingFlow,
            snackbarFlow
        ) { tab, showAdd, editing, snackbar ->
            UiControls(tab, showAdd, editing, snackbar)
        }

        viewModelScope.launch {
            combine(
                repository.observeAllExpenses(),
                repository.observeAllPayments(),
                uiControlsFlow
            ) { expenses, payments, controls ->
                val allOverview = RecurringScheduleUtils.buildOverviewItems(
                    expenses = expenses,
                    allPayments = payments,
                    today = LocalDate.now()
                )
                val oneTime = allOverview.filter { it.expense.isOneTime }
                val recurringActive = allOverview.filter {
                    !it.expense.isOneTime && it.expense.status == RecurringStatus.ACTIVE
                }
                val inactive = allOverview.filter {
                    !it.expense.isOneTime && it.expense.status != RecurringStatus.ACTIVE
                }

                RecurringBillsUiState(
                    selectedTab = controls.tab,
                    recurringItems = recurringActive,
                    oneTimeItems = oneTime,
                    inactiveItems = inactive,
                    showAddDialog = controls.showAdd,
                    addDialogDefaultOneTime = controls.tab == BillsListTab.ONE_TIME,
                    editingExpense = controls.editing,
                    snackbarMessage = controls.snackbar
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun selectTab(tab: BillsListTab) {
        tabFlow.value = tab
    }

    fun openAddDialog() {
        showAddFlow.value = true
    }

    fun dismissAddDialog() {
        showAddFlow.value = false
    }

    fun openEditDialog(expense: RecurringExpense) {
        editingFlow.value = expense
    }

    fun dismissEditDialog() {
        editingFlow.value = null
    }

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String,
        markPaidImmediately: Boolean
    ): Result<Unit> = runCatching {
        repository.addExpense(
            title = title,
            category = category,
            amount = amount,
            frequency = frequency,
            startDate = startDate,
            note = note,
            markPaidImmediately = markPaidImmediately
        )
        snackbarFlow.value = if (frequency.isOneTime) {
            "One-time expense added."
        } else {
            "Recurring expense added."
        }
    }

    suspend fun updateExpense(
        id: Long,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String
    ): Result<Unit> = runCatching {
        repository.updateExpense(id, title, category, amount, frequency, startDate, note)
        snackbarFlow.value = "Expense updated."
    }

    fun markPaid(item: RecurringExpenseOverviewItem) {
        val dueDate = item.currentOrNextDueDate ?: return
        viewModelScope.launch {
            runCatching {
                repository.markOccurrencePaid(
                    expenseId = item.expense.id,
                    dueDate = dueDate,
                    paidAmount = item.expense.amount,
                    paidOnDate = LocalDate.now()
                )
                snackbarFlow.value = "Marked ${item.expense.title} as paid."
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not mark as paid."
            }
        }
    }

    fun undoPaid(item: RecurringExpenseOverviewItem) {
        val dueDate = item.currentOrNextDueDate ?: return
        viewModelScope.launch {
            runCatching {
                repository.unmarkOccurrencePaid(item.expense.id, dueDate)
                snackbarFlow.value = "Payment status undone."
            }
        }
    }

    fun pauseExpense(expense: RecurringExpense) {
        viewModelScope.launch {
            runCatching {
                repository.pauseExpense(expense.id, LocalDate.now())
                snackbarFlow.value = "${expense.title} paused (past history kept)."
            }
        }
    }

    fun stopExpense(expense: RecurringExpense) {
        viewModelScope.launch {
            runCatching {
                repository.stopExpense(expense.id, LocalDate.now())
                snackbarFlow.value = "${expense.title} stopped (past history kept)."
            }
        }
    }

    fun resumeExpense(expense: RecurringExpense) {
        viewModelScope.launch {
            runCatching {
                repository.resumeExpense(expense.id)
                snackbarFlow.value = "${expense.title} resumed."
            }
        }
    }

    fun deleteExpense(expense: RecurringExpense) {
        viewModelScope.launch {
            runCatching {
                repository.deleteExpense(expense.id)
                snackbarFlow.value = "${expense.title} deleted."
            }
        }
    }

    private data class UiControls(
        val tab: BillsListTab,
        val showAdd: Boolean,
        val editing: RecurringExpense?,
        val snackbar: String?
    )

    class Factory(
        private val repository: RecurringBillsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecurringBillsViewModel(repository) as T
        }
    }
}
