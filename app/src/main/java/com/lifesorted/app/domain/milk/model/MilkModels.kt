package com.lifesorted.app.domain.milk.model

import com.lifesorted.app.core.util.BillingCycle
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Distinguishes quantity-based daily deliveries (Milk, Coconut Water) from
 * count-based class/session packs (Tuition, Skating, Music, Yoga).
 */
enum class DailyTrackingMode(val label: String) {
    QUANTITY("Daily Delivery"),
    SESSION_PACK("Class / Session Pack")
}

/**
 * Explicit day override status for [DailyTrackingMode.SESSION_PACK] items.
 */
enum class SessionOverrideType {
    /** Class took place (including make-up class on an off-day like Sunday). Counts +1 toward pack. */
    ATTENDED,
    /** Student/user skipped class ("Your Leave — Paid"). Counts +1 toward pack. */
    SKIP_PAID,
    /** Teacher/instructor cancelled class ("Instructor Off — Free"). Counts 0 toward pack. */
    INSTRUCTOR_OFF,
    /** Explicitly marked as no-class rest day. Counts 0 toward pack. */
    REST_DAY
}

/**
 * Bitmask helpers for weekday schedules (Bit 0 = Monday .. Bit 6 = Sunday).
 */
object WeekdayScheduleMask {
    const val MON = 1 shl 0 // 1
    const val TUE = 1 shl 1 // 2
    const val WED = 1 shl 2 // 4
    const val THU = 1 shl 3 // 8
    const val FRI = 1 shl 4 // 16
    const val SAT = 1 shl 5 // 32
    const val SUN = 1 shl 6 // 64

    const val MWF = MON or WED or FRI // 21 (Alternate days, Sun off)
    const val TTS = TUE or THU or SAT // 42 (Alternate days, Sun off)
    const val MON_TO_SAT = MON or TUE or WED or THU or FRI or SAT // 63 (Daily except Sun)
    const val MON_TO_FRI = MON or TUE or WED or THU or FRI // 31 (Weekdays)
    const val ALL_DAYS = 127

