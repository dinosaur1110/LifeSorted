package com.lifesorted.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lifesorted.app.core.notifications.BillingReminderScheduler
import com.lifesorted.app.core.notifications.NotificationHelper
import com.lifesorted.app.domain.settings.DataCleanupSelection
import com.lifesorted.app.domain.settings.DataCountsSummary
import com.lifesorted.app.ui.bills.RecurringBillsScreen
import com.lifesorted.app.ui.bills.RecurringBillsUiState
import com.lifesorted.app.ui.bills.RecurringBillsViewModel
import com.lifesorted.app.ui.dashboard.DashboardScreen
import com.lifesorted.app.ui.dashboard.DashboardUiState
import com.lifesorted.app.ui.dashboard.DashboardViewModel
import com.lifesorted.app.ui.dues.DuesScreen
import com.lifesorted.app.ui.dues.DuesUiState
import com.lifesorted.app.ui.dues.DuesViewModel
import com.lifesorted.app.ui.milk.MilkTrackerScreen
import com.lifesorted.app.ui.milk.MilkTrackerUiState
import com.lifesorted.app.ui.milk.MilkTrackerViewModel
import com.lifesorted.app.ui.settings.RateHistorySheet
import com.lifesorted.app.ui.settings.SettingsScreen

@Composable
fun LifeSortedNavHost(
    milkUiState: MilkTrackerUiState,
    milkViewModel: MilkTrackerViewModel,
    billsUiState: RecurringBillsUiState,
    billsViewModel: RecurringBillsViewModel,
    dashboardUiState: DashboardUiState,
    dashboardViewModel: DashboardViewModel,
    duesUiState: DuesUiState,
    duesViewModel: DuesViewModel,
    onLoadDataCounts: suspend () -> DataCountsSummary,
    onExecuteDataCleanup: suspend (DataCleanupSelection) -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val modulePrefs = milkUiState.modulePrefs

    val visibleTabs = remember(modulePrefs) {
        LifeSortedDestination.visibleBottomBarItems(modulePrefs)
    }

    LaunchedEffect(milkUiState.remindersEnabled) {
        BillingReminderScheduler.syncSchedule(context, milkUiState.remindersEnabled)
    }

    LaunchedEffect(milkUiState.snackbarMessage) {
        milkUiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            milkViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(billsUiState.snackbarMessage) {
        billsUiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            billsViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(duesUiState.snackbarMessage) {
        duesUiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            duesViewModel.clearSnackbar()
        }
    }

    val currentRoute = currentDestination?.route
    val isOnSettingsScreen = currentRoute == LifeSortedDestination.Settings.route

    LaunchedEffect(currentRoute, modulePrefs) {
        val routeDisabled = when (currentRoute) {
            LifeSortedDestination.Bills.route -> !modulePrefs.isBillsEnabled
            LifeSortedDestination.Dues.route -> !modulePrefs.isDuesEnabled
            LifeSortedDestination.DailyTracker.route -> !modulePrefs.isDailyEnabled
            else -> false
        }
        if (routeDisabled) {
            navController.navigate(LifeSortedDestination.Dashboard.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    val selectedDailyItem = milkUiState.selectedItem
    val topBarTitle = when (currentRoute) {
        LifeSortedDestination.Bills.route -> "Expenses & Bills"
        LifeSortedDestination.Dues.route -> "Personal Dues"
        LifeSortedDestination.DailyTracker.route -> {
            when {
                selectedDailyItem == null -> "Daily Essentials"
                selectedDailyItem.isSessionPack -> "Classes • ${selectedDailyItem.name}"
                else -> "Daily • ${selectedDailyItem.name}"
            }
        }
        LifeSortedDestination.Settings.route -> "Settings"
        else -> "LifeSorted"
    }

    fun navigateToTab(destination: LifeSortedDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LifeSortedTopBar(
                title = topBarTitle,
                isOnSettingsScreen = isOnSettingsScreen,
                themeMode = milkUiState.themeMode,
                onToggleTheme = milkViewModel::setThemeMode,
                onOpenSettings = {
                    navController.navigate(LifeSortedDestination.Settings.route) {
                        launchSingleTop = true
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        },
        bottomBar = {
            if (!isOnSettingsScreen) {
                LifeSortedBottomBar(
                    items = visibleTabs,
                    currentDestination = currentDestination,
                    onNavigate = ::navigateToTab
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = LifeSortedDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(LifeSortedDestination.Dashboard.route) {
                DashboardScreen(
                    uiState = dashboardUiState,
                    onSelectHorizon = dashboardViewModel::selectHorizon,
                    onPreviousPeriod = dashboardViewModel::previousPeriod,
                    onNextPeriod = dashboardViewModel::nextPeriod,
                    onResetPeriod = dashboardViewModel::resetToCurrentPeriod,
                    onOpenDues = {
                        if (modulePrefs.isDuesEnabled) {
                            navigateToTab(LifeSortedDestination.Dues)
                        }
                    }
                )
            }

            composable(LifeSortedDestination.Bills.route) {
                RecurringBillsScreen(
                    uiState = billsUiState,
                    onSelectTab = billsViewModel::selectTab,
                    onOpenAddDialog = billsViewModel::openAddDialog,
                    onDismissAddDialog = billsViewModel::dismissAddDialog,
                    onOpenEditDialog = billsViewModel::openEditDialog,
                    onDismissEditDialog = billsViewModel::dismissEditDialog,
                    onAddExpense = billsViewModel::addExpense,
                    onUpdateExpense = billsViewModel::updateExpense,
                    onMarkPaid = billsViewModel::markPaid,
                    onUndoPaid = billsViewModel::undoPaid,
                    onPauseExpense = billsViewModel::pauseExpense,
                    onStopExpense = billsViewModel::stopExpense,
                    onResumeExpense = billsViewModel::resumeExpense,
                    onDeleteExpense = billsViewModel::deleteExpense
                )
            }

            composable(LifeSortedDestination.Dues.route) {
                DuesScreen(
                    uiState = duesUiState,
                    onStatusFilterChange = duesViewModel::setStatusFilter,
                    onDirectionFilterChange = duesViewModel::setDirectionFilter,
                    onOpenAddDialog = duesViewModel::openAddDialog,
                    onDismissAddDialog = duesViewModel::dismissAddDialog,
                    onOpenEditDialog = duesViewModel::openEditDialog,
                    onDismissEditDialog = duesViewModel::dismissEditDialog,
                    onSaveNewDue = duesViewModel::saveNewDue,
                    onUpdateDue = duesViewModel::updateExistingDue,
                    onMarkSettled = duesViewModel::markSettled,
                    onReopenDue = duesViewModel::reopenDue,
                    onSnoozeDue = { duesViewModel.snoozeByDays(it, 3L) },
                    onDeleteDue = duesViewModel::deleteDue,
                    onBuildWhatsAppMessage = duesViewModel::buildWhatsAppMessage
                )
            }

            composable(LifeSortedDestination.DailyTracker.route) {
                MilkTrackerScreen(
                    uiState = milkUiState,
                    onSelectItem = milkViewModel::selectItem,
                    onOpenAddItemDialog = milkViewModel::openAddItemDialog,
                    onDismissAddItemDialog = milkViewModel::dismissAddItemDialog,
                    onOpenEditItemDialog = milkViewModel::openEditItemDialog,
                    onDismissEditItemDialog = milkViewModel::dismissEditItemDialog,
                    onOpenRateHistory = milkViewModel::openRateHistory,
                    onAddNewItem = milkViewModel::addNewDailyItem,
                    onUpdateCurrentItem = milkViewModel::updateCurrentItemConfig,
                    onDeleteCurrentItem = milkViewModel::deleteCurrentItem,
                    onCompleteInitialSetup = milkViewModel::completeInitialSetupResult,
                    onDismissOnboardingForNow = milkViewModel::dismissOnboardingForNow,
                    onPreviousCycle = milkViewModel::goToPreviousCycle,
                    onNextCycle = milkViewModel::goToNextCycle,
                    onJumpToCurrentCycle = milkViewModel::goToCurrentCycle,
                    onPreviousPack = milkViewModel::goToPreviousPack,
                    onNextPack = milkViewModel::goToNextPack,
                    onDayClick = milkViewModel::openDayEditor,
                    onSessionDayClick = milkViewModel::openSessionDayEditor,
                    onDismissDayEditor = milkViewModel::dismissDayEditor,
                    onSaveDayQuantity = milkViewModel::saveDayQuantity,
                    onSaveSessionDayStatus = milkViewModel::saveSessionDayStatus,
                    onResetDayToDefault = milkViewModel::resetDayToDefault,
                    onMarkCycleSettled = milkViewModel::markCurrentCycleSettled,
                    onUnmarkCycleSettled = milkViewModel::unmarkCurrentCycleSettled,
                    onBuildShareSummary = milkViewModel::buildShareSummaryText
                )
            }

            composable(LifeSortedDestination.Settings.route) {
                SettingsScreen(
                    themeMode = milkUiState.themeMode,
                    remindersEnabled = milkUiState.remindersEnabled,
                    modulePrefs = modulePrefs,
                    onThemeModeChange = milkViewModel::setThemeMode,
                    onRemindersEnabledChange = milkViewModel::setRemindersEnabled,
                    onToggleBillsModule = milkViewModel::setBillsModuleEnabled,
                    onToggleDuesModule = milkViewModel::setDuesModuleEnabled,
                    onToggleDailyModule = milkViewModel::setDailyModuleEnabled,
                    onLoadDataCounts = onLoadDataCounts,
                    onExecuteDataCleanup = onExecuteDataCleanup,
                    onSendTestReminder = {
                        val preview = milkViewModel.buildPreviewReminderMessage()
                        if (NotificationHelper.postBillingReminder(context, preview)) {
                            milkViewModel.showMessage("Test reminder notification sent.")
                        } else {
                            milkViewModel.showMessage("Notification permission is turned off.")
                        }
                    },
                    onNotificationPermissionDenied = {
                        milkViewModel.showMessage("Allow notification permission to enable reminders.")
                    }
                )
            }
        }
    }

    if (milkUiState.showRateHistorySheet) {
        val currentItem = milkUiState.selectedItem
        RateHistorySheet(
            rates = milkUiState.rates,
            itemName = currentItem?.name ?: "Daily Item",
            unitLabel = if (currentItem?.isSessionPack == true) {
                "${currentItem.packSessionCount}-class pack"
            } else {
                currentItem?.unit ?: "unit"
            },
            onAddRate = milkViewModel::addRate,
            onUpdateRate = milkViewModel::updateRate,
            onDeleteRate = milkViewModel::deleteRate,
            onDismiss = milkViewModel::dismissRateHistory
        )
    }
}
