package com.lifesorted.app.ui.milk.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask

@Composable
fun DailyItemSelectorBar(
    items: List<MilkConfigModel>,
    selectedItem: MilkConfigModel,
    latestRate: RateEntry?,
    onSelectItem: (Long) -> Unit,
    onAddNewItem: () -> Unit,
    onEditCurrentItem: () -> Unit,
    onOpenRateHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                FilterChip(
                    selected = item.id == selectedItem.id,
                    onClick = { onSelectItem(item.id) },
                    leadingIcon = if (item.isSessionPack) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        null
                    },
                    label = { Text(item.name) }
                )
            }

            AssistChip(
                onClick = onAddNewItem,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = { Text("Add Item") }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedItem.isSessionPack) {
                val feeLabel = latestRate?.let {
                    "Fee (${Formatters.formatRupees(it.ratePerKg)} / ${selectedItem.packSessionCount} classes)"
                } ?: "Set pack fee"

                AssistChip(
                    onClick = onOpenRateHistory,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyRupee,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(feeLabel) }
                )

                AssistChip(
                    onClick = onEditCurrentItem,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("${WeekdayScheduleMask.formatShort(selectedItem.scheduledDaysMask)} • Edit")
                    }
                )
            } else {
                val rateText = latestRate?.let {
                    "${Formatters.formatRupees(it.ratePerKg)}/${selectedItem.unit}"
                } ?: "Set rate"

                AssistChip(
                    onClick = onOpenRateHistory,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyRupee,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Rates ($rateText)") }
                )

                AssistChip(
                    onClick = onEditCurrentItem,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            "${Formatters.formatQty(selectedItem.defaultQuantityKg)} ${selectedItem.unit}/day • Edit"
                        )
                    }
                )
            }
        }
    }
}
