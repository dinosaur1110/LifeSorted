package com.lifesorted.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.lifesorted.app.domain.settings.ModulePreferencesModel

sealed class LifeSortedDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Dashboard : LifeSortedDestination(
        route = "dashboard",
        label = "Dashboard",
        selectedIcon = Icons.Rounded.PieChart,
        unselectedIcon = Icons.Outlined.PieChart
    )

    data object Bills : LifeSortedDestination(
        route = "recurring_bills",
        label = "Expenses",
        selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong
    )

    data object Dues : LifeSortedDestination(
        route = "dues",
        label = "Dues",
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    )

    data object DailyTracker : LifeSortedDestination(
        route = "daily_tracker",
        label = "Daily",
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    )

    data object Settings : LifeSortedDestination(
        route = "settings",
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )

    companion object {
        /**
         * Ordered with Dashboard first (default landing tab) and Daily Essential last,
         * dynamically hiding any modules unchecked by the user in Settings.
         */
        fun visibleBottomBarItems(prefs: ModulePreferencesModel): List<LifeSortedDestination> =
            buildList {
                add(Dashboard)
                if (prefs.isBillsEnabled) add(Bills)
                if (prefs.isDuesEnabled) add(Dues)
                if (prefs.isDailyEnabled) add(DailyTracker)
            }
    }
}
