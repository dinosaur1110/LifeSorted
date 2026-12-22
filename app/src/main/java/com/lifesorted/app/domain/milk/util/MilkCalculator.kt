package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.core.util.BillingCycle
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DayDeliveryStatus
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.domain.milk.model.MonthlyMilkSummary
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.RatePeriodBreakdown
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure Kotlin calculation engine for exception-based milk tracking across
 * standard calendar months (1st–31st) or custom billing cycles (e.g., 8th–7th).
 */
object MilkCalculator {

    private val ZERO: BigDecimal = BigDecimal.ZERO

    fun resolveRateForDate(date: LocalDate, sortedRates: List<RateEntry>): RateEntry? {
        if (sortedRates.isEmpty()) return null
        return sortedRates.lastOrNull { !it.effectiveFrom.isAfter(date) }
    }

    /** Convenience overload for standard 1st-to-end-of-month calculations. */
    fun calculateMonth(
        month: YearMonth,
        config: MilkConfigModel,
        rates: List<RateEntry>,
        overrides: List<DayOverride>,
        asOfDate: LocalDate
    ): MonthlyMilkSummary {
        val cycle = BillingCycleUtils.buildCycle(month, config.billingCycleDay)
        return calculateCycle(
            cycle = cycle,
            config = config,
            rates = rates,
            overrides = overrides,
            asOfDate = asOfDate
        )
    }

    /**
     * Calculates the day-by-day grid and rate-period settlement breakdown
     * for any [BillingCycle] (e.g., Dec 1–31 or Dec 8 – Jan 7).
     */
    fun calculateCycle(
        cycle: BillingCycle,
        config: MilkConfigModel,
        rates: List<RateEntry>,
        overrides: List<DayOverride>,
        asOfDate: LocalDate,
        settlement: CycleSettlementInfo? = null
    ): MonthlyMilkSummary {
        val sortedRates = rates.sortedBy { it.effectiveFrom }
        val earliestRateDate = sortedRates.firstOrNull()?.effectiveFrom
        val rateChangeDates = sortedRates
            .filter { it.effectiveFrom != earliestRateDate }
            .map { it.effectiveFrom }
            .toSet()

        val overrideMap = overrides.associateBy { it.date }
        val defaultQty = toQtyDecimal(config.defaultQuantityKg)
        val dates = BillingCycleUtils.datesInCycle(cycle)

        val dayRecords = ArrayList<MilkDayRecord>(dates.size)
        var hasRateMissing = false

        for (date in dates) {
            val override = overrideMap[date]
            val activeRateEntry = resolveRateForDate(date, sortedRates)
            val rateDecimal = activeRateEntry?.let { toRateDecimal(it.ratePerKg) } ?: ZERO
            val isRateChangeDate = date in rateChangeDates && !date.isBefore(config.startDate)
            val isToday = date == asOfDate
            val showMonthTag = !cycle.isStandardMonth &&
                (date == cycle.startDate || date.dayOfMonth == 1)

            val record = when {
                date.isBefore(config.startDate) -> {
                    MilkDayRecord(
                        date = date,
                        status = DayDeliveryStatus.BEFORE_START,
                        quantityKg = ZERO,
                        ratePerKg = ZERO,
                        cost = ZERO,
                        isOverride = false,
                        isRateChangeDate = false,
                        isUpcomingPrelogged = false,
                        isToday = isToday,
                        isIncludedInTotals = false,
                        showMonthTag = showMonthTag
                    )
                }

                date.isAfter(asOfDate) -> {
                    val previewQty = override?.let { toQtyDecimal(it.quantityKg) } ?: defaultQty
                    val previewCost = (previewQty * rateDecimal).setScale(2, RoundingMode.HALF_UP)
                    MilkDayRecord(
                        date = date,
                        status = DayDeliveryStatus.UPCOMING,
                        quantityKg = previewQty,
                        ratePerKg = rateDecimal,
                        cost = previewCost,
                        isOverride = override != null,
                        isRateChangeDate = isRateChangeDate,
                        isUpcomingPrelogged = override != null,
                        isToday = false,
                        isIncludedInTotals = false,
                        showMonthTag = showMonthTag
                    )
                }

                else -> {
                    if (activeRateEntry == null) {
                        hasRateMissing = true
                    }
                    val qty = override?.let { toQtyDecimal(it.quantityKg) } ?: defaultQty
                    val cost = (qty * rateDecimal).setScale(2, RoundingMode.HALF_UP)
                    val isSkipped = qty.compareTo(ZERO) == 0
                    val isModified = !isSkipped && override != null && qty.compareTo(defaultQty) != 0

                    val status = when {
                        isSkipped -> DayDeliveryStatus.SKIPPED
                        isModified -> DayDeliveryStatus.MODIFIED
                        else -> DayDeliveryStatus.DEFAULT
                    }

                    MilkDayRecord(
                        date = date,
                        status = status,
                        quantityKg = qty,
                        ratePerKg = rateDecimal,
                        cost = cost,
                        isOverride = override != null,
                        isRateChangeDate = isRateChangeDate,
                        isUpcomingPrelogged = false,
                        isToday = isToday,
                        isIncludedInTotals = true,
                        showMonthTag = showMonthTag
                    )
                }
            }

            dayRecords.add(record)
        }

        val activeDays = dayRecords.filter { it.isIncludedInTotals }
        val ratePeriods = buildRatePeriods(activeDays)

        val totalQty = activeDays.fold(ZERO) { acc, day -> acc + day.quantityKg }
        val totalAmount = ratePeriods.fold(ZERO) { acc, p -> acc + p.totalAmount }
            .setScale(2, RoundingMode.HALF_UP)

        val daysDelivered = activeDays.count { it.quantityKg.compareTo(ZERO) > 0 }
        val daysSkipped = activeDays.count { it.status == DayDeliveryStatus.SKIPPED }
        val skippedDates = activeDays.filter { it.status == DayDeliveryStatus.SKIPPED }.map { it.date }
        val modifiedDays = activeDays.filter { it.status == DayDeliveryStatus.MODIFIED }

        return MonthlyMilkSummary(
            cycle = cycle,
            asOfDate = asOfDate,
            days = dayRecords,
            ratePeriods = ratePeriods,
            totalQuantityKg = totalQty,
            totalAmount = totalAmount,
            daysDelivered = daysDelivered,
            daysSkipped = daysSkipped,
            activeDayCount = activeDays.size,
            skippedDates = skippedDates,
            modifiedDays = modifiedDays,
            hasRateMissing = hasRateMissing,
            settlement = settlement
        )
    }

