package com.lifesorted.app.ui.milk

import com.lifesorted.app.core.util.BillingCycle
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.domain.milk.model.MonthlyMilkSummary
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionDayRecord
import com.lifesorted.app.domain.milk.model.SessionMonthViewSummary
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import com.lifesorted.app.domain.settings.ThemeMode
import java.time.LocalDate

data class MilkTrackerUiState(
    val isLoading: Boolean = true,
    val items: List<MilkConfigModel> = emptyList(),
    val selectedItem: MilkConfigModel? = null,
    val selectedCycle: BillingCycle = BillingCycleUtils.currentCycle(
        today = LocalDate.now(),
        cycleStartDay = BillingCycleUtils.DEFAULT_CYCLE_DAY
    ),
    val isCurrentCycle: Boolean = true,
    val rates: List<RateEntry> = emptyList(),
    val summary: MonthlyMilkSummary? = null,
    val sessionSummary: SessionMonthViewSummary? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val remindersEnabled: Boolean = true,
    val modulePrefs: ModulePreferencesModel = ModulePreferencesModel(),
    val selectedDayForEdit: MilkDayRecord? = null,
    val selectedSessionDayForEdit: SessionDayRecord? = null,
    val showOnboardingDialog: Boolean = false,
    val showAddItemDialog: Boolean = false,
    val showEditItemDialog: Boolean = false,
    val showRateHistorySheet: Boolean = false,
    val snackbarMessage: String? = null
)
