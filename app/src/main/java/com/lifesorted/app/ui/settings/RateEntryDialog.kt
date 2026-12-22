package com.lifesorted.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.ui.common.DateFieldButton
import com.lifesorted.app.ui.common.DecimalTextField
import com.lifesorted.app.ui.common.LifeSortedDatePickerDialog
import com.lifesorted.app.ui.settings.state.rememberRateEntryFormState
import java.time.LocalDate

@Composable
fun RateEntryDialog(
    existingEntry: RateEntry?,
    unitLabel: String,
    defaultEffectiveDate: LocalDate = LocalDate.now(),
    onSave: suspend (effectiveFrom: LocalDate, ratePerKg: Double, note: String) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val form = rememberRateEntryFormState(
        existingEntry = existingEntry,
        defaultEffectiveDate = defaultEffectiveDate,
        onSave = onSave,
        onSuccess = onDismiss
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (existingEntry == null) "Add Rate Change" else "Edit Rate Entry",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Applies strictly from the effective date onward. Earlier dates keep their previous rate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                DateFieldButton(
                    label = "Effective from",
                    date = form.effectiveDate,
                    onClick = form::openDatePicker
                )

                DecimalTextField(
                    value = form.rateText,
                    onValueChange = form::updateRateText,
                    label = "Rate per $unitLabel (₹)",
                    placeholder = "e.g. 74",
                    maxDecimals = 2
                )

                OutlinedTextField(
                    value = form.noteText,
                    onValueChange = form::updateNoteText,
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. Summer price update") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                form.errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !form.isSaving) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = form::submit,
                enabled = form.canSubmit,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (existingEntry == null) "Add" else "Save")
            }
        }
    )

    if (form.showDatePicker) {
        LifeSortedDatePickerDialog(
            initialDate = form.effectiveDate,
            onDateSelected = form::updateEffectiveDate,
            onDismiss = form::dismissDatePicker
        )
    }
}
