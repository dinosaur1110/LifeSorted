package com.lifesorted.app.ui.dues.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueStatusFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuesFilterBar(
    statusFilter: DueStatusFilter,
    directionFilter: DueDirection?,
    pendingCount: Int,
    settledCount: Int,
    onStatusChange: (DueStatusFilter) -> Unit,
    onDirectionChange: (DueDirection?) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusOptions = listOf(
        DueStatusFilter.PENDING to "Pending ($pendingCount)",
        DueStatusFilter.SETTLED to "Settled ($settledCount)"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            statusOptions.forEachIndexed { index, (filter, label) ->
                SegmentedButton(
                    selected = statusFilter == filter,
                    onClick = { onStatusChange(filter) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = statusOptions.size
                    ),
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = directionFilter == null,
                onClick = { onDirectionChange(null) },
                label = { Text("All") }
            )
            FilterChip(
                selected = directionFilter == DueDirection.OWED_TO_ME,
                onClick = { onDirectionChange(DueDirection.OWED_TO_ME) },
                label = { Text("Owed to Me") }
            )
            FilterChip(
                selected = directionFilter == DueDirection.I_OWE,
                onClick = { onDirectionChange(DueDirection.I_OWE) },
                label = { Text("I Owe") }
            )
        }
    }
}
