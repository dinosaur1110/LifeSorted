package com.lifesorted.app.ui.bills.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.lifesorted.app.core.util.DecimalInputUtils
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * State holder for adding or editing either a Recurring Bill or a One-Time Expense.
 */
@Stable
class RecurringBillFormState(
    existing: RecurringExpense?,
    defaultOneTime: Boolean,
    private val scope: CoroutineScope,
    private val onSave: suspend (
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String,
        markPaidImmediately: Boolean
    ) -> Result<Unit>,
    private val onSuccess: () -> Unit
) {
    private val initialCat = existing?.category
        ?: if (defaultOneTime) ExpenseCategory.SHOPPING_GROCERY else ExpenseCategory.TUITION

    var isOneTimeMode by mutableStateOf(existing?.isOneTime ?: defaultOneTime)
        private set

    var category by mutableStateOf(initialCat)
        private set

    var title by mutableStateOf(existing?.title ?: initialCat.defaultLabel)
        private set

    var hasCustomTypedTitle by mutableStateOf(existing != null)
        private set

    var amountText by mutableStateOf(
        existing?.let { Formatters.formatQty(it.amount) } ?: ""
    )
        private set

    var recurringFrequency by mutableStateOf(
        existing?.frequency?.takeIf { !it.isOneTime } ?: RecurrenceFrequency.MONTHLY
    )
        private set

    var startDate by mutableStateOf(existing?.startDate ?: LocalDate.now())
        private set

    var noteText by mutableStateOf(existing?.note ?: "")
        private set

    var markPaidImmediately by mutableStateOf(existing == null && defaultOneTime)
        private set

    var showDatePicker by mutableStateOf(false)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    val effectiveFrequency: RecurrenceFrequency
        get() = if (isOneTimeMode) RecurrenceFrequency.ONE_TIME else recurringFrequency

    val parsedAmount: Double?
        get() = DecimalInputUtils.parsePositive(amountText)

    val canSubmit: Boolean
        get() = title.trim().isNotEmpty() && parsedAmount != null && !isSaving

    fun setMode(oneTime: Boolean) {
        if (isOneTimeMode == oneTime) return
        isOneTimeMode = oneTime
        if (!hasCustomTypedTitle) {
            val defaultCat = if (oneTime) ExpenseCategory.SHOPPING_GROCERY else ExpenseCategory.TUITION
            category = defaultCat
            title = defaultCat.defaultLabel
        }
        markPaidImmediately = oneTime
    }

    fun selectCategory(newCategory: ExpenseCategory) {
        category = newCategory
        if (newCategory == ExpenseCategory.OTHER) {
            if (!hasCustomTypedTitle) title = ""
        } else if (!hasCustomTypedTitle) {
            title = newCategory.defaultLabel
        }
        errorMessage = null
    }

    fun updateTitle(raw: String) {
        title = raw
        hasCustomTypedTitle = raw.trim().isNotEmpty() && raw.trim() != category.defaultLabel
        errorMessage = null
    }

    fun updateAmountText(raw: String) {
        amountText = raw
        errorMessage = null
    }

    fun selectRecurringFrequency(newFrequency: RecurrenceFrequency) {
        if (!newFrequency.isOneTime) {
            recurringFrequency = newFrequency
        }
    }

    fun updateStartDate(date: LocalDate) {
        startDate = date
    }

    fun updateNoteText(raw: String) {
        noteText = raw
    }

    fun updateMarkPaidImmediately(checked: Boolean) {
        markPaidImmediately = checked
    }

    fun openDatePicker() {
        showDatePicker = true
    }

    fun dismissDatePicker() {
        showDatePicker = false
    }

    fun submit() {
        val amount = parsedAmount ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        isSaving = true
        errorMessage = null
        scope.launch {
            val result = onSave(
                cleanTitle,
                category,
                amount,
                effectiveFrequency,
                startDate,
                noteText,
                markPaidImmediately
            )
            isSaving = false
            result
                .onSuccess { onSuccess() }
                .onFailure { err -> errorMessage = err.message ?: "Could not save expense." }
        }
    }
}

@Composable
fun rememberRecurringBillFormState(
    existing: RecurringExpense?,
    defaultOneTime: Boolean,
    onSave: suspend (
        String,
        ExpenseCategory,
        Double,
        RecurrenceFrequency,
        LocalDate,
        String,
        Boolean
    ) -> Result<Unit>,
    onSuccess: () -> Unit
): RecurringBillFormState {
    val scope = rememberCoroutineScope()
    return remember(existing, defaultOneTime) {
        RecurringBillFormState(
            existing = existing,
            defaultOneTime = defaultOneTime,
            scope = scope,
            onSave = onSave,
            onSuccess = onSuccess
        )
    }
}