    fun bitFor(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    fun isScheduled(mask: Int, dayOfWeek: DayOfWeek): Boolean =
        (mask and bitFor(dayOfWeek)) != 0

    fun toggle(mask: Int, dayOfWeek: DayOfWeek): Int {
        val next = mask xor bitFor(dayOfWeek)
        return if (next == 0) mask else next // Require at least 1 scheduled day
    }

    fun formatShort(mask: Int): String = when (mask and ALL_DAYS) {
        MWF -> "Mon · Wed · Fri"
        TTS -> "Tue · Thu · Sat"
        MON_TO_SAT -> "Mon – Sat (Sun off)"
        MON_TO_FRI -> "Mon – Fri"
        ALL_DAYS -> "Every day"
        else -> {
            val names = listOf(
                DayOfWeek.MONDAY to "Mon",
                DayOfWeek.TUESDAY to "Tue",
                DayOfWeek.WEDNESDAY to "Wed",
                DayOfWeek.THURSDAY to "Thu",
                DayOfWeek.FRIDAY to "Fri",
                DayOfWeek.SATURDAY to "Sat",
                DayOfWeek.SUNDAY to "Sun"
            )
            names.filter { (dow, _) -> isScheduled(mask, dow) }
                .joinToString(" · ") { it.second }
                .ifEmpty { "Custom" }
        }
    }
}

/**
 * Configuration for an individual Daily Essential item or Class/Session Pack.
 */
data class MilkConfigModel(
    val id: Long = 1L,
    val name: String = ModulePreferencesModel.DEFAULT_DAILY_ITEM_NAME,
    val unit: String = ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT,
    val startDate: LocalDate,
    val defaultQuantityKg: Double,
    val billingCycleDay: Int = BillingCycleUtils.DEFAULT_CYCLE_DAY,
    val trackingMode: DailyTrackingMode = DailyTrackingMode.QUANTITY,
    val scheduledDaysMask: Int = WeekdayScheduleMask.ALL_DAYS,
    val packSessionCount: Int = DEFAULT_PACK_SESSIONS,
    val isSetupComplete: Boolean,
    val isArchived: Boolean = false
) {
    val isSessionPack: Boolean
        get() = trackingMode == DailyTrackingMode.SESSION_PACK

    companion object {
        const val DEFAULT_PACK_SESSIONS = 12
    }
}

data class RateEntry(
    val id: Long = 0,
    val itemId: Long = 1L,
    val effectiveFrom: LocalDate,
    /** Rate per unit for QUANTITY items, or Fee per pack (₹) for SESSION_PACK items. */
    val ratePerKg: Double,
    val note: String = ""
)

data class DayOverride(
    val itemId: Long = 1L,
    val date: LocalDate,
    val quantityKg: Double,
    val sessionOverride: SessionOverrideType? = null
)

data class CycleSettlementInfo(
    val itemId: Long = 1L,
    val cycleStartDate: LocalDate,
    val cycleEndDate: LocalDate,
    val settledOnDate: LocalDate,
    val settledAmount: Double
)

enum class DayDeliveryStatus {
    BEFORE_START,
    UPCOMING,
    DEFAULT,
    MODIFIED,
    SKIPPED
}

data class MilkDayRecord(
    val date: LocalDate,
    val status: DayDeliveryStatus,
    val quantityKg: BigDecimal,
    val ratePerKg: BigDecimal,
    val cost: BigDecimal,
    val isOverride: Boolean,
    val isRateChangeDate: Boolean,
    val isUpcomingPrelogged: Boolean,
    val isToday: Boolean,
    val isIncludedInTotals: Boolean,
    val showMonthTag: Boolean
)

data class RatePeriodBreakdown(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val ratePerKg: BigDecimal,
    val totalQuantityKg: BigDecimal,
    val totalAmount: BigDecimal,
    val daysDelivered: Int,
    val daysSkipped: Int
)

data class MonthlyMilkSummary(
    val cycle: BillingCycle,
    val asOfDate: LocalDate,
    val days: List<MilkDayRecord>,
    val ratePeriods: List<RatePeriodBreakdown>,
    val totalQuantityKg: BigDecimal,
    val totalAmount: BigDecimal,
    val daysDelivered: Int,
    val daysSkipped: Int,
    val activeDayCount: Int,
    val skippedDates: List<LocalDate>,
    val modifiedDays: List<MilkDayRecord>,
    val hasRateMissing: Boolean,
    val settlement: CycleSettlementInfo? = null
) {
    val isSettled: Boolean
        get() = settlement != null
}

// -----------------------------------------------------------------------------
// Session / Class Pack Computed Models
// -----------------------------------------------------------------------------

enum class SessionDayCellStatus {
    BEFORE_START,
    REST_DAY,
    ATTENDED,
    SKIP_PAID,
    INSTRUCTOR_OFF,
    UPCOMING_SCHEDULED,
    UPCOMING_REST
}

data class SessionDayRecord(
    val date: LocalDate,
    val status: SessionDayCellStatus,
    val isScheduledWeekday: Boolean,
    val isOverride: Boolean,
    val preloggedOverride: SessionOverrideType?,
    val isToday: Boolean,
    /** 1-based pack number if this day belongs to a pack, else null. */
    val packNumber: Int?,
    /** 1..packSize index within its pack if billable (ATTENDED or SKIP_PAID), else null. */
    val sessionIndexInPack: Int?,
    /** True when this date completes a full pack (sessionIndexInPack == packSize). */
    val isPackCompletionDay: Boolean
)

data class SessionPackSummary(
    val packNumber: Int,
    val packSize: Int,
    val packFee: BigDecimal,
    /** Deterministic synthetic key used to persist settlement in `daily_item_settlement`. */
    val settlementKeyDate: LocalDate,
    val startDate: LocalDate,
    /** Actual date of the N-th billable class if complete, or null while in progress. */
    val completedOnDate: LocalDate?,
    /** Estimated date of the N-th billable class based on scheduled weekdays & future overrides. */
    val projectedCompletionDate: LocalDate?,
    val attendedDates: List<LocalDate>,
    val skipPaidDates: List<LocalDate>,
    val instructorOffDates: List<LocalDate>,
    val settlement: CycleSettlementInfo? = null
) {
    val billableCount: Int
        get() = attendedDates.size + skipPaidDates.size

    val remainingClasses: Int
        get() = (packSize - billableCount).coerceAtLeast(0)

    val isComplete: Boolean
        get() = billableCount >= packSize

    val isSettled: Boolean
        get() = settlement != null

    /** Anchor date used by Dashboard & Forecast so every pack is counted in exactly one period. */
    val accountingDate: LocalDate?
        get() = settlement?.settledOnDate ?: completedOnDate ?: projectedCompletionDate
}

data class SessionMonthViewSummary(
    val month: YearMonth,
    val asOfDate: LocalDate,
    val days: List<SessionDayRecord>,
    val packs: List<SessionPackSummary>,
    val activePackIndex: Int
) {
    val selectedPack: SessionPackSummary?
        get() = packs.getOrNull(activePackIndex) ?: packs.lastOrNull()
}
