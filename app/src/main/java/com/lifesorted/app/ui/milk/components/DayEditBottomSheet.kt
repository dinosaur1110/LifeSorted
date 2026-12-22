package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.ui.common.DecimalTextField
import com.lifesorted.app.ui.milk.state.rememberDayEditState
import com.lifesorted.app.ui.theme.LocalStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayEditBottomSheet(
    day: MilkDayRecord,
    defaultQuantityKg: Double,
    unitLabel: String,
    onSave: (Double) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val state = rememberDayEditState(day = day, defaultQuantityKg = defaultQuantityKg)
    val statusColors = LocalStatusColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            DayEditHeader(day = day, onReset = onReset)

            Spacer(modifier = Modifier.height(14.dp))

            DayCostPreviewCard(
                ratePerKg = day.ratePerKg,
                previewCost = state.previewCost,
                unitLabel = unitLabel
            )

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedButton(
                onClick = { onSave(0.0) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, statusColors.skippedFg.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = statusColors.skippedFg
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mark as Skipped (0 $unitLabel)",
                    color = statusColors.skippedFg
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Quick adjust ($unitLabel)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            DayQuickAdjustChips(
                unitLabel = unitLabel,
                isPresetSelected = state::isPresetSelected,
                onStepBy = state::stepBy,
                onSelectPreset = state::setPreset
            )

            Spacer(modifier = Modifier.height(16.dp))

            DecimalTextField(
                value = state.qtyText,
                onValueChange = state::onQtyTextChange,
                label = "Custom quantity ($unitLabel)",
                supportingText = "Default daily quantity: ${Formatters.formatQty(defaultQuantityKg)} $unitLabel",
                isError = state.qtyText.isNotEmpty() && !state.isInputValid
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { state.parsedQty?.let(onSave) },
                    enabled = state.isInputValid,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save")
                }
            }
        }
    }
}
