package com.lifesorted.app.ui.milk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.domain.milk.model.SessionDayRecord
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.ui.common.ShareUtils
import com.lifesorted.app.ui.milk.components.DailyItemFormDialog
import com.lifesorted.app.ui.milk.components.DailyItemSelectorBar
import com.lifesorted.app.ui.milk.components.DayEditBottomSheet
import com.lifesorted.app.ui.milk.components.MilkCalendarGrid
import com.lifesorted.app.ui.milk.components.MonthSwitcherHeader
import com.lifesorted.app.ui.milk.components.MonthlyBreakdownCard
import com.lifesorted.app.ui.milk.components.SessionCalendarGrid
import com.lifesorted.app.ui.milk.components.SessionDayEditSheet
import com.lifesorted.app.ui.milk.components.SessionPackBreakdownCard
import com.lifesorted.app.ui.milk.components.SessionPackSummaryCard
import com.lifesorted.app.ui.milk.components.SummaryHeaderCard
import com.lifesorted.app.ui.milk.state.DailyItemFormSubmission
import java.time.LocalDate

@Composable
fun MilkTrackerScreen(
    uiState: MilkTrackerUiState,
    onSelectItem: (Long) -> Unit,
    onOpenAddItemDialog: () -> Unit,
    onDismissAddItemDialog: () -> Unit,
    onOpenEditItemDialog: () -> Unit,
    onDismissEditItemDialog: () -> Unit,
    onOpenRateHistory: () -> Unit,
    onAddNewItem: suspend (DailyItemFormSubmission) -> Result<Unit>,
    onUpdateCurrentItem: suspend (DailyItemFormSubmission) -> Result<Unit>,
    onDeleteCurrentItem: () -> Unit,
    onCompleteInitialSetup: suspend (DailyItemFormSubmission) -> Result<Unit>,
    onDismissOnboardingForNow: () -> Unit,
    onPreviousCycle: () -> Unit,
    onNextCycle: () -> Unit,
    onJumpToCurrentCycle: () -> Unit,
    onPreviousPack: () -> Unit,
    onNextPack: () -> Unit,
    onDayClick: (MilkDayRecord) -> Unit,
    onSessionDayClick: (SessionDayRecord) -> Unit,
    onDismissDayEditor: () -> Unit,
    onSaveDayQuantity: (LocalDate, Double) -> Unit,
    onSaveSessionDayStatus: (LocalDate, SessionOverrideType) -> Unit,
    onResetDayToDefault: (LocalDate) -> Unit,
    onMarkCycleSettled: () -> Unit,
    onUnmarkCycleSettled: () -> Unit,
    onBuildShareSummary: () -> String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val item = uiState.selectedItem
    val quantitySummary = uiState.summary
    val sessionSummary = uiState.sessionSummary

    val hasReadySummary = item != null &&
        ((item.isSessionPack && sessionSummary != null) || (!item.isSessionPack && quantitySummary != null))

    if (uiState.isLoading || !hasReadySummary || item == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val latestRate = remember(uiState.rates) {
        uiState.rates.maxByOrNull { it.effectiveFrom }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DailyItemSelectorBar(
                items = uiState.items,
                selectedItem = item,
                latestRate = latestRate,
                onSelectItem = onSelectItem,
                onAddNewItem = onOpenAddItemDialog,
                onEditCurrentItem = onOpenEditItemDialog,
                onOpenRateHistory = onOpenRateHistory
            )
        }

        item {
            MonthSwitcherHeader(
                cycle = uiState.selectedCycle,
                isCurrentCycle = uiState.isCurrentCycle,
                onPreviousCycle = onPreviousCycle,
                onNextCycle = onNextCycle,
                onJumpToCurrentCycle = onJumpToCurrentCycle
            )
        }

        if (item.isSessionPack && sessionSummary != null) {
            val activePack = sessionSummary.selectedPack
            if (activePack != null) {
                item {
                    SessionPackSummaryCard(
                        pack = activePack,
                        totalPacksCount = sessionSummary.packs.size,
                        onPreviousPack = onPreviousPack,
                        onNextPack = onNextPack
                    )
                }
            }

            item {
                SessionCalendarGrid(
                    monthSummary = sessionSummary,
                    onDayClick = onSessionDayClick
                )
            }

            item {
                Text(
                    text = "Tap any date to mark Skip (Your Leave — Paid), Off (Instructor Off — Free), or a make-up class on an off-day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (activePack != null) {
                item {
                    SessionPackBreakdownCard(
                        pack = activePack,
                        onMarkPackSettled = onMarkCycleSettled,
                        onUnmarkPackSettled = onUnmarkCycleSettled,
                        onShareClick = {
                            val text = onBuildShareSummary() ?: return@SessionPackBreakdownCard
                            ShareUtils.sharePlainText(
                                context = context,
                                text = text,
                                chooserTitle = "Share ${item.name} Pack Summary"
                            )
                        }
                    )
                }
            }
        } else if (quantitySummary != null) {
            item {
                SummaryHeaderCard(
                    summary = quantitySummary,
                    unitLabel = item.unit
                )
            }

            item {
                MilkCalendarGrid(
                    summary = quantitySummary,
                    onDayClick = onDayClick
                )
            }

            item {
                Text(
                    text = "Tap any active date to skip, adjust ${item.name.lowercase()} quantity, or inspect that day's rate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item {
                MonthlyBreakdownCard(
                    summary = quantitySummary,
                    unitLabel = item.unit,
                    onMarkSettled = onMarkCycleSettled,
                    onUnmarkSettled = onUnmarkCycleSettled,
                    onShareClick = {
                        val text = onBuildShareSummary() ?: return@MonthlyBreakdownCard
                        ShareUtils.sharePlainText(
                            context = context,
                            text = text,
                            chooserTitle = "Share ${item.name} Summary"
                        )
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    uiState.selectedDayForEdit?.let { dayRecord ->
        DayEditBottomSheet(
            day = dayRecord,
            defaultQuantityKg = item.defaultQuantityKg,
            unitLabel = item.unit,
            onSave = { qty -> onSaveDayQuantity(dayRecord.date, qty) },
            onReset = { onResetDayToDefault(dayRecord.date) },
            onDismiss = onDismissDayEditor
        )
    }

    uiState.selectedSessionDayForEdit?.let { sessionDay ->
        SessionDayEditSheet(
            itemName = item.name,
            day = sessionDay,
            onSelectStatus = { status -> onSaveSessionDayStatus(sessionDay.date, status) },
            onResetToSchedule = { onResetDayToDefault(sessionDay.date) },
            onDismiss = onDismissDayEditor
        )
    }

    if (uiState.showOnboardingDialog) {
        DailyItemFormDialog(
            title = "Set Up First Tracker",
            existingItem = item,
            initialRateValue = uiState.rates.firstOrNull()?.ratePerKg ?: 70.0,
            dismissLabel = "Not now",
            confirmLabel = "Start Tracking",
            onSave = onCompleteInitialSetup,
            onDismiss = onDismissOnboardingForNow
        )
    }

    if (uiState.showAddItemDialog) {
        DailyItemFormDialog(
            title = "Add Daily or Class Pack",
            existingItem = null,
            initialRateValue = null,
            confirmLabel = "Add Tracker",
            onSave = onAddNewItem,
            onDismiss = onDismissAddItemDialog
        )
    }

    if (uiState.showEditItemDialog) {
        DailyItemFormDialog(
            title = "Edit ${item.name}",
            existingItem = item,
            initialRateValue = latestRate?.ratePerKg,
            canDelete = uiState.items.size > 1,
            onSave = onUpdateCurrentItem,
            onDelete = onDeleteCurrentItem,
            onDismiss = onDismissEditItemDialog
        )
    }
}
