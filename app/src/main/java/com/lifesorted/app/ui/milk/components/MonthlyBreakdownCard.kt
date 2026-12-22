package com.lifesorted.app.ui.milk.components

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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.MonthlyMilkSummary
import com.lifesorted.app.domain.milk.model.RatePeriodBreakdown
import com.lifesorted.app.ui.common.LifeSortedCard

@Composable
fun MonthlyBreakdownCard(
    summary: MonthlyMilkSummary,
    unitLabel: String,
    onMarkSettled: () -> Unit,
    onUnmarkSettled: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Cycle Breakdown",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (summary.ratePeriods.size > 1) {
                    "Split automatically across ${summary.ratePeriods.size} rate periods"
                } else {
                    "Rate period summary for ${Formatters.formatCycleTitle(summary.cycle)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (summary.ratePeriods.isEmpty()) {
                Text(
                    text = "No active delivery days in this billing period yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    summary.ratePeriods.forEach { period ->
                        RatePeriodRow(period = period, unitLabel = unitLabel)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total (${Formatters.formatQty(summary.totalQuantityKg)} $unitLabel)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Formatters.formatRupees(summary.totalAmount),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            CycleSettlementSection(
                settlement = summary.settlement,
                canMarkSettled = summary.activeDayCount > 0,
                onMarkSettled = onMarkSettled,
                onUnmarkSettled = onUnmarkSettled
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onShareClick,
                enabled = summary.activeDayCount > 0,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Summary")
            }
        }
    }
}

@Composable
private fun RatePeriodRow(period: RatePeriodBreakdown, unitLabel: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = Formatters.formatDateRange(period.startDate, period.endDate),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${Formatters.formatQty(period.totalQuantityKg)} $unitLabel × ${Formatters.formatRupees(period.ratePerKg)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = Formatters.formatRupees(period.totalAmount),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
