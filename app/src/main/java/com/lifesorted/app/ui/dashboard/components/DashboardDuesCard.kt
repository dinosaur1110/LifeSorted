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
import com.lifesorted.app.domain.dues.model.DuesOverviewSummary
import com.lifesorted.app.ui.common.LifeSortedCard
import com.lifesorted.app.ui.theme.LocalStatusColors
import java.math.BigDecimal

/**
 * Outstanding personal balances (liabilities vs receivables).
 * Intentionally kept separate from household expense totals.
 */
@Composable
fun DashboardDuesCard(
    overview: DuesOverviewSummary,
    onOpenDues: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalStatusColors.current
    val net = overview.netBalance
    val netLabel = when {
        net.compareTo(BigDecimal.ZERO) == 0 -> "All square"
        net > BigDecimal.ZERO -> "Net receivable"
        else -> "Net payable"
    }
    val netColor = when {
        net > BigDecimal.ZERO -> statusColors.deliveredFg
        net < BigDecimal.ZERO -> statusColors.modifiedFg
        else -> MaterialTheme.colorScheme.onSurface
    }

    LifeSortedCard(
        onClick = onOpenDues,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Outstanding Balances",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Personal dues • not counted as household expense",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                BalanceCol(
                    label = "You Owe (Liability)",
                    value = Formatters.formatRupees(overview.totalIOwe),
                    color = statusColors.modifiedFg,
                    modifier = Modifier.weight(1f)
                )
                BalanceCol(
                    label = "Owed to You",
                    value = Formatters.formatRupees(overview.totalOwedToMe),
                    color = statusColors.deliveredFg,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = netLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatRupees(net.abs()),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = netColor
                )
            }
        }
    }
}

@Composable
private fun BalanceCol(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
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
            style = MaterialTheme.typography.titleLarge,
            color = color
        )
    }
}
