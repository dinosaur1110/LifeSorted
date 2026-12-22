package com.lifesorted.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesorted.app.ui.bills.RecurringBillsViewModel
import com.lifesorted.app.ui.dashboard.DashboardViewModel
import com.lifesorted.app.ui.dues.DuesViewModel
import com.lifesorted.app.ui.milk.MilkTrackerViewModel
import com.lifesorted.app.ui.navigation.LifeSortedNavHost
import com.lifesorted.app.ui.theme.LifeSortedTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as LifeSortedApp).container

        setContent {
            val milkViewModel: MilkTrackerViewModel = viewModel(
                factory = MilkTrackerViewModel.Factory(
                    repository = container.milkRepository,
                    repositoryImpl = container.milkRepositoryImpl,
                    themePreferences = container.themePreferences,
                    reminderPreferences = container.reminderPreferences,
                    modulePreferences = container.modulePreferences
                )
            )
            val billsViewModel: RecurringBillsViewModel = viewModel(
                factory = RecurringBillsViewModel.Factory(
                    repository = container.recurringBillsRepository
                )
            )
            val dashboardViewModel: DashboardViewModel = viewModel(
                factory = DashboardViewModel.Factory(
                    milkRepository = container.milkRepository,
                    billsRepository = container.recurringBillsRepository,
                    duesRepository = container.duesRepository,
                    modulePreferences = container.modulePreferences
                )
            )
            val duesViewModel: DuesViewModel = viewModel(
                factory = DuesViewModel.Factory(
                    repository = container.duesRepository
                )
            )

            val milkUiState by milkViewModel.uiState.collectAsStateWithLifecycle()
            val billsUiState by billsViewModel.uiState.collectAsStateWithLifecycle()
            val dashboardUiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
            val duesUiState by duesViewModel.uiState.collectAsStateWithLifecycle()

            LifeSortedTheme(themeMode = milkUiState.themeMode) {
                LifeSortedNavHost(
                    milkUiState = milkUiState,
                    milkViewModel = milkViewModel,
                    billsUiState = billsUiState,
                    billsViewModel = billsViewModel,
                    dashboardUiState = dashboardUiState,
                    dashboardViewModel = dashboardViewModel,
                    duesUiState = duesUiState,
                    duesViewModel = duesViewModel,
                    onLoadDataCounts = { container.dataCleanupRepository.getCountsSnapshot() },
                    onExecuteDataCleanup = { selection ->
                        runCatching {
                            val msg = container.dataCleanupRepository.cleanData(selection)
                            if (selection.clearAllDues || selection.resetAllDailyTrackers) {
                                container.reminderPreferences.clearNotifiedDueKeys()
                            }
                            milkViewModel.showMessage(msg)
                        }.onFailure { err ->
                            milkViewModel.showMessage(err.message ?: "Data cleanup failed.")
                        }
                    }
                )
            }
        }
    }
}
