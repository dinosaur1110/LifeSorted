package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.SessionPackSummary
import com.lifesorted.app.ui.common.LifeSortedCard

@Composable
fun SessionPackSummaryCard(
    pack: SessionPackSummary,
    totalPacksCount: Int,
    onPreviousPack: () -> Unit,
    onNextPack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (pack.billableCount.toFloat() / pack.packSize.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (totalPacksCount > 1) {
                        IconButton(
                            onClick = onPreviousPack,
                            enabled = pack.packNumber > 1
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous pack")
                        }
                    }
                    Column {
                        Text(
                            text = "Pack #${pack.packNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val spanText = when {
                            pack.completedOnDate != null -> {
                                "Completed ${Formatters.formatDateRange(pack.startDate, pack.completedOnDate)}"
                            }
                            pack.projectedCompletionDate != null -> {
                                "Started ${Formatters.formatDayMonth(pack.startDate)} • Est. end ${Formatters.formatDayMonth(pack.projectedCompletionDate)}"
                            }
                            else -> "Started ${Formatters.formatDayMonth(pack.startDate)}"
                        }
                        Text(
                            text = spanText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (totalPacksCount > 1) {
                        IconButton(
                            onClick = onNextPack,
                            enabled = pack.packNumber < totalPacksCount
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next pack")
                        }
                    }
                }

                val badgeBg = when {
                    pack.isSettled -> MaterialTheme.colorScheme.primaryContainer
                    pack.isComplete -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeFg = when {
                    pack.isSettled -> MaterialTheme.colorScheme.onPrimaryContainer
                    pack.isComplete -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val badgeLabel = when {
                    pack.isSettled -> "Paid ✓"
                    pack.isComplete -> "Fee Due"
                    else -> "${pack.remainingClasses} left"
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "${pack.billableCount} / ${pack.packSize} billable classes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.formatRupees(pack.packFee),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SessionStatPill(
                    label = "Attended",
                    value = "${pack.attendedDates.size}",
                    modifier = Modifier.weight(1f)
                )
                SessionStatPill(
                    label = "Skip (Paid)",
                    value = "${pack.skipPaidDates.size}",
                    modifier = Modifier.weight(1f)
                )
                SessionStatPill(
                    label = "Off (Free)",
                    value = "${pack.instructorOffDates.size}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SessionStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
