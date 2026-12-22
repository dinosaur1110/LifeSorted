package com.lifesorted.app.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.dashboard.model.ExpenseDashboardSummary
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import com.lifesorted.app.ui.common.LifeSortedCard
import com.lifesorted.app.ui.theme.LocalStatusColors

@Composable
fun DashboardHeroCard(
    summary: ExpenseDashboardSummary,
    modulePrefs: ModulePreferencesModel,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalStatusColors.current

    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "${summary.window.horizon.label} Household Expense",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = Formatters.formatRupees(summary.totalExpense),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (summary.window.horizon != DashboardHorizon.MONTHLY) {
                    Text(
                        text = "~${Formatters.formatRupees(summary.monthlyAverage)} / mo",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            if (modulePrefs.isBillsEnabled || modulePrefs.isDailyEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (modulePrefs.isBillsEnabled) {
                        MetricCol(
                            label = "Recurring",
                            value = Formatters.formatRupees(summary.recurringBillsTotal),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCol(
                            label = "One-Time",
                            value = Formatters.formatRupees(summary.oneTimeExpensesTotal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (modulePrefs.isDailyEnabled) {
                        MetricCol(
                            label = "Daily Essentials",
                            value = Formatters.formatRupees(summary.milkTotal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol(
                    label = "Paid / Settled",
                    value = Formatters.formatRupees(summary.paidTotal),
                    valueColor = statusColors.deliveredFg,
                    modifier = Modifier.weight(1f)
                )
                MetricCol(
                    label = "Pending",
                    value = Formatters.formatRupees(summary.pendingTotal),
                    valueColor = statusColors.modifiedFg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricCol(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}
