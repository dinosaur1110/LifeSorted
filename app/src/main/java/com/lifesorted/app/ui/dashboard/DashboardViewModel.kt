package com.lifesorted.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesorted.app.data.preferences.ModulePreferences
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.repository.RecurringBillsRepository
import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.dashboard.util.ExpenseDashboardCalculator
import com.lifesorted.app.domain.dues.repository.DuesRepository
import com.lifesorted.app.domain.dues.util.DuesCalculator
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.repository.MilkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class DashboardViewModel(
    milkRepository: MilkRepository,
    billsRepository: RecurringBillsRepository,
    duesRepository: DuesRepository,
    modulePreferences: ModulePreferences
) : ViewModel() {

    private val horizonFlow = MutableStateFlow(DashboardHorizon.MONTHLY)
    private val periodOffsetFlow = MutableStateFlow(0)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        val periodFlow = combine(horizonFlow, periodOffsetFlow) { horizon, offset ->
            horizon to offset
        }

        val dailySnapshotFlow = combine(
            milkRepository.observeActiveItems(),
            milkRepository.observeAllRates(),
            milkRepository.observeAllOverrides(),
            milkRepository.observeAllSettlements()
        ) { items, rates, overrides, settlements ->
            DailySnapshot(items, rates, overrides, settlements)
        }

        val billsSnapshotFlow = combine(
            billsRepository.observeAllExpenses(),
            billsRepository.observeAllPayments()
        ) { expenses, payments ->
            BillsSnapshot(expenses, payments)
        }

        viewModelScope.launch {
            combine(
                periodFlow,
                modulePreferences.modulePreferences,
                dailySnapshotFlow,
                billsSnapshotFlow,
                duesRepository.observeAllDues()
            ) { (horizon, offset), modules, daily, bills, dues ->
                val today = LocalDate.now()
                val window = ExpenseDashboardCalculator.buildWindow(
                    horizon = horizon,
                    referenceMonth = YearMonth.from(today),
                    periodOffset = offset
                )
                val summary = ExpenseDashboardCalculator.calculateMultiItem(
                    window = window,
                    dailyItems = if (modules.isDailyEnabled) daily.items else emptyList(),
                    allDailyRates = daily.rates,
                    allDailyOverrides = daily.overrides,
                    allDailySettlements = daily.settlements,
                    recurringExpenses = if (modules.isBillsEnabled) bills.expenses else emptyList(),
                    recurringPayments = bills.payments,
                    today = today
                )
                DashboardUiState(
                    horizon = horizon,
                    periodOffset = offset,
                    modulePrefs = modules,
                    summary = summary,
                    duesOverview = if (modules.isDuesEnabled) {
                        DuesCalculator.summarize(dues, today)
                    } else {
                        null
                    }
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun selectHorizon(horizon: DashboardHorizon) {
        horizonFlow.value = horizon
        periodOffsetFlow.value = 0
    }

    fun previousPeriod() {
        periodOffsetFlow.update { it - 1 }
    }

    fun nextPeriod() {
        periodOffsetFlow.update { it + 1 }
    }

    fun resetToCurrentPeriod() {
        periodOffsetFlow.value = 0
    }

    private data class DailySnapshot(
        val items: List<MilkConfigModel>,
        val rates: List<RateEntry>,
        val overrides: List<DayOverride>,
        val settlements: List<CycleSettlementInfo>
    )

    private data class BillsSnapshot(
        val expenses: List<RecurringExpense>,
        val payments: List<RecurringPaymentRecord>
    )

    class Factory(
        private val milkRepository: MilkRepository,
        private val billsRepository: RecurringBillsRepository,
        private val duesRepository: DuesRepository,
        private val modulePreferences: ModulePreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(
                milkRepository = milkRepository,
                billsRepository = billsRepository,
                duesRepository = duesRepository,
                modulePreferences = modulePreferences
            ) as T
        }
    }
}
