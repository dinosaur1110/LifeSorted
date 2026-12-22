package com.lifesorted.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.settings.DataCleanupSelection
import com.lifesorted.app.domain.settings.DataCountsSummary
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import com.lifesorted.app.domain.settings.ThemeMode
import com.lifesorted.app.ui.settings.components.ActiveModulesCard
import com.lifesorted.app.ui.settings.components.AppearanceCard
import com.lifesorted.app.ui.settings.components.DataCleanupCard
import com.lifesorted.app.ui.settings.components.DataCleanupSheet
import com.lifesorted.app.ui.settings.components.RemindersCard
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    remindersEnabled: Boolean,
    modulePrefs: ModulePreferencesModel,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRemindersEnabledChange: (Boolean) -> Unit,
    onToggleBillsModule: (Boolean) -> Unit,
    onToggleDuesModule: (Boolean) -> Unit,
    onToggleDailyModule: (Boolean) -> Unit,
    onLoadDataCounts: suspend () -> DataCountsSummary,
    onExecuteDataCleanup: suspend (DataCleanupSelection) -> Unit,
    onSendTestReminder: () -> Unit,
    onNotificationPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var showCleanupSheet by remember { mutableStateOf(false) }
    var dataCounts by remember { mutableStateOf(DataCountsSummary()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ActiveModulesCard(
                modulePrefs = modulePrefs,
                onToggleBills = onToggleBillsModule,
                onToggleDues = onToggleDuesModule,
                onToggleDaily = onToggleDailyModule
            )
        }

        item {
            AppearanceCard(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange
            )
        }

        item {
            RemindersCard(
                remindersEnabled = remindersEnabled,
                onRemindersEnabledChange = onRemindersEnabledChange,
                onSendTestReminder = onSendTestReminder,
                onPermissionDenied = onNotificationPermissionDenied
            )
        }

        item {
            DataCleanupCard(
                onOpenCleanupSheet = {
                    scope.launch {
                        dataCounts = onLoadDataCounts()
                        showCleanupSheet = true
                    }
                }
            )
        }

        item {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "LifeSorted • v1.4.0\nSupports Daily Deliveries, Class/Session Packs (Skip vs Instructor Off), selective Data Cleanup, and Android AppFunctions (Android MCP) — 100% offline on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (showCleanupSheet) {
        DataCleanupSheet(
            counts = dataCounts,
            onConfirmCleanup = onExecuteDataCleanup,
            onDismiss = { showCleanupSheet = false }
        )
    }
}
