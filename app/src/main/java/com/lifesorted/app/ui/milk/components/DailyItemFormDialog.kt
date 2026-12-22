package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import com.lifesorted.app.ui.common.BillingCycleDayDialog
import com.lifesorted.app.ui.common.CycleDayFieldButton
import com.lifesorted.app.ui.common.DateFieldButton
import com.lifesorted.app.ui.common.DecimalTextField
import com.lifesorted.app.ui.common.LifeSortedDatePickerDialog
import com.lifesorted.app.ui.milk.state.DailyItemFormSubmission
import com.lifesorted.app.ui.milk.state.rememberDailyItemFormState
import java.time.DayOfWeek

private val QUANTITY_PRESETS = listOf(
    "Milk" to "kg",
    "Coconut Water" to "pc",
    "Water Jars" to "jar",
    "Tiffin" to "meal",
    "Flowers" to "pkt",
    "Newspaper" to "copy"
)

private val SESSION_PACK_PRESETS = listOf(
    "Tuition" to WeekdayScheduleMask.MWF,
    "Skating" to WeekdayScheduleMask.TTS,
    "Music" to WeekdayScheduleMask.MWF,
    "Swimming" to WeekdayScheduleMask.MON_TO_SAT,
    "Dance" to WeekdayScheduleMask.TTS,
    "Yoga" to WeekdayScheduleMask.MON_TO_SAT
)

private val WEEKDAY_CHIPS = listOf(
    DayOfWeek.MONDAY to "Mon",
    DayOfWeek.TUESDAY to "Tue",
    DayOfWeek.WEDNESDAY to "Wed",
    DayOfWeek.THURSDAY to "Thu",
    DayOfWeek.FRIDAY to "Fri",
    DayOfWeek.SATURDAY to "Sat",
    DayOfWeek.SUNDAY to "Sun"
)

private val PACK_SIZE_PRESETS = listOf(8, 12, 16, 20, 24)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyItemFormDialog(
    title: String,
    existingItem: MilkConfigModel?,
    initialRateValue: Double?,
    canDelete: Boolean = false,
    dismissLabel: String = "Cancel",
    confirmLabel: String = if (existingItem != null && existingItem.isSetupComplete) "Save" else "Start Tracking",
    onSave: suspend (DailyItemFormSubmission) -> Result<Unit>,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val form = rememberDailyItemFormState(
        existingItem = existingItem,
        initialRateValue = initialRateValue,
        onSave = onSave,
        onSuccess = onDismiss
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!form.isEditing) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        DailyTrackingMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = form.trackingMode == mode,
                                onClick = { form.updateTrackingMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = DailyTrackingMode.entries.size
                                ),
                                label = { Text(mode.label, maxLines = 1) }
                            )
                        }
                    }
                }

                if (form.isSessionPack) {
                    Text(
                        text = "Class / activity presets (or enter any custom name)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SESSION_PACK_PRESETS.forEach { (presetName, mask) ->
                            FilterChip(
                                selected = form.name.equals(presetName, ignoreCase = true),
                                onClick = { form.selectSessionPreset(presetName, mask) },
                                label = { Text(presetName) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = form.name,
                        onValueChange = form::updateName,
                        label = { Text("Class / activity name") },
                        placeholder = { Text("e.g. Tuition or Skating") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    DateFieldButton(
                        label = "Start date",
                        date = form.startDate,
                        onClick = form::openDatePicker
                    )

                    Text(
                        text = "Class schedule days (Sunday off by default)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = form.scheduledDaysMask == WeekdayScheduleMask.MWF,
                            onClick = { form.setSchedulePreset(WeekdayScheduleMask.MWF) },
                            label = { Text("Mon·Wed·Fri") }
                        )
                        FilterChip(
                            selected = form.scheduledDaysMask == WeekdayScheduleMask.TTS,
                            onClick = { form.setSchedulePreset(WeekdayScheduleMask.TTS) },
                            label = { Text("Tue·Thu·Sat") }
                        )
                        FilterChip(
                            selected = form.scheduledDaysMask == WeekdayScheduleMask.MON_TO_SAT,
                            onClick = { form.setSchedulePreset(WeekdayScheduleMask.MON_TO_SAT) },
                            label = { Text("Mon–Sat") }
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WEEKDAY_CHIPS.forEach { (dow, shortLabel) ->
                            FilterChip(
                                selected = WeekdayScheduleMask.isScheduled(form.scheduledDaysMask, dow),
                                onClick = { form.toggleScheduledWeekday(dow) },
                                label = { Text(shortLabel) }
                            )
                        }
                    }

                    Text(
                        text = "Classes per billing pack (e.g. 12 classes = 1 month fee)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PACK_SIZE_PRESETS.forEach { count ->
                            FilterChip(
                                selected = form.packSizeText == count.toString(),
                                onClick = { form.updatePackSizeText(count.toString()) },
                                label = { Text("$count classes") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = form.packSizeText,
                        onValueChange = form::updatePackSizeText,
                        label = { Text("Classes in 1 pack") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!form.isEditing) {
                        DecimalTextField(
                            value = form.rateText,
                            onValueChange = form::updateRateText,
                            label = "Fee per ${form.packSizeText.ifBlank { "12" }}-class pack (₹)",
                            maxDecimals = 2
                        )
                    }
                } else {
                    Text(
                        text = "Pick a preset or type any custom item & unit",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QUANTITY_PRESETS.forEach { (presetName, presetUnit) ->
                            FilterChip(
                                selected = form.name.equals(presetName, ignoreCase = true),
                                onClick = { form.selectQuantityPreset(presetName, presetUnit) },
                                label = { Text(presetName) }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = form.name,
                            onValueChange = form::updateName,
                            label = { Text("Custom item name") },
                            placeholder = { Text("e.g. Coconut Water") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.6f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = form.unit,
                            onValueChange = form::updateUnit,
                            label = { Text("Unit") },
                            placeholder = { Text("kg / pc") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModulePreferencesModel.UNIT_PRESETS.forEach { unitPreset ->
                            FilterChip(
                                selected = form.unit == unitPreset,
                                onClick = { form.updateUnit(unitPreset) },
                                label = { Text(unitPreset) }
                            )
                        }
                    }

                    DateFieldButton(
                        label = "Start date",
                        date = form.startDate,
                        onClick = form::openDatePicker
                    )

                    CycleDayFieldButton(
                        cycleStartDay = form.billingCycleDay,
                        onClick = form::openCyclePicker
                    )

                    DecimalTextField(
                        value = form.qtyText,
                        onValueChange = form::updateQtyText,
                        label = "Default daily quantity (${form.unit.ifBlank { "unit" }})",
                        maxDecimals = 3
                    )

                    if (!form.isEditing) {
                        DecimalTextField(
                            value = form.rateText,
                            onValueChange = form::updateRateText,
                            label = "Initial rate (₹ / ${form.unit.ifBlank { "unit" }})",
                            maxDecimals = 2
                        )
                    }
                }

                if (canDelete && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete()
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = "Delete ${existingItem?.name ?: "this item"}",
                            color = MaterialTheme.colorScheme.error
                        )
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
                Text(dismissLabel)
            }
        },
        confirmButton = {
            Button(
                onClick = form::submit,
                enabled = form.canSubmit,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(confirmLabel)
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

    if (form.showCyclePicker) {
        BillingCycleDayDialog(
            initialCycleDay = form.billingCycleDay,
            suggestedStartDay = form.startDate.dayOfMonth,
            onSelect = form::updateBillingCycleDay,
            onDismiss = form::dismissCyclePicker
        )
    }
}
