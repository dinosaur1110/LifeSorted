package com.lifesorted.app.ui.dues.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.ui.common.DecimalTextField
import com.lifesorted.app.ui.common.LifeSortedDatePickerDialog
import com.lifesorted.app.ui.dues.state.rememberDueEntryFormState
import java.time.LocalDate

private val DIRECTION_OPTIONS = listOf(
    DueDirection.OWED_TO_ME to "Owes Me",
    DueDirection.I_OWE to "I Owe"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DueEntryDialog(
    existingItem: DueItem?,
    onSave: suspend (
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?
    ) -> Result<Unit>,
    onSavedWithReminder: (LocalDate?) -> Unit,
    onDismiss: () -> Unit
) {
    val today = LocalDate.now()
    val form = rememberDueEntryFormState(
        existingItem = existingItem,
        onSave = onSave,
        onSuccess = { reminderDate ->
            onSavedWithReminder(reminderDate)
            onDismiss()
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (existingItem == null) "New Due Entry" else "Edit Due Entry",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DIRECTION_OPTIONS.forEachIndexed { index, (dir, label) ->
                        SegmentedButton(
                            selected = form.direction == dir,
                            onClick = { form.updateDirection(dir) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = DIRECTION_OPTIONS.size
                            ),
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = form.personName,
                    onValueChange = form::updatePersonName,
                    label = { Text("Person name") },
                    placeholder = { Text("e.g. Rahul") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                DecimalTextField(
                    value = form.amountText,
                    onValueChange = form::updateAmountText,
                    label = "Amount (₹)",
                    placeholder = "e.g. 1500",
                    maxDecimals = 2
                )

                OutlinedTextField(
                    value = form.noteText,
                    onValueChange = form::updateNoteText,
                    label = { Text("Reason / Note (optional)") },
                    placeholder = { Text("e.g. Dinner split") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (form.direction == DueDirection.OWED_TO_ME) {
                        "Remind me to follow up (optional)"
                    } else {
                        "Remind me to pay back (optional)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tomorrow = today.plusDays(1)
                    val in3Days = today.plusDays(3)
                    val nextWeek = today.plusDays(7)

                    FilterChip(
                        selected = form.reminderDate == tomorrow,
                        onClick = { form.updateReminderDate(tomorrow) },
                        label = { Text("Tomorrow") }
                    )
                    FilterChip(
                        selected = form.reminderDate == in3Days,
                        onClick = { form.updateReminderDate(in3Days) },
                        label = { Text("+3 days") }
                    )
                    FilterChip(
                        selected = form.reminderDate == nextWeek,
                        onClick = { form.updateReminderDate(nextWeek) },
                        label = { Text("+1 week") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = form::openDatePicker,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = form.reminderDate?.let {
                                "Remind on ${Formatters.formatFullDate(it)}"
                            } ?: "Pick reminder date"
                        )
                    }
                    if (form.reminderDate != null) {
                        IconButton(onClick = { form.updateReminderDate(null) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear reminder date"
                            )
                        }
                    }
                }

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
                Text(if (existingItem == null) "Save" else "Update")
            }
        }
    )

    if (form.showDatePicker) {
        LifeSortedDatePickerDialog(
            initialDate = form.reminderDate ?: today.plusDays(1),
            onDateSelected = form::updateReminderDate,
            onDismiss = form::dismissDatePicker
        )
    }
}
