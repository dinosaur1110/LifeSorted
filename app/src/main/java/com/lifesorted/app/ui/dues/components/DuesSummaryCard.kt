package com.lifesorted.app.ui.dues.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.dues.model.DuesOverviewSummary
import com.lifesorted.app.ui.common.LifeSortedCard
import com.lifesorted.app.ui.theme.LocalStatusColors
import java.math.BigDecimal

@Composable
fun DuesSummaryCard(
    overview: DuesOverviewSummary,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalStatusColors.current
    val netIsPositive = overview.netBalance >= BigDecimal.ZERO
    val netAbs = overview.netBalance.abs()
    val netPrefix = when {
        overview.netBalance.compareTo(BigDecimal.ZERO) == 0 -> ""
        netIsPositive -> "+"
        else -> "−"
    }

    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Owed to You",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatRupees(overview.totalOwedToMe),
                        style = MaterialTheme.typography.headlineMedium,
                        color = statusColors.deliveredFg
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "You Owe",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatRupees(overview.totalIOwe),
                        style = MaterialTheme.typography.headlineMedium,
                        color = statusColors.modifiedFg
                    )
                }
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
                    text = "Net: $netPrefix${Formatters.formatRupees(netAbs)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (overview.dueOrOverdueCount > 0) {
                    Text(
                        text = "${overview.dueOrOverdueCount} reminder due",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColors.modifiedFg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(statusColors.modifiedBg)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                } else {
                    Text(
                        text = "${overview.pendingCount} pending",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
