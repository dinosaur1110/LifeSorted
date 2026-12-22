package com.lifesorted.app.ui.dues.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.lifesorted.app.core.util.DecimalInputUtils
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * State holder (Compose equivalent of a React custom hook) for adding or editing a personal due.
 */
@Stable
class DueEntryFormState(
    existingItem: DueItem?,
    private val scope: CoroutineScope,
    private val onSave: suspend (
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?
    ) -> Result<Unit>,
    private val onSuccess: (reminderDate: LocalDate?) -> Unit
) {
    var direction by mutableStateOf(existingItem?.direction ?: DueDirection.OWED_TO_ME)
        private set

    var personName by mutableStateOf(existingItem?.personName ?: "")
        private set

    var amountText by mutableStateOf(
        existingItem?.let { Formatters.formatQty(it.amount) } ?: ""
    )
        private set

    var noteText by mutableStateOf(existingItem?.note ?: "")
        private set

    var reminderDate by mutableStateOf(existingItem?.reminderDate)
        private set

    var showDatePicker by mutableStateOf(false)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    val parsedAmount: Double?
        get() = DecimalInputUtils.parsePositive(amountText)

    val canSubmit: Boolean
        get() = personName.trim().isNotEmpty() && parsedAmount != null && !isSaving

    fun updateDirection(newDirection: DueDirection) {
        direction = newDirection
    }

    fun updatePersonName(value: String) {
        personName = value
        errorMessage = null
    }

    fun updateAmountText(raw: String) {
        amountText = raw
        errorMessage = null
    }

    fun updateNoteText(value: String) {
        noteText = value
    }

    fun updateReminderDate(date: LocalDate?) {
        reminderDate = date
    }

    fun openDatePicker() {
        showDatePicker = true
    }

    fun dismissDatePicker() {
        showDatePicker = false
    }

    fun submit() {
        val amount = parsedAmount ?: return
        val cleanName = personName.trim()
        if (cleanName.isEmpty()) return

        isSaving = true
        errorMessage = null
        val chosenReminder = reminderDate
        scope.launch {
            val result = onSave(cleanName, amount, direction, noteText, chosenReminder)
            isSaving = false
            result
                .onSuccess { onSuccess(chosenReminder) }
                .onFailure { err -> errorMessage = err.message ?: "Could not save entry." }
        }
    }
}

@Composable
fun rememberDueEntryFormState(
    existingItem: DueItem?,
    onSave: suspend (String, Double, DueDirection, String, LocalDate?) -> Result<Unit>,
    onSuccess: (LocalDate?) -> Unit
): DueEntryFormState {
    val scope = rememberCoroutineScope()
    return remember(existingItem) {
        DueEntryFormState(
            existingItem = existingItem,
            scope = scope,
            onSave = onSave,
            onSuccess = onSuccess
        )
    }
}
