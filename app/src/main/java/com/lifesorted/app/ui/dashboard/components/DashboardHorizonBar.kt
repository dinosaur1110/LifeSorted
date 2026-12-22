package com.lifesorted.app.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.dashboard.model.DashboardWindow
import com.lifesorted.app.domain.dashboard.util.ExpenseDashboardCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardHorizonBar(
    horizon: DashboardHorizon,
    window: DashboardWindow,
    periodOffset: Int,
    onSelectHorizon: (DashboardHorizon) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onResetPeriod: () -> Unit,
    modifier: Modifier = Modifier
) {
    val horizons = DashboardHorizon.entries

    Column(modifier = modifier.fillMaxWidth()) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            horizons.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = horizon == option,
                    onClick = { onSelectHorizon(option) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = horizons.size
                    ),
                    label = {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousPeriod) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous period",
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = ExpenseDashboardCalculator.formatWindowTitle(window),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (periodOffset != 0) {
                    TextButton(onClick = onResetPeriod) {
                        Text(
                            text = "Back to current period",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            IconButton(onClick = onNextPeriod) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Next period",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
