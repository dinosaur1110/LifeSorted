package com.lifesorted.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.ui.settings.components.RateHistoryItemRow
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RateHistorySheet(
    rates: List<RateEntry>,
    itemName: String,
    unitLabel: String,
    onAddRate: suspend (effectiveFrom: LocalDate, ratePerKg: Double, note: String) -> Result<Unit>,
    onUpdateRate: suspend (id: Long, effectiveFrom: LocalDate, ratePerKg: Double, note: String) -> Result<Unit>,
    onDeleteRate: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<RateEntry?>(null) }

    val sortedDescending = remember(rates) { rates.sortedByDescending { it.effectiveFrom } }
    val canDelete = rates.size > 1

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
            Text(
                text = "$itemName Rate History",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Past dates always retain the rate active on that date.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sortedDescending.forEach { entry ->
                    RateHistoryItemRow(
                        entry = entry,
                        unitLabel = unitLabel,
                        canDelete = canDelete,
                        onEdit = { editingEntry = entry },
                        onDelete = { onDeleteRate(entry.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Rate Change")
            }
        }
    }

    if (showAddDialog) {
        RateEntryDialog(
            existingEntry = null,
            unitLabel = unitLabel,
            onSave = onAddRate,
            onDismiss = { showAddDialog = false }
        )
    }

    editingEntry?.let { entry ->
        RateEntryDialog(
            existingEntry = entry,
            unitLabel = unitLabel,
            onSave = { effectiveFrom, ratePerKg, note ->
                onUpdateRate(entry.id, effectiveFrom, ratePerKg, note)
            },
            onDismiss = { editingEntry = null }
        )
    }
}
