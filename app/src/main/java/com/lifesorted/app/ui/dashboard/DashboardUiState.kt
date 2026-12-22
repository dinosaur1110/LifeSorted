package com.lifesorted.app.ui.dashboard

import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.dashboard.model.ExpenseDashboardSummary
import com.lifesorted.app.domain.dues.model.DuesOverviewSummary
import com.lifesorted.app.domain.settings.ModulePreferencesModel

data class DashboardUiState(
    val horizon: DashboardHorizon = DashboardHorizon.MONTHLY,
    val periodOffset: Int = 0,
    val modulePrefs: ModulePreferencesModel = ModulePreferencesModel(),
    val summary: ExpenseDashboardSummary? = null,
    val duesOverview: DuesOverviewSummary? = null
)
