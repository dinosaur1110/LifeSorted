package com.lifesorted.app.ui.dues

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lifesorted.app.R
import com.lifesorted.app.core.notifications.BillingReminderScheduler
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.dues.model.DueStatusFilter
import com.lifesorted.app.ui.common.ShareUtils
import com.lifesorted.app.ui.dues.components.DueEntryDialog
import com.lifesorted.app.ui.dues.components.DueItemCard
import com.lifesorted.app.ui.dues.components.DuesEmptyState
import com.lifesorted.app.ui.dues.components.DuesFilterBar
import com.lifesorted.app.ui.dues.components.DuesSummaryCard
import java.time.LocalDate

@Composable
fun DuesScreen(
    uiState: DuesUiState,
    onStatusFilterChange: (DueStatusFilter) -> Unit,
    onDirectionFilterChange: (DueDirection?) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onOpenEditDialog: (DueItem) -> Unit,
    onDismissEditDialog: () -> Unit,
    onSaveNewDue: suspend (String, Double, DueDirection, String, LocalDate?) -> Result<Unit>,
    onUpdateDue: suspend (Long, String, Double, DueDirection, String, LocalDate?) -> Result<Unit>,
    onMarkSettled: (DueItem) -> Unit,
    onReopenDue: (DueItem) -> Unit,
    onSnoozeDue: (DueItem) -> Unit,
    onDeleteDue: (DueItem) -> Unit,
    onBuildWhatsAppMessage: (DueItem) -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = LocalDate.now()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DuesSummaryCard(overview = uiState.overview)
            }

            item {
                DuesFilterBar(
                    statusFilter = uiState.statusFilter,
                    directionFilter = uiState.directionFilter,
                    pendingCount = uiState.overview.pendingCount,
                    settledCount = uiState.overview.settledCount,
                    onStatusChange = onStatusFilterChange,
                    onDirectionChange = onDirectionFilterChange
                )
            }

            if (uiState.visibleItems.isEmpty()) {
                item {
                    DuesEmptyState(statusFilter = uiState.statusFilter)
                }
            } else {
                items(
                    items = uiState.visibleItems,
                    key = { it.id }
                ) { item ->
                    DueItemCard(
                        item = item,
                        today = today,
                        onShareReminder = {
                            val msg = onBuildWhatsAppMessage(item)
                            ShareUtils.sharePlainText(
                                context = context,
                                text = msg,
                                chooserTitle = context.getString(R.string.share_due_chooser_title)
                            )
                        },
                        onSnooze = { onSnoozeDue(item) },
                        onMarkSettled = { onMarkSettled(item) },
                        onReopen = { onReopenDue(item) },
                        onEdit = { onOpenEditDialog(item) },
                        onDelete = { onDeleteDue(item) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }

        ExtendedFloatingActionButton(
            onClick = onOpenAddDialog,
            icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Add Entry") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (uiState.showAddDialog) {
        DueEntryDialog(
            existingItem = null,
            onSave = onSaveNewDue,
            onSavedWithReminder = { reminderDate ->
                if (reminderDate != null && !reminderDate.isAfter(today)) {
                    BillingReminderScheduler.triggerImmediateCheck(context)
                }
            },
            onDismiss = onDismissAddDialog
        )
    }

    uiState.editingItem?.let { item ->
        DueEntryDialog(
            existingItem = item,
            onSave = { name, amount, dir, note, reminder ->
                onUpdateDue(item.id, name, amount, dir, note, reminder)
            },
            onSavedWithReminder = { reminderDate ->
                if (reminderDate != null && !reminderDate.isAfter(today)) {
                    BillingReminderScheduler.triggerImmediateCheck(context)
                }
            },
            onDismiss = onDismissEditDialog
        )
    }
}
