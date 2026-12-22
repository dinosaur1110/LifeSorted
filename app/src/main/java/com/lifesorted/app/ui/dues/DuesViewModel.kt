package com.lifesorted.app.ui.dues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.dues.model.DueStatusFilter
import com.lifesorted.app.domain.dues.repository.DuesRepository
import com.lifesorted.app.domain.dues.util.DuesCalculator
import com.lifesorted.app.domain.dues.util.DuesMessageFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate

class DuesViewModel(
    private val repository: DuesRepository
) : ViewModel() {

    private val statusFilterFlow = MutableStateFlow(DueStatusFilter.PENDING)
    private val directionFilterFlow = MutableStateFlow<DueDirection?>(null)
    private val showAddDialogFlow = MutableStateFlow(false)
    private val editingItemFlow = MutableStateFlow<DueItem?>(null)
    private val snackbarFlow = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow(DuesUiState())
    val uiState: StateFlow<DuesUiState> = _uiState.asStateFlow()

    init {
        val dialogStateFlow = combine(
            showAddDialogFlow,
            editingItemFlow,
            snackbarFlow
        ) { showAdd, editing, snackbar ->
            Triple(showAdd, editing, snackbar)
        }

        viewModelScope.launch {
            combine(
                repository.observeAllDues(),
                statusFilterFlow,
                directionFilterFlow,
                dialogStateFlow
            ) { allItems, statusFilter, directionFilter, (showAdd, editing, snackbar) ->
                val today = LocalDate.now()
                DuesUiState(
                    overview = DuesCalculator.summarize(allItems, today),
                    visibleItems = DuesCalculator.filterAndSort(
                        items = allItems,
                        statusFilter = statusFilter,
                        directionFilter = directionFilter
                    ),
                    statusFilter = statusFilter,
                    directionFilter = directionFilter,
                    showAddDialog = showAdd,
                    editingItem = editing,
                    snackbarMessage = snackbar
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun setStatusFilter(filter: DueStatusFilter) {
        statusFilterFlow.value = filter
    }

    fun setDirectionFilter(direction: DueDirection?) {
        directionFilterFlow.value = direction
    }

    fun openAddDialog() {
        showAddDialogFlow.value = true
    }

    fun dismissAddDialog() {
        showAddDialogFlow.value = false
    }

    fun openEditDialog(item: DueItem) {
        editingItemFlow.value = item
    }

    fun dismissEditDialog() {
        editingItemFlow.value = null
    }

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    suspend fun saveNewDue(
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?
    ): Result<Unit> = runCatching {
        repository.addDue(
            personName = personName,
            amount = amount,
            direction = direction,
            note = note,
            reminderDate = reminderDate
        )
        snackbarFlow.value = "Entry saved."
    }

    suspend fun updateExistingDue(
        id: Long,
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?
    ): Result<Unit> = runCatching {
        repository.updateDue(
            id = id,
            personName = personName,
            amount = amount,
            direction = direction,
            note = note,
            reminderDate = reminderDate
        )
        snackbarFlow.value = "Entry updated."
    }

    fun markSettled(item: DueItem) {
        viewModelScope.launch {
            runCatching {
                repository.markSettled(item.id, LocalDate.now())
                snackbarFlow.value = "Marked ${item.personName}'s entry as settled."
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not mark settled."
            }
        }
    }

    fun reopenDue(item: DueItem) {
        viewModelScope.launch {
            runCatching {
                repository.reopenDue(item.id)
                snackbarFlow.value = "Moved back to pending."
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not reopen entry."
            }
        }
    }

    fun snoozeByDays(item: DueItem, days: Long = 3L) {
        val base = maxOf(item.reminderDate ?: LocalDate.now(), LocalDate.now())
        val nextDate = base.plusDays(days)
        viewModelScope.launch {
            runCatching {
                repository.snoozeReminder(item.id, nextDate)
                snackbarFlow.value = "Reminder snoozed by $days days."
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not snooze reminder."
            }
        }
    }

    fun deleteDue(item: DueItem) {
        viewModelScope.launch {
            runCatching {
                repository.deleteDue(item.id)
                snackbarFlow.value = "Entry deleted."
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not delete entry."
            }
        }
    }

    fun buildWhatsAppMessage(item: DueItem): String =
        DuesMessageFormatter.formatWhatsAppMessage(item)

    class Factory(
        private val repository: DuesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DuesViewModel(repository) as T
        }
    }
}
