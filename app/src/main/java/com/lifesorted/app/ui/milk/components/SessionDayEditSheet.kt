package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.SessionDayCellStatus
import com.lifesorted.app.domain.milk.model.SessionDayRecord
import com.lifesorted.app.domain.milk.model.SessionOverrideType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDayEditSheet(
    itemName: String,
    day: SessionDayRecord,
    onSelectStatus: (SessionOverrideType) -> Unit,
    onResetToSchedule: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "$itemName • ${Formatters.formatFullDate(day.date)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            val scheduleHint = if (day.isScheduledWeekday) {
                "Scheduled class day (defaults to Attended)"
            } else {
                "Scheduled off-day / rest day (tap Attended for a make-up class)"
            }
            Text(
                text = scheduleHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            SessionStatusOptionCard(
                title = "✓ Attended / Done",
                subtitle = if (day.isScheduledWeekday) {
                    "Class took place as scheduled • Counts +1 toward pack"
                } else {
                    "Make-up / extra class held on off-day • Counts +1 toward pack"
                },
                selected = day.status == SessionDayCellStatus.ATTENDED ||
                    day.preloggedOverride == SessionOverrideType.ATTENDED,
                onClick = { onSelectStatus(SessionOverrideType.ATTENDED) }
            )

            SessionStatusOptionCard(
                title = "Skip — Your Leave (Paid)",
                subtitle = "You skipped class • Still counts +1 toward pack (billable)",
                selected = day.status == SessionDayCellStatus.SKIP_PAID ||
                    day.preloggedOverride == SessionOverrideType.SKIP_PAID,
                onClick = { onSelectStatus(SessionOverrideType.SKIP_PAID) }
            )

            SessionStatusOptionCard(
                title = "Off — Instructor Off (Free)",
                subtitle = "Teacher declared off / holiday • Counts 0 (shifts pack forward)",
                selected = day.status == SessionDayCellStatus.INSTRUCTOR_OFF ||
                    day.preloggedOverride == SessionOverrideType.INSTRUCTOR_OFF,
                onClick = { onSelectStatus(SessionOverrideType.INSTRUCTOR_OFF) }
            )

            if (day.isOverride) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onResetToSchedule) {
                        Text("Reset to schedule default")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SessionStatusOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) scheme.primaryContainer.copy(alpha = 0.55f) else scheme.surfaceVariant.copy(alpha = 0.4f),
        border = if (selected) BorderStroke(1.5.dp, scheme.primary) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}
