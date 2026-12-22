package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifesorted.app.domain.milk.model.DayDeliveryStatus
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.ui.milk.state.resolveCalendarDayVisuals
import com.lifesorted.app.ui.theme.LocalStatusColors

private val DayCellShape = RoundedCornerShape(12.dp)

@Composable
fun CalendarDayCell(
    day: MilkDayRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalStatusColors.current
    val visuals = resolveCalendarDayVisuals(day, statusColors)

    val dateColor = when {
        visuals.useDisabledDateColor -> statusColors.disabledFg
        visuals.useMutedDateColor -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    val borderModifier = when {
        day.isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, DayCellShape)
        day.status == DayDeliveryStatus.UPCOMING -> {
            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, DayCellShape)
        }
        else -> Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(DayCellShape)
            .background(visuals.backgroundColor)
            .then(borderModifier)
            .alpha(visuals.cellAlpha)
            .clickable(enabled = visuals.isEnabled, onClick = onClick)
            .padding(3.dp)
    ) {
        if (day.isRateChangeDate) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(statusColors.rateChangeDot)
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (visuals.monthTagLabel.isNotEmpty()) {
                Text(
                    text = visuals.monthTagLabel.uppercase(),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            Text(
                text = visuals.dateLabel,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                ),
                color = dateColor
            )
            if (visuals.quantityLabel.isNotEmpty()) {
                Text(
                    text = visuals.quantityLabel,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (visuals.isQuantityEmphasized) FontWeight.SemiBold else FontWeight.Medium,
                    color = visuals.quantityColor,
                    maxLines = 1
                )
            }
        }
    }
}
