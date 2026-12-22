package com.lifesorted.app.ui.bills.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.ui.bills.state.rememberRecurringBillFormState
import com.lifesorted.app.ui.common.DateFieldButton
import com.lifesorted.app.ui.common.DecimalTextField
import com.lifesorted.app.ui.common.LifeSortedDatePickerDialog
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecurringBillEntryDialog(
    existingExpense: RecurringExpense?,
    defaultOneTime: Boolean = false,
    onSave: suspend (
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String,
        markPaidImmediately: Boolean
    ) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val form = rememberRecurringBillFormState(
        existing = existingExpense,
        defaultOneTime = defaultOneTime,
        onSave = onSave,
        onSuccess = onDismiss
    )

    val modeOptions = listOf(false to "Recurring", true to "One-Time")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = when {
                    existingExpense != null -> "Edit Expense"
                    form.isOneTimeMode -> "Add One-Time Expense"
                    else -> "Add Recurring Bill"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modeOptions.forEachIndexed { index, (oneTime, label) ->
                        SegmentedButton(
                            selected = form.isOneTimeMode == oneTime,
                            onClick = { form.setMode(oneTime) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = modeOptions.size
                            ),
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Quick presets (or choose Other)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val orderedCategories = if (form.isOneTimeMode) {
                    ExpenseCategory.entries.sortedByDescending { it.suggestedForOneTime }
                } else {
                    ExpenseCategory.entries
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    orderedCategories.forEach { cat ->
                        FilterChip(
                            selected = form.category == cat,
                            onClick = { form.selectCategory(cat) },
                            label = { Text(cat.defaultLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = form.title,
                    onValueChange = form::updateTitle,
                    label = {
                        Text(
                            if (form.category == ExpenseCategory.OTHER) {
                                "Custom expense name"
                            } else {
                                "Name"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            if (form.isOneTimeMode) "e.g. AC Service / Doctor Visit"
                            else "e.g. Skating Coaching / Wi-Fi"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                DecimalTextField(
                    value = form.amountText,
                    onValueChange = form::updateAmountText,
                    label = if (form.isOneTimeMode) "Amount (₹)" else "Amount per cycle (₹)",
                    placeholder = "e.g. 1800",
                    maxDecimals = 2
                )

                if (!form.isOneTimeMode) {
                    Text(
                        text = "Frequency",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecurrenceFrequency.recurringEntries.forEach { freq ->
                            FilterChip(
                                selected = form.recurringFrequency == freq,
                                onClick = { form.selectRecurringFrequency(freq) },
                                label = { Text(freq.label) }
                            )
                        }
                    }
                }

                DateFieldButton(
                    label = if (form.isOneTimeMode) "Date" else "First due date",
                    date = form.startDate,
                    onClick = form::openDatePicker
                )

                if (existingExpense == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                form.updateMarkPaidImmediately(!form.markPaidImmediately)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = form.markPaidImmediately,
                            onCheckedChange = form::updateMarkPaidImmediately
                        )
                        Text(
                            text = "Already paid",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedTextField(
                    value = form.noteText,
                    onValueChange = form::updateNoteText,
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. Paid via UPI") },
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
                Text(if (existingExpense == null) "Add" else "Save")
            }
        }
    )

    if (form.showDatePicker) {
        LifeSortedDatePickerDialog(
            initialDate = form.startDate,
            onDateSelected = form::updateStartDate,
            onDismiss = form::dismissDatePicker
        )
    }
}
