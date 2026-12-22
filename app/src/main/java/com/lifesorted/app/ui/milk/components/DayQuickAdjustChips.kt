package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters

private val QUICK_PRESETS_KG = listOf(1.0, 1.5, 2.0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayQuickAdjustChips(
    unitLabel: String,
    isPresetSelected: (Double) -> Boolean,
    onStepBy: (Double) -> Unit,
    onSelectPreset: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = false,
            onClick = { onStepBy(-0.5) },
            label = { Text("−0.5") }
        )
        FilterChip(
            selected = false,
            onClick = { onStepBy(0.5) },
            label = { Text("+0.5") }
        )
        QUICK_PRESETS_KG.forEach { preset ->
            FilterChip(
                selected = isPresetSelected(preset),
                onClick = { onSelectPreset(preset) },
                label = { Text("${Formatters.formatQty(preset)} $unitLabel") }
            )
        }
    }
}
