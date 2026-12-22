package com.lifesorted.app.ui.bills.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifesorted.app.ui.bills.BillsListTab
import com.lifesorted.app.ui.common.LifeSortedCard

@Composable
fun RecurringBillsEmptyState(
    selectedTab: BillsListTab,
    modifier: Modifier = Modifier
) {
    val (heading, body) = when (selectedTab) {
        BillsListTab.RECURRING -> {
            "No recurring bills added yet" to
                "Add tuition, school fees, skating, maintenance, Wi-Fi, or any custom recurring expense. Pause or stop them anytime without losing history."
        }
        BillsListTab.ONE_TIME -> {
            "No one-time expenses logged yet" to
                "Log repairs, medical visits, household shopping, travel, or any single expense so your Dashboard reflects total spending."
        }
        BillsListTab.INACTIVE -> {
            "No paused or stopped bills" to
                "Paused or stopped recurring bills stay archived here and can be resumed anytime."
        }
    }

    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
