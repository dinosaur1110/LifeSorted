package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.milk.model.SessionDayCellStatus
import com.lifesorted.app.domain.milk.model.SessionDayRecord
import com.lifesorted.app.domain.milk.model.SessionMonthViewSummary
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.util.MilkCalendarGridUtils
import com.lifesorted.app.ui.common.LifeSortedCard

@Composable
fun SessionCalendarGrid(
    monthSummary: SessionMonthViewSummary,
    onDayClick: (SessionDayRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val weeks = remember(monthSummary.month, monthSummary.days) {
        MilkCalendarGridUtils.buildSessionWeeks(monthSummary.days)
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
                                SessionCalendarDayCell(
                                    day = day,
                                    onClick = {
                                        if (day.status != SessionDayCellStatus.BEFORE_START) {
                                            onDayClick(day)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            SessionLegendRow()
        }
    }
}

@Composable
private fun SessionCalendarDayCell(
    day: SessionDayRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDisabled = day.status == SessionDayCellStatus.BEFORE_START

    val bgColor: Color = when (day.status) {
        SessionDayCellStatus.ATTENDED -> scheme.primaryContainer.copy(alpha = 0.65f)
        SessionDayCellStatus.SKIP_PAID -> scheme.tertiaryContainer.copy(alpha = 0.8f)
        SessionDayCellStatus.INSTRUCTOR_OFF -> scheme.surfaceVariant.copy(alpha = 0.85f)
        SessionDayCellStatus.UPCOMING_SCHEDULED -> scheme.surfaceVariant.copy(alpha = 0.3f)
        SessionDayCellStatus.REST_DAY,
        SessionDayCellStatus.UPCOMING_REST,
        SessionDayCellStatus.BEFORE_START -> Color.Transparent
    }

    val textColor: Color = when (day.status) {
        SessionDayCellStatus.ATTENDED -> scheme.onPrimaryContainer
        SessionDayCellStatus.SKIP_PAID -> scheme.onTertiaryContainer
        SessionDayCellStatus.INSTRUCTOR_OFF -> scheme.onSurfaceVariant
        SessionDayCellStatus.BEFORE_START -> scheme.onSurfaceVariant.copy(alpha = 0.35f)
        else -> scheme.onSurface
    }

    val borderStroke = when {
        day.isToday -> BorderStroke(1.5.dp, scheme.primary)
        day.isPackCompletionDay -> BorderStroke(1.5.dp, scheme.tertiary)
        day.preloggedOverride != null -> BorderStroke(1.dp, scheme.outline)
        else -> null
    }

    val badgeLabel = when (day.status) {
        SessionDayCellStatus.ATTENDED -> day.sessionIndexInPack?.let { "#$it" } ?: "✓"
        SessionDayCellStatus.SKIP_PAID -> "Skip"
        SessionDayCellStatus.INSTRUCTOR_OFF -> "Off"
        SessionDayCellStatus.UPCOMING_SCHEDULED -> when (day.preloggedOverride) {
            SessionOverrideType.SKIP_PAID -> "Skip*"
            SessionOverrideType.INSTRUCTOR_OFF -> "Off*"
            SessionOverrideType.ATTENDED -> "✓*"
            else -> "·"
        }
        SessionDayCellStatus.UPCOMING_REST -> {
            if (day.preloggedOverride == SessionOverrideType.ATTENDED) "✓*" else ""
        }
        SessionDayCellStatus.REST_DAY,
        SessionDayCellStatus.BEFORE_START -> ""
    }

    Surface(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(10.dp))
            .then(if (!isDisabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (isDisabled) 0.45f else 1f),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = borderStroke
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = day.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (day.isToday || day.isPackCompletionDay) FontWeight.Bold else FontWeight.Medium,
                    color = textColor
                )
                if (badgeLabel.isNotEmpty()) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionLegendRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(
            color = MaterialTheme.colorScheme.primaryContainer,
            label = "#N Attended (+1)"
        )
        LegendDot(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            label = "Skip • Paid (+1)"
        )
        LegendDot(
            color = MaterialTheme.colorScheme.surfaceVariant,
            label = "Off • Free (0)"
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.size(8.dp),
            shape = CircleShape,
            color = color
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
