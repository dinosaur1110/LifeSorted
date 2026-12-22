package com.lifesorted.app.ui.milk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesorted.app.core.util.BillingCycle
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.core.util.DecimalInputUtils
import com.lifesorted.app.core.util.ReminderDecisionUtils
import com.lifesorted.app.core.util.ReminderMessage
import com.lifesorted.app.data.preferences.ModulePreferences
import com.lifesorted.app.data.preferences.ReminderPreferences
import com.lifesorted.app.data.preferences.ThemePreferences
import com.lifesorted.app.data.repository.MilkRepositoryImpl
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionDayRecord
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.repository.MilkRepository
import com.lifesorted.app.domain.milk.util.MilkCalculator
import com.lifesorted.app.domain.milk.util.MilkSettlementFormatter
import com.lifesorted.app.domain.milk.util.SessionPackCalculator
import com.lifesorted.app.domain.milk.util.SessionPackFormatter
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import com.lifesorted.app.domain.settings.ThemeMode
import com.lifesorted.app.ui.milk.state.DailyItemFormSubmission
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class MilkTrackerViewModel(
    private val repository: MilkRepository,
    private val repositoryImpl: MilkRepositoryImpl,
    private val themePreferences: ThemePreferences,
    private val reminderPreferences: ReminderPreferences,
    private val modulePreferences: ModulePreferences
) : ViewModel() {

    private val selectedItemIdFlow = MutableStateFlow<Long?>(null)
    private val manualAnchorMonthFlow = MutableStateFlow<YearMonth?>(null)
    private val manualPackNumberFlow = MutableStateFlow<Int?>(null)
    private val selectedDayDateFlow = MutableStateFlow<LocalDate?>(null)
    private val showAddItemFlow = MutableStateFlow(false)
    private val showEditItemFlow = MutableStateFlow(false)
    private val showRateHistoryFlow = MutableStateFlow(false)
    private val onboardingDismissedFlow = MutableStateFlow(false)
    private val snackbarFlow = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow(MilkTrackerUiState())
    val uiState: StateFlow<MilkTrackerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repositoryImpl.ensureSeeded(today = LocalDate.now())
        }

        val itemSelectionFlow = combine(
            repository.observeActiveItems(),
            selectedItemIdFlow
        ) { items, chosenId ->
            val current = items.firstOrNull { it.id == chosenId } ?: items.firstOrNull()
            items to current
        }.distinctUntilChanged()

        val itemCycleContextFlow = combine(
            itemSelectionFlow,
            manualAnchorMonthFlow
        ) { (items, currentItem), manualAnchor ->
            val cycleDay = if (currentItem?.isSessionPack == true) {
                1
            } else {
                currentItem?.billingCycleDay ?: BillingCycleUtils.DEFAULT_CYCLE_DAY
            }
            val anchor = manualAnchor ?: BillingCycleUtils.anchorMonthForDate(LocalDate.now(), cycleDay)
            val cycle = BillingCycleUtils.buildCycle(anchor, cycleDay)
            Triple(items, currentItem, cycle)
        }.distinctUntilChanged()

        val dataSnapshotFlow = itemCycleContextFlow.flatMapLatest { (items, currentItem, cycle) ->
            if (currentItem == null) {
                flowOf(DataSnapshot(items, null, cycle, emptyList(), emptyList(), null, emptyList()))
            } else if (currentItem.isSessionPack) {
                combine(
                    repository.observeRatesForItem(currentItem.id),
                    repository.observeAllOverridesForItem(currentItem.id),
                    repository.observeSettlementsForItem(currentItem.id)
                ) { rates, allOverrides, allSettlements ->
                    DataSnapshot(items, currentItem, cycle, rates, allOverrides, null, allSettlements)
                }
            } else {
                combine(
                    repository.observeRatesForItem(currentItem.id),
                    repository.observeOverridesInRange(currentItem.id, cycle.startDate, cycle.endDate),
                    repository.observeSettlementForCycle(currentItem.id, cycle.startDate)
                ) { rates, overrides, settlement ->
                    DataSnapshot(items, currentItem, cycle, rates, overrides, settlement, emptyList())
                }
            }
        }

        val preferencesFlow = combine(
            themePreferences.themeMode,
            reminderPreferences.remindersEnabled,
            modulePreferences.modulePreferences
        ) { theme, reminders, modules ->
            PrefsBundle(theme, reminders, modules)
        }

        val dialogFlagsFlow = combine(
            combine(selectedDayDateFlow, showAddItemFlow, showEditItemFlow, manualPackNumberFlow) { d, a, e, p ->
                Quad(d, a, e, p)
            },
            showRateHistoryFlow,
            onboardingDismissedFlow,
            snackbarFlow
        ) { (selectedDate, showAdd, showEdit, manualPack), showRates, onboardingDismissed, snackbar ->
            UiFlags(selectedDate, showAdd, showEdit, manualPack, showRates, onboardingDismissed, snackbar)
        }

        viewModelScope.launch {
            combine(
                dataSnapshotFlow,
                preferencesFlow,
                dialogFlagsFlow
            ) { snapshot, prefs, flags ->
                val today = LocalDate.now()
                val currentItem = snapshot.selectedItem
                val cycleDay = if (currentItem?.isSessionPack == true) 1
                else (currentItem?.billingCycleDay ?: BillingCycleUtils.DEFAULT_CYCLE_DAY)
                val currentAnchor = BillingCycleUtils.anchorMonthForDate(today, cycleDay)

                val quantitySummary = currentItem?.takeIf { !it.isSessionPack }?.let { item ->
                    MilkCalculator.calculateCycle(
                        cycle = snapshot.cycle,
                        config = item,
                        rates = snapshot.rates,
                        overrides = snapshot.overrides,
                        asOfDate = today,
                        settlement = snapshot.settlement
                    )
                }

                val sessionSummary = currentItem?.takeIf { it.isSessionPack }?.let { item ->
                    SessionPackCalculator.calculateMonthView(
                        month = snapshot.cycle.anchorMonth,
                        config = item,
                        rates = snapshot.rates,
                        allOverrides = snapshot.overrides,
                        settlements = snapshot.allItemSettlements,
                        asOfDate = today,
                        requestedPackNumber = flags.manualPackNumber
                    )
                }

                val selectedMilkDay = flags.selectedDate?.let { date ->
                    quantitySummary?.days?.firstOrNull { it.date == date }
                }
                val selectedSessionDay = flags.selectedDate?.let { date ->
                    sessionSummary?.days?.firstOrNull { it.date == date }
                }

                MilkTrackerUiState(
                    isLoading = snapshot.items.isEmpty() && currentItem == null,
                    items = snapshot.items,
                    selectedItem = currentItem,
                    selectedCycle = snapshot.cycle,
                    isCurrentCycle = snapshot.cycle.anchorMonth == currentAnchor,
                    rates = snapshot.rates,
                    summary = quantitySummary,
                    sessionSummary = sessionSummary,
                    themeMode = prefs.themeMode,
                    remindersEnabled = prefs.remindersEnabled,
                    modulePrefs = prefs.modulePrefs,
                    selectedDayForEdit = selectedMilkDay,
                    selectedSessionDayForEdit = selectedSessionDay,
                    showOnboardingDialog = currentItem != null &&
                        snapshot.items.size == 1 &&
                        !currentItem.isSetupComplete &&
                        !flags.onboardingDismissed,
                    showAddItemDialog = flags.showAdd,
                    showEditItemDialog = flags.showEdit,
                    showRateHistorySheet = flags.showRates,
                    snackbarMessage = flags.snackbar
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun selectItem(itemId: Long) {
        selectedItemIdFlow.value = itemId
        manualAnchorMonthFlow.value = null
        manualPackNumberFlow.value = null
        selectedDayDateFlow.value = null
    }

    fun openAddItemDialog() {
        showAddItemFlow.value = true
    }

    fun dismissAddItemDialog() {
        showAddItemFlow.value = false
    }

    fun openEditItemDialog() {
        showEditItemFlow.value = true
    }

    fun dismissEditItemDialog() {
        showEditItemFlow.value = false
    }

    fun goToPreviousCycle() {
        val current = _uiState.value.selectedCycle.anchorMonth
        manualAnchorMonthFlow.value = current.minusMonths(1)
        manualPackNumberFlow.value = null
    }

    fun goToNextCycle() {
        val current = _uiState.value.selectedCycle.anchorMonth
        manualAnchorMonthFlow.value = current.plusMonths(1)
        manualPackNumberFlow.value = null
    }

    fun goToCurrentCycle() {
        manualAnchorMonthFlow.value = null
        manualPackNumberFlow.value = null
    }

    fun goToPreviousPack() {
        val currentPack = _uiState.value.sessionSummary?.selectedPack ?: return
        if (currentPack.packNumber > 1) {
            manualPackNumberFlow.value = currentPack.packNumber - 1
        }
    }

    fun goToNextPack() {
        val session = _uiState.value.sessionSummary ?: return
        val currentPack = session.selectedPack ?: return
        if (currentPack.packNumber < session.packs.size) {
            manualPackNumberFlow.value = currentPack.packNumber + 1
        }
    }

    fun openDayEditor(record: MilkDayRecord) {
        selectedDayDateFlow.value = record.date
    }

    fun openSessionDayEditor(record: SessionDayRecord) {
        selectedDayDateFlow.value = record.date
    }

    fun dismissDayEditor() {
        selectedDayDateFlow.value = null
    }

    fun dismissOnboardingForNow() {
        onboardingDismissedFlow.value = true
    }

    fun openRateHistory() {
        showRateHistoryFlow.value = true
    }

    fun dismissRateHistory() {
        showRateHistoryFlow.value = false
    }

    fun showMessage(message: String) {
        snackbarFlow.value = message
    }

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { themePreferences.setThemeMode(mode) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { reminderPreferences.setRemindersEnabled(enabled) }
    }

    fun setBillsModuleEnabled(enabled: Boolean) {
        viewModelScope.launch { modulePreferences.setBillsEnabled(enabled) }
    }

    fun setDuesModuleEnabled(enabled: Boolean) {
        viewModelScope.launch { modulePreferences.setDuesEnabled(enabled) }
    }

    fun setDailyModuleEnabled(enabled: Boolean) {
        viewModelScope.launch { modulePreferences.setDailyEnabled(enabled) }
    }

    suspend fun addNewDailyItem(form: DailyItemFormSubmission): Result<Unit> = runCatching {
        val newId = repository.addDailyItem(
            name = form.name,
            unit = form.unit,
            startDate = form.startDate,
            defaultQuantity = form.defaultQty,
            initialRatePerUnit = form.initialRateOrPackFee,
            billingCycleDay = form.billingCycleDay,
            trackingMode = form.trackingMode,
            scheduledDaysMask = form.scheduledDaysMask,
            packSessionCount = form.packSessionCount
        )
        selectedItemIdFlow.value = newId
        manualAnchorMonthFlow.value = null
        manualPackNumberFlow.value = null
        snackbarFlow.value = "${form.name} added."
    }

    suspend fun completeInitialSetupResult(form: DailyItemFormSubmission): Result<Unit> = runCatching {
        val itemId = _uiState.value.selectedItem?.id ?: 1L
        repository.completeInitialSetup(
            itemId = itemId,
            name = form.name,
            unit = form.unit,
            startDate = form.startDate,
            defaultQuantity = form.defaultQty,
            initialRatePerUnit = form.initialRateOrPackFee,
            billingCycleDay = form.billingCycleDay,
            trackingMode = form.trackingMode,
            scheduledDaysMask = form.scheduledDaysMask,
            packSessionCount = form.packSessionCount
        )
        manualAnchorMonthFlow.value = null
        manualPackNumberFlow.value = null
        snackbarFlow.value = "${form.name} ready for tracking."
    }

    suspend fun updateCurrentItemConfig(form: DailyItemFormSubmission): Result<Unit> = runCatching {
        val current = _uiState.value.selectedItem ?: return@runCatching
        repository.updateItemConfig(
            itemId = current.id,
            name = form.name,
            unit = form.unit,
            startDate = form.startDate,
            defaultQuantity = form.defaultQty,
            billingCycleDay = form.billingCycleDay,
            trackingMode = current.trackingMode,
            scheduledDaysMask = form.scheduledDaysMask,
            packSessionCount = form.packSessionCount
        )
        if (current.billingCycleDay != form.billingCycleDay) {
            manualAnchorMonthFlow.value = null
        }
        snackbarFlow.value = "${form.name} updated."
    }

    fun deleteCurrentItem() {
        val current = _uiState.value.selectedItem ?: return
        viewModelScope.launch {
            runCatching {
                repository.deleteDailyItem(current.id)
                selectedItemIdFlow.value = null
                snackbarFlow.value = "${current.name} removed."
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not delete item."
            }
        }
    }

    fun markCurrentCycleSettled() {
        val state = _uiState.value
        val item = state.selectedItem ?: return
        viewModelScope.launch {
            runCatching {
                if (item.isSessionPack) {
                    val pack = state.sessionSummary?.selectedPack ?: return@launch
                    val endDate = pack.completedOnDate ?: pack.projectedCompletionDate ?: LocalDate.now()
                    repository.markCycleSettled(
                        itemId = item.id,
                        cycleStartDate = pack.settlementKeyDate,
                        cycleEndDate = endDate,
                        settledAmount = pack.packFee.toDouble(),
                        settledOnDate = LocalDate.now()
                    )
                    snackbarFlow.value = "Pack #${pack.packNumber} marked as paid."
                } else {
                    val summary = state.summary ?: return@launch
                    repository.markCycleSettled(
                        itemId = item.id,
                        cycleStartDate = summary.cycle.startDate,
                        cycleEndDate = summary.cycle.endDate,
                        settledAmount = summary.totalAmount.toDouble(),
                        settledOnDate = LocalDate.now()
                    )
                    snackbarFlow.value = "Cycle marked as settled."
                }
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not mark as settled."
            }
        }
    }

    fun unmarkCurrentCycleSettled() {
        val state = _uiState.value
        val item = state.selectedItem ?: return
        viewModelScope.launch {
            runCatching {
                if (item.isSessionPack) {
                    val pack = state.sessionSummary?.selectedPack ?: return@launch
                    repository.unmarkCycleSettled(item.id, pack.settlementKeyDate)
                    snackbarFlow.value = "Pack #${pack.packNumber} reopened."
                } else {
                    repository.unmarkCycleSettled(item.id, state.selectedCycle.startDate)
                    snackbarFlow.value = "Cycle reopened."
                }
            }
        }
    }

    fun saveDayQuantity(date: LocalDate, quantityKg: Double) {
        val item = _uiState.value.selectedItem ?: return
        viewModelScope.launch {
            runCatching {
                if (DecimalInputUtils.almostEquals(quantityKg, item.defaultQuantityKg)) {
                    repository.resetDayToDefault(item.id, date)
                } else {
                    repository.setDayQuantityOverride(item.id, date, quantityKg)
                }
                selectedDayDateFlow.value = null
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not update quantity."
            }
        }
    }

    fun saveSessionDayStatus(date: LocalDate, status: SessionOverrideType) {
        val item = _uiState.value.selectedItem ?: return
        viewModelScope.launch {
            runCatching {
                repository.setSessionDayOverride(item.id, date, status)
                selectedDayDateFlow.value = null
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not update class status."
            }
        }
    }

    fun resetDayToDefault(date: LocalDate) {
        val item = _uiState.value.selectedItem ?: return
        viewModelScope.launch {
            runCatching {
                repository.resetDayToDefault(item.id, date)
                selectedDayDateFlow.value = null
            }
        }
    }

    suspend fun addRate(effectiveFrom: LocalDate, ratePerKg: Double, note: String): Result<Unit> =
        runCatching {
            val item = _uiState.value.selectedItem ?: error("No active item selected.")
            repository.addRate(item.id, effectiveFrom, ratePerKg, note)
            snackbarFlow.value = if (item.isSessionPack) "Pack fee change saved." else "Rate change saved."
        }

    suspend fun updateRate(
        id: Long,
        effectiveFrom: LocalDate,
        ratePerKg: Double,
        note: String
    ): Result<Unit> = runCatching {
        val item = _uiState.value.selectedItem ?: error("No active item selected.")
        repository.updateRate(id, item.id, effectiveFrom, ratePerKg, note)
        snackbarFlow.value = if (item.isSessionPack) "Pack fee updated." else "Rate updated."
    }

    fun deleteRate(id: Long) {
        val item = _uiState.value.selectedItem ?: return
        viewModelScope.launch {
            runCatching {
                repository.deleteRate(item.id, id)
                snackbarFlow.value = "Entry removed."
            }.onFailure { err ->
                snackbarFlow.value = err.message ?: "Could not delete entry."
            }
        }
    }

    fun buildShareSummaryText(): String? {
        val state = _uiState.value
        val item = state.selectedItem ?: return null
        return if (item.isSessionPack) {
            val pack = state.sessionSummary?.selectedPack ?: return null
            SessionPackFormatter.formatWhatsAppSummary(item, pack)
        } else {
            val summary = state.summary ?: return null
            MilkSettlementFormatter.formatWhatsAppSummary(
                summary = summary,
                itemName = item.name,
                unitLabel = item.unit
            )
        }
    }

    fun buildPreviewReminderMessage(): ReminderMessage {
        val state = _uiState.value
        val item = state.selectedItem
        return ReminderDecisionUtils.buildPreviewReminder(
            summary = state.summary,
            itemName = item?.name ?: "Daily Essential",
            unitLabel = item?.unit ?: "unit"
        )
    }

    private data class DataSnapshot(
        val items: List<MilkConfigModel>,
        val selectedItem: MilkConfigModel?,
        val cycle: BillingCycle,
        val rates: List<RateEntry>,
        val overrides: List<DayOverride>,
        val settlement: CycleSettlementInfo?,
        val allItemSettlements: List<CycleSettlementInfo>
    )

    private data class PrefsBundle(
        val themeMode: ThemeMode,
        val remindersEnabled: Boolean,
        val modulePrefs: ModulePreferencesModel
    )

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private data class UiFlags(
        val selectedDate: LocalDate?,
        val showAdd: Boolean,
        val showEdit: Boolean,
        val manualPackNumber: Int?,
        val showRates: Boolean,
        val onboardingDismissed: Boolean,
        val snackbar: String?
    )

    class Factory(
        private val repository: MilkRepository,
        private val repositoryImpl: MilkRepositoryImpl,
        private val themePreferences: ThemePreferences,
        private val reminderPreferences: ReminderPreferences,
        private val modulePreferences: ModulePreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MilkTrackerViewModel(
                repository = repository,
                repositoryImpl = repositoryImpl,
                themePreferences = themePreferences,
                reminderPreferences = reminderPreferences,
                modulePreferences = modulePreferences
            ) as T
        }
    }
}
