package com.lifesorted.app.ui.bills.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.bills.model.RecurringExpenseOverviewItem
import com.lifesorted.app.domain.bills.model.RecurringStatus
import com.lifesorted.app.ui.common.LifeSortedCard
import com.lifesorted.app.ui.theme.LocalStatusColors

@Composable
fun RecurringBillItemCard(
    item: RecurringExpenseOverviewItem,
    onMarkPaid: () -> Unit,
    onUndoPaid: () -> Unit,
    onEdit: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalStatusColors.current
    val expense = item.expense
    var menuExpanded by remember { mutableStateOf(false) }

    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = expense.category.defaultLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        if (expense.status != RecurringStatus.ACTIVE) {
                            Spacer(modifier = Modifier.width(6.dp))
                            val isPaused = expense.status == RecurringStatus.PAUSED
                            Text(
                                text = expense.status.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isPaused) statusColors.modifiedFg else statusColors.skippedFg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isPaused) statusColors.modifiedBg else statusColors.skippedBg)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (expense.note.isNotBlank()) {
                        Text(
                            text = expense.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.formatRupees(expense.amount),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = expense.frequency.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            if (!expense.isOneTime) {
                                if (expense.status == RecurringStatus.ACTIVE) {
                                    DropdownMenuItem(
                                        text = { Text("Pause recurring") },
                                        onClick = {
                                            menuExpanded = false
                                            onPause()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Stop recurring") },
                                        onClick = {
                                            menuExpanded = false
                                            onStop()
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("Resume recurring") },
                                        onClick = {
                                            menuExpanded = false
                                            onResume()
                                        }
                                    )
                                }
                            }
                            DropdownMenuItem(
                                text = { Text("Delete") },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            when {
                expense.status != RecurringStatus.ACTIVE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusSince = expense.pausedFromDate ?: expense.stoppedOnDate
                        Text(
                            text = if (statusSince != null) {
                                "${expense.status.label} since ${Formatters.formatFullDate(statusSince)}"
                            } else {
                                expense.status.label
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onResume,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Resume")
                        }
                    }
                }

                item.isCurrentCyclePaid && item.currentOrNextDueDate != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (expense.isOneTime) {
                                "Paid • ${Formatters.formatFullDate(item.currentOrNextDueDate)} ✓"
                            } else {
                                "Paid for ${Formatters.formatFullDate(item.currentOrNextDueDate)} ✓"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = statusColors.deliveredFg
                        )
                        TextButton(onClick = onUndoPaid) {
                            Text("Undo")
                        }
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.currentOrNextDueDate?.let {
                                "Due ${Formatters.formatFullDate(it)}"
                            } ?: "Scheduled",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (item.isDueSoonOrOverdue) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (item.isDueSoonOrOverdue) {
                                statusColors.modifiedFg
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (item.currentOrNextDueDate != null) {
                            FilledTonalButton(
                                onClick = onMarkPaid,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = statusColors.deliveredBg,
                                    contentColor = statusColors.deliveredFg
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mark Paid")
                            }
                        }
                    }
                }
            }
        }
    }
}
