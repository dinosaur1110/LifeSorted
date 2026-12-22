package com.lifesorted.app.ui.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import com.lifesorted.app.ui.common.LifeSortedCard

@Composable
fun ActiveModulesCard(
    modulePrefs: ModulePreferencesModel,
    onToggleBills: (Boolean) -> Unit,
    onToggleDues: (Boolean) -> Unit,
    onToggleDaily: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LifeSortedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Visible Main Tabs",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Uncheck modules you don't use to keep your home screen minimal. Saved data is never deleted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            ModuleCheckboxRow(
                title = "Expenses & Recurring Bills",
                subtitle = "One-time expenses plus recurring tuition, school fees, utilities",
                checked = modulePrefs.isBillsEnabled,
                onCheckedChange = onToggleBills
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ModuleCheckboxRow(
                title = "Personal Dues (I Owe / Owed to Me)",
                subtitle = "Track liabilities, receivables, and follow-up reminders",
                checked = modulePrefs.isDuesEnabled,
                onCheckedChange = onToggleDues
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ModuleCheckboxRow(
                title = "Daily Essentials",
                subtitle = "Track Milk, Coconut Water, Water Jars, Tiffin, or any custom daily items",
                checked = modulePrefs.isDailyEnabled,
                onCheckedChange = onToggleDaily
            )
        }
    }
}

@Composable
private fun ModuleCheckboxRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
