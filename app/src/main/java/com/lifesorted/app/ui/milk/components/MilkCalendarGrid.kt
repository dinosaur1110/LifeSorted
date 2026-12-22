package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.domain.milk.model.MonthlyMilkSummary
import com.lifesorted.app.domain.milk.util.MilkCalendarGridUtils
import com.lifesorted.app.ui.common.LifeSortedCard

@Composable
fun MilkCalendarGrid(
    summary: MonthlyMilkSummary,
    onDayClick: (MilkDayRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val weeks = remember(summary.cycle, summary.days) {
        MilkCalendarGridUtils.buildCycleWeeks(summary.days)
    }

    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                MilkCalendarGridUtils.WEEKDAY_LABELS.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            if (day == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.92f)
                                )
                            } else {
                                CalendarDayCell(
                                    day = day,
                                    onClick = { onDayClick(day) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            CalendarLegendRow()
        }
    }
}
