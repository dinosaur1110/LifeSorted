package com.lifesorted.app.ui.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.settings.DataCleanupSelection
import com.lifesorted.app.domain.settings.DataCountsSummary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataCleanupSheet(
    counts: DataCountsSummary,
    onConfirmCleanup: suspend (DataCleanupSelection) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selection by remember { mutableStateOf(DataCleanupSelection()) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isRunning) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Clean Selected Data",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Pick only what you want to remove, or select everything for a complete fresh start.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { selection = DataCleanupSelection.selectAll() },
                    label = { Text("Select All (Reset All)") }
                )
                if (selection.hasAnySelected) {
                    AssistChip(
                        onClick = { selection = DataCleanupSelection() },
                        label = { Text("Clear Selection") }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SectionHeader("Expenses & Bills")
            CleanupCheckboxRow(
                checked = selection.clearOneTimeExpenses,
                title = "One-Time Expenses (${counts.oneTimeExpensesCount})",
                subtitle = "Removes ad-hoc one-time expenses; keeps Recurring Bills",
                onToggle = { selection = selection.copy(clearOneTimeExpenses = it) }
            )
            CleanupCheckboxRow(
                checked = selection.clearRecurringBills,
                title = "Recurring Bills (${counts.recurringBillsCount})",
                subtitle = "Removes repeating household bills and their payment history",
                onToggle = { selection = selection.copy(clearRecurringBills = it) }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SectionHeader("Personal Dues (Owed to Me & I Owe)")
            CleanupCheckboxRow(
                checked = selection.clearSettledDuesOnly || selection.clearAllDues,
                enabled = !selection.clearAllDues,
                title = "Settled Dues Only (${counts.settledDuesCount})",
                subtitle = "Clears completed dues while keeping active pending balances",
                onToggle = { selection = selection.copy(clearSettledDuesOnly = it) }
            )
            CleanupCheckboxRow(
                checked = selection.clearAllDues,
                title = "All Personal Dues (${counts.totalDuesCount} total • ${counts.pendingDuesCount} pending)",
                subtitle = "Clears all pending and settled I Owe / Owed to Me entries",
                onToggle = {
                    selection = selection.copy(
                        clearAllDues = it,
                        clearSettledDuesOnly = if (it) true else selection.clearSettledDuesOnly
                    )
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SectionHeader("Daily Essentials & Class Packs")
            CleanupCheckboxRow(
                checked = selection.clearDailyLogsOnly || selection.resetAllDailyTrackers,
                enabled = !selection.resetAllDailyTrackers,
                title = "Calendar Logs & Settlements Only (${counts.dailyLogsAndSettlementsCount})",
                subtitle = "Clears daily skips/quantities/class overrides; keeps your items & rates",
                onToggle = { selection = selection.copy(clearDailyLogsOnly = it) }
            )
            CleanupCheckboxRow(
                checked = selection.resetAllDailyTrackers,
                title = "Reset All Daily & Class Trackers (${counts.dailyItemsCount} items)",
                subtitle = "Deletes all custom daily/class items, rates, and logs back to fresh default",
                onToggle = {
                    selection = selection.copy(
                        resetAllDailyTrackers = it,
                        clearDailyLogsOnly = if (it) true else selection.clearDailyLogsOnly
                    )
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { showConfirmDialog = true },
                    enabled = selection.hasAnySelected && !isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(if (selection.isFullReset) "Reset All Data" else "Clean Selected")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isRunning) showConfirmDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = if (selection.isFullReset) "Reset Everything?" else "Confirm Data Cleanup",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "This will permanently remove:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    selection.selectedDescriptions().forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Unselected data will remain untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    enabled = !isRunning
                ) {
                    Text("Go Back")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isRunning = true
                        scope.launch {
                            onConfirmCleanup(selection)
                            isRunning = false
                            showConfirmDialog = false
                            onDismiss()
                        }
                    },
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Yes, Clean Now")
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun CleanupCheckboxRow(
    checked: Boolean,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (enabled) Modifier.clickable { onToggle(!checked) } else Modifier)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onToggle
        )
        Column(modifier = Modifier.padding(start = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