    private fun buildRatePeriods(activeDays: List<MilkDayRecord>): List<RatePeriodBreakdown> {
        if (activeDays.isEmpty()) return emptyList()

        val groups = mutableListOf<MutableList<MilkDayRecord>>()
        for (day in activeDays) {
            val currentGroup = groups.lastOrNull()
            if (currentGroup != null && currentGroup.last().ratePerKg.compareTo(day.ratePerKg) == 0) {
                currentGroup.add(day)
            } else {
                groups.add(mutableListOf(day))
            }
        }

        return groups.map { group ->
            val rate = group.first().ratePerKg
            val qty = group.fold(ZERO) { acc, day -> acc + day.quantityKg }
            val amount = (qty * rate).setScale(2, RoundingMode.HALF_UP)
            val delivered = group.count { it.quantityKg.compareTo(ZERO) > 0 }
            val skipped = group.count { it.status == DayDeliveryStatus.SKIPPED }
            RatePeriodBreakdown(
                startDate = group.first().date,
                endDate = group.last().date,
                ratePerKg = rate,
                totalQuantityKg = qty,
                totalAmount = amount,
                daysDelivered = delivered,
                daysSkipped = skipped
            )
        }
    }

    fun toQtyDecimal(value: Double): BigDecimal =
        BigDecimal.valueOf(value.coerceAtLeast(0.0)).setScale(3, RoundingMode.HALF_UP)

    fun toRateDecimal(value: Double): BigDecimal =
        BigDecimal.valueOf(value.coerceAtLeast(0.0)).setScale(2, RoundingMode.HALF_UP)
}
