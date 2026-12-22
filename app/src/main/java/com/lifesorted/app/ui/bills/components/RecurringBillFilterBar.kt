package com.lifesorted.app.ui.bills.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lifesorted.app.ui.bills.BillsListTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringBillFilterBar(
    selectedTab: BillsListTab,
    recurringCount: Int,
    oneTimeCount: Int,
    inactiveCount: Int,
    onSelectTab: (BillsListTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = buildList {
        add(BillsListTab.RECURRING to "Recurring ($recurringCount)")
        add(BillsListTab.ONE_TIME to "One-Time ($oneTimeCount)")
        if (inactiveCount > 0 || selectedTab == BillsListTab.INACTIVE) {
            add(BillsListTab.INACTIVE to "Paused ($inactiveCount)")
        }
    }

    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        tabs.forEachIndexed { index, (tab, label) ->
            SegmentedButton(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = tabs.size
                ),
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            )
        }
    }
}
