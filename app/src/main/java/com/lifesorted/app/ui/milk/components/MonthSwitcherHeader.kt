package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.BillingCycle
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.core.util.Formatters

@Composable
fun MonthSwitcherHeader(
    cycle: BillingCycle,
    isCurrentCycle: Boolean,
    onPreviousCycle: () -> Unit,
    onNextCycle: () -> Unit,
    onJumpToCurrentCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPreviousCycle) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous billing period",
                modifier = Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = Formatters.formatCycleTitle(cycle),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!cycle.isStandardMonth) {
                Text(
                    text = "Cycle: ${BillingCycleUtils.describeCycleRule(cycle.cycleStartDay)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isCurrentCycle) {
                TextButton(
                    onClick = onJumpToCurrentCycle,
                    modifier = Modifier.padding(top = 0.dp)
                ) {
                    Text(
                        text = if (cycle.isStandardMonth) {
                            "Back to current month"
                        } else {
                            "Back to current cycle"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        IconButton(onClick = onNextCycle) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Next billing period",
                modifier = Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
