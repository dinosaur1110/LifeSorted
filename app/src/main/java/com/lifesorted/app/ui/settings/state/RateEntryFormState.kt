package com.lifesorted.app.ui.settings.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.lifesorted.app.core.util.DecimalInputUtils
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.RateEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * State holder (Compose equivalent of a React custom hook) encapsulating validation,
 * coroutine submission, and error handling for adding/editing a rate entry.
 */
@Stable
class RateEntryFormState(
    existingEntry: RateEntry?,
    defaultEffectiveDate: LocalDate,
    private val scope: CoroutineScope,
    private val onSave: suspend (LocalDate, Double, String) -> Result<Unit>,
    private val onSuccess: () -> Unit
) {
    var effectiveDate by mutableStateOf(existingEntry?.effectiveFrom ?: defaultEffectiveDate)
        private set

    var rateText by mutableStateOf(existingEntry?.let { Formatters.formatQty(it.ratePerKg) } ?: "")
        private set

    var noteText by mutableStateOf(existingEntry?.note ?: "")
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var showDatePicker by mutableStateOf(false)
        private set

    val parsedRate: Double?
        get() = DecimalInputUtils.parsePositive(rateText)

    val canSubmit: Boolean
        get() = parsedRate != null && !isSaving

    fun openDatePicker() {
        showDatePicker = true
    }

    fun dismissDatePicker() {
        showDatePicker = false
    }

    fun updateEffectiveDate(date: LocalDate) {
        effectiveDate = date
        errorMessage = null
    }

    fun updateRateText(raw: String) {
        rateText = raw
        errorMessage = null
    }

    fun updateNoteText(raw: String) {
        noteText = raw
    }

    fun submit() {
        val rate = parsedRate ?: return
        isSaving = true
        errorMessage = null
        scope.launch {
            val result = onSave(effectiveDate, rate, noteText)
            isSaving = false
            result
                .onSuccess { onSuccess() }
                .onFailure { err -> errorMessage = err.message ?: "Could not save rate." }
        }
    }
}

@Composable
fun rememberRateEntryFormState(
    existingEntry: RateEntry?,
    defaultEffectiveDate: LocalDate,
    onSave: suspend (LocalDate, Double, String) -> Result<Unit>,
    onSuccess: () -> Unit
): RateEntryFormState {
    val scope = rememberCoroutineScope()
    return remember(existingEntry, defaultEffectiveDate) {
        RateEntryFormState(
            existingEntry = existingEntry,
            defaultEffectiveDate = defaultEffectiveDate,
            scope = scope,
            onSave = onSave,
            onSuccess = onSuccess
        )
    }
}
