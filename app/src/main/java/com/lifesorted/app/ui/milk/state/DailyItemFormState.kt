package com.lifesorted.app.ui.milk.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.core.util.DecimalInputUtils
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

data class DailyItemFormSubmission(
    val name: String,
    val unit: String,
    val startDate: LocalDate,
    val defaultQty: Double,
    val initialRateOrPackFee: Double,
    val billingCycleDay: Int,
    val trackingMode: DailyTrackingMode,
    val scheduledDaysMask: Int,
    val packSessionCount: Int
)

@Stable
class DailyItemFormState(
    existingItem: MilkConfigModel?,
    initialRateValue: Double?,
    private val scope: CoroutineScope,
    private val onSave: suspend (DailyItemFormSubmission) -> Result<Unit>,
    private val onSuccess: () -> Unit
) {
    val isEditing: Boolean = existingItem != null && existingItem.isSetupComplete

    var trackingMode by mutableStateOf(existingItem?.trackingMode ?: DailyTrackingMode.QUANTITY)
        private set

    var name by mutableStateOf(existingItem?.name ?: "")
        private set

    var unit by mutableStateOf(existingItem?.unit ?: "kg")
        private set

    var startDate by mutableStateOf(existingItem?.startDate ?: LocalDate.now().withDayOfMonth(1))
        private set

    var qtyText by mutableStateOf(
        existingItem?.let { Formatters.formatQty(it.defaultQuantityKg) } ?: "1"
    )
        private set

    var rateText by mutableStateOf(
        initialRateValue?.let { Formatters.formatQty(it) }
            ?: if (existingItem?.isSessionPack == true) "2000" else "70"
    )
        private set

    var billingCycleDay by mutableIntStateOf(
        existingItem?.billingCycleDay ?: BillingCycleUtils.DEFAULT_CYCLE_DAY
    )
        private set

    var scheduledDaysMask by mutableIntStateOf(
        existingItem?.scheduledDaysMask ?: WeekdayScheduleMask.MWF
    )
        private set

    var packSizeText by mutableStateOf(
        (existingItem?.packSessionCount ?: MilkConfigModel.DEFAULT_PACK_SESSIONS).toString()
    )
        private set

    var showDatePicker by mutableStateOf(false)
        private set

    var showCyclePicker by mutableStateOf(false)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    val isSessionPack: Boolean
        get() = trackingMode == DailyTrackingMode.SESSION_PACK

    val parsedQty: Double?
        get() = if (isSessionPack) 1.0 else DecimalInputUtils.parsePositive(qtyText)

    val parsedPackSize: Int?
        get() = if (!isSessionPack) MilkConfigModel.DEFAULT_PACK_SESSIONS
        else packSizeText.trim().toIntOrNull()?.takeIf { it in 1..365 }

    val parsedRate: Double?
        get() = if (isEditing) (DecimalInputUtils.parsePositive(rateText) ?: 1.0)
        else DecimalInputUtils.parsePositive(rateText)

    val canSubmit: Boolean
        get() = name.trim().isNotEmpty() &&
            (isSessionPack || unit.trim().isNotEmpty()) &&
            parsedQty != null &&
            parsedPackSize != null &&
            parsedRate != null &&
            scheduledDaysMask > 0 &&
            !isSaving

    fun updateTrackingMode(mode: DailyTrackingMode) {
        if (trackingMode == mode) return
        trackingMode = mode
        if (!isEditing) {
            if (mode == DailyTrackingMode.SESSION_PACK) {
                if (name.isBlank() || name.equals("Milk", ignoreCase = true)) {
                    name = "Tuition"
                }
                unit = "class"
                scheduledDaysMask = WeekdayScheduleMask.MWF
                packSizeText = "12"
                if (rateText == "70") rateText = "2000"
            } else {
                if (name.equals("Tuition", ignoreCase = true)) {
                    name = "Milk"
                }
                if (unit == "class") unit = "kg"
                scheduledDaysMask = WeekdayScheduleMask.ALL_DAYS
                if (rateText == "2000") rateText = "70"
            }
        }
        errorMessage = null
    }

    fun selectQuantityPreset(presetName: String, suggestedUnit: String) {
        name = presetName
        unit = suggestedUnit
        errorMessage = null
    }

    fun selectSessionPreset(presetName: String, suggestedMask: Int) {
        name = presetName
        unit = "class"
        if (!isEditing) {
            scheduledDaysMask = suggestedMask
        }
        errorMessage = null
    }

    fun updateName(value: String) {
        name = value
        errorMessage = null
    }

    fun updateUnit(value: String) {
        unit = value
        errorMessage = null
    }

    fun updateStartDate(date: LocalDate) {
        startDate = date
    }

    fun updateBillingCycleDay(day: Int) {
        billingCycleDay = BillingCycleUtils.clampCycleDay(day)
    }

    fun setSchedulePreset(mask: Int) {
        scheduledDaysMask = mask
        errorMessage = null
    }

    fun toggleScheduledWeekday(dayOfWeek: DayOfWeek) {
        scheduledDaysMask = WeekdayScheduleMask.toggle(scheduledDaysMask, dayOfWeek)
        errorMessage = null
    }

    fun updatePackSizeText(raw: String) {
        packSizeText = raw.filter { it.isDigit() }.take(3)
        errorMessage = null
    }

    fun updateQtyText(raw: String) {
        qtyText = raw
        errorMessage = null
    }

    fun updateRateText(raw: String) {
        rateText = raw
        errorMessage = null
    }

    fun openDatePicker() {
        showDatePicker = true
    }

    fun dismissDatePicker() {
        showDatePicker = false
    }

    fun openCyclePicker() {
        showCyclePicker = true
    }

    fun dismissCyclePicker() {
        showCyclePicker = false
    }

    fun submit() {
        val qty = parsedQty ?: return
        val packSize = parsedPackSize ?: return
        val rate = parsedRate ?: return
        val cleanName = name.trim()
        val cleanUnit = if (isSessionPack) "class" else unit.trim()
        if (cleanName.isEmpty() || cleanUnit.isEmpty()) return

        isSaving = true
        errorMessage = null
        scope.launch {
            val result = onSave(
                DailyItemFormSubmission(
                    name = cleanName,
                    unit = cleanUnit,
                    startDate = startDate,
                    defaultQty = qty,
                    initialRateOrPackFee = rate,
                    billingCycleDay = billingCycleDay,
                    trackingMode = trackingMode,
                    scheduledDaysMask = if (isSessionPack) scheduledDaysMask else WeekdayScheduleMask.ALL_DAYS,
                    packSessionCount = packSize
                )
            )
            isSaving = false
            result
                .onSuccess { onSuccess() }
                .onFailure { err -> errorMessage = err.message ?: "Could not save item." }
        }
    }
}

@Composable
fun rememberDailyItemFormState(
    existingItem: MilkConfigModel?,
    initialRateValue: Double?,
    onSave: suspend (DailyItemFormSubmission) -> Result<Unit>,
    onSuccess: () -> Unit
): DailyItemFormState {
    val scope = rememberCoroutineScope()
    return remember(existingItem, initialRateValue) {
        DailyItemFormState(
            existingItem = existingItem,
            initialRateValue = initialRateValue,
            scope = scope,
            onSave = onSave,
            onSuccess = onSuccess
        )
    }
}
