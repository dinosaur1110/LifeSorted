package com.lifesorted.app.domain.dashboard.util

import com.lifesorted.app.core.util.BillingCycle
import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.util.RecurringScheduleUtils
import com.lifesorted.app.domain.dashboard.model.DashboardHorizon
import com.lifesorted.app.domain.dashboard.model.DashboardWindow
import com.lifesorted.app.domain.dashboard.model.ExpenseBreakdownSlice
import com.lifesorted.app.domain.dashboard.model.ExpenseDashboardSummary
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.util.MilkCalculator
import com.lifesorted.app.domain.milk.util.SessionPackCalculator
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure aggregator combining all active Daily Essential items (Milk, Coconut Water, etc.),
 * Class / Session Packs (Tuition, Skating, etc.), Recurring Household Bills, and One-Time Expenses.
 */
object ExpenseDashboardCalculator {

    private val ZERO: BigDecimal = BigDecimal.ZERO

    fun buildWindow(
        horizon: DashboardHorizon,
        referenceMonth: YearMonth,
        periodOffset: Int = 0
    ): DashboardWindow {
        val baseStartMonth = when (horizon) {
            DashboardHorizon.MONTHLY -> referenceMonth
            DashboardHorizon.QUARTERLY -> {
                val qStartMonth = ((referenceMonth.monthValue - 1) / 3) * 3 + 1
                YearMonth.of(referenceMonth.year, qStartMonth)
            }
            DashboardHorizon.BI_ANNUAL -> {
                val hStartMonth = if (referenceMonth.monthValue <= 6) 1 else 7
                YearMonth.of(referenceMonth.year, hStartMonth)
            }
            DashboardHorizon.YEARLY -> YearMonth.of(referenceMonth.year, 1)
        }

        val shiftedStart = baseStartMonth.plusMonths(periodOffset.toLong() * horizon.monthsCount)
        val shiftedEnd = shiftedStart.plusMonths(horizon.monthsCount.toLong() - 1)

        return DashboardWindow(
            horizon = horizon,
            startMonth = shiftedStart,
            endMonth = shiftedEnd,
            startDate = shiftedStart.atDay(1),
            endDate = shiftedEnd.atEndOfMonth()
        )
    }

    fun formatWindowTitle(window: DashboardWindow): String {
        return when (window.horizon) {
            DashboardHorizon.MONTHLY -> Formatters.formatMonthYear(window.startMonth)
            DashboardHorizon.YEARLY -> "${window.startMonth.year} (Jan – Dec)"
            DashboardHorizon.QUARTERLY, DashboardHorizon.BI_ANNUAL -> {
                val s = Formatters.formatShortMonth(window.startDate)
                val e = Formatters.formatShortMonth(window.endDate)
                if (window.startMonth.year == window.endMonth.year) {
                    "$s – $e ${window.endMonth.year}"
                } else {
                    "$s ${window.startMonth.year} – $e ${window.endMonth.year}"
                }
            }
        }
    }

    /** Backwards-compatible single-item entry point. */
    fun calculate(
        window: DashboardWindow,
        milkConfig: MilkConfigModel?,
        milkRates: List<RateEntry>,
        allMilkOverrides: List<DayOverride>,
        settledMilkCycleStarts: Set<LocalDate>,
        recurringExpenses: List<RecurringExpense>,
        recurringPayments: List<RecurringPaymentRecord>,
        today: LocalDate,
        dailyItemName: String = ModulePreferencesModel.DEFAULT_DAILY_ITEM_NAME,
        dailyItemUnit: String = ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT
    ): ExpenseDashboardSummary {
        val items = if (milkConfig != null) {
            listOf(milkConfig.copy(name = dailyItemName, unit = dailyItemUnit))
        } else {
            emptyList()
        }
        val settlements = settledMilkCycleStarts.map { start ->
            CycleSettlementInfo(
                itemId = milkConfig?.id ?: 1L,
                cycleStartDate = start,
                cycleEndDate = window.endDate,
                settledOnDate = today,
                settledAmount = 0.0
            )
        }
        return calculateMultiItem(
            window = window,
            dailyItems = items,
            allDailyRates = milkRates,
            allDailyOverrides = allMilkOverrides,
            allDailySettlements = settlements,
            recurringExpenses = recurringExpenses,
            recurringPayments = recurringPayments,
            today = today
        )
    }

    /** Full multi-item calculation across Daily Deliveries + Class/Session Packs + Bills. */
    fun calculateMultiItem(
        window: DashboardWindow,
        dailyItems: List<MilkConfigModel>,
        allDailyRates: List<RateEntry>,
        allDailyOverrides: List<DayOverride>,
        allDailySettlements: List<CycleSettlementInfo>,
        recurringExpenses: List<RecurringExpense>,
        recurringPayments: List<RecurringPaymentRecord>,
        today: LocalDate
    ): ExpenseDashboardSummary {
        val ratesByItem = allDailyRates.groupBy { it.itemId }
        val overridesByItem = allDailyOverrides.groupBy { it.itemId }
        val settlementsByItem = allDailySettlements.groupBy { it.itemId }
        val settledPairs = allDailySettlements
            .map { it.itemId to it.cycleStartDate }
            .toSet()

        val pseudoCycle = BillingCycle(
            anchorMonth = window.startMonth,
            cycleStartDay = 1,
            startDate = window.startDate,
            endDate = window.endDate
        )

        var dailyTotal = ZERO
        var dailyPaid = ZERO
        val rawSlices = mutableListOf<Triple<String, String, Pair<String, BigDecimal>>>()

        dailyItems
            .filter { it.isSetupComplete && !it.isArchived }
            .forEach { item ->
                when (item.trackingMode) {
                    DailyTrackingMode.QUANTITY -> {
                        val summary = MilkCalculator.calculateCycle(
                            cycle = pseudoCycle,
                            config = item,
                            rates = ratesByItem[item.id].orEmpty(),
                            overrides = overridesByItem[item.id].orEmpty(),
                            asOfDate = today
                        )
                        if (summary.totalAmount > ZERO) {
                            dailyTotal += summary.totalAmount
                            if ((item.id to window.startDate) in settledPairs) {
                                dailyPaid += summary.totalAmount
                            }
                            val subtitle = "${Formatters.formatQty(summary.totalQuantityKg)} ${item.unit} delivered"
                            rawSlices.add(
                                Triple("daily_${item.id}", "${item.name} (Daily)", subtitle to summary.totalAmount)
                            )
                        }
                    }
                    DailyTrackingMode.SESSION_PACK -> {
                        val packs = SessionPackCalculator.calculateAllPacks(
                            config = item,
                            rates = ratesByItem[item.id].orEmpty(),
                            allOverrides = overridesByItem[item.id].orEmpty(),
                            settlements = settlementsByItem[item.id].orEmpty(),
                            asOfDate = today
                        ).filter { pack ->
                            val accDate = pack.accountingDate
                            (pack.billableCount > 0 || pack.isSettled) &&
                                accDate != null &&
                                !accDate.isBefore(window.startDate) &&
                                !accDate.isAfter(window.endDate)
                        }

                        if (packs.isNotEmpty()) {
                            val itemSum = packs.fold(ZERO) { acc, p -> acc + p.packFee }
                                .setScale(2, RoundingMode.HALF_UP)
                            val itemPaid = packs.filter { it.isSettled }
                                .fold(ZERO) { acc, p -> acc + p.packFee }
                                .setScale(2, RoundingMode.HALF_UP)

                            if (itemSum > ZERO) {
                                dailyTotal += itemSum
                                dailyPaid += itemPaid
                                val subtitle = if (packs.size == 1) {
                                    val p = packs.first()
                                    "Pack #${p.packNumber} (${p.billableCount}/${p.packSize} classes)"
                                } else {
                                    "${packs.size} class packs"
                                }
                                rawSlices.add(
                                    Triple("pack_${item.id}", "${item.name} (Classes)", subtitle to itemSum)
                                )
                            }
                        }
                    }
                }
            }

        dailyTotal = dailyTotal.setScale(2, RoundingMode.HALF_UP)
        dailyPaid = dailyPaid.setScale(2, RoundingMode.HALF_UP)

        val paymentsByExpense = recurringPayments
            .groupBy { it.expenseId }
            .mapValues { (_, list) -> list.associateBy { it.dueDate } }

        val allOccurrences = recurringExpenses.flatMap { expense ->
            RecurringScheduleUtils.occurrencesInRange(
                expense = expense,
                rangeStart = window.startDate,
                rangeEnd = window.endDate,
                paymentsForExpense = paymentsByExpense[expense.id].orEmpty()
            )
        }

        val recurringTotal = allOccurrences
            .filter { !it.expense.isOneTime }
            .fold(ZERO) { acc, occ -> acc + BigDecimal.valueOf(occ.effectiveAmount.coerceAtLeast(0.0)) }
            .setScale(2, RoundingMode.HALF_UP)

        val oneTimeTotal = allOccurrences
            .filter { it.expense.isOneTime }
            .fold(ZERO) { acc, occ -> acc + BigDecimal.valueOf(occ.effectiveAmount.coerceAtLeast(0.0)) }
            .setScale(2, RoundingMode.HALF_UP)

        val billsAndOneTimePaid = allOccurrences
            .filter { it.isPaid }
            .fold(ZERO) { acc, occ -> acc + BigDecimal.valueOf(occ.effectiveAmount.coerceAtLeast(0.0)) }
            .setScale(2, RoundingMode.HALF_UP)

        val paidTotal = (billsAndOneTimePaid + dailyPaid).setScale(2, RoundingMode.HALF_UP)
        val totalExpense = (dailyTotal + recurringTotal + oneTimeTotal).setScale(2, RoundingMode.HALF_UP)
        val pendingTotal = (totalExpense - paidTotal).coerceAtLeast(ZERO).setScale(2, RoundingMode.HALF_UP)

        val monthlyAverage = if (window.horizon.monthsCount > 1) {
            totalExpense.divide(
                BigDecimal.valueOf(window.horizon.monthsCount.toLong()),
                2,
                RoundingMode.HALF_UP
            )
        } else {
            totalExpense
        }

        allOccurrences
            .groupBy { it.expense.id }
            .forEach { (expenseId, occs) ->
                val expense = occs.first().expense
                val sum = occs.fold(ZERO) { acc, o ->
                    acc + BigDecimal.valueOf(o.effectiveAmount.coerceAtLeast(0.0))
                }.setScale(2, RoundingMode.HALF_UP)
                if (sum > ZERO) {
                    val subtitle = when {
                        expense.isOneTime -> "One-Time • ${Formatters.formatDateRange(expense.startDate, expense.startDate)}"
                        occs.size == 1 -> expense.frequency.label
                        else -> "${occs.size}× ${expense.frequency.label}"
                    }
                    rawSlices.add(Triple("bill_$expenseId", expense.title, subtitle to sum))
                }
            }

        val slices = rawSlices
            .sortedByDescending { it.third.second }
            .map { (key, label, pair) ->
                val (subtitle, amount) = pair
                val fraction = if (totalExpense > ZERO) {
                    amount.divide(totalExpense, 4, RoundingMode.HALF_UP)
                        .toFloat()
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
                ExpenseBreakdownSlice(
                    key = key,
                    label = label,
                    subtitle = subtitle,
                    amount = amount,
                    shareFraction = fraction
                )
            }

        return ExpenseDashboardSummary(
            window = window,
            totalExpense = totalExpense,
            monthlyAverage = monthlyAverage,
            milkTotal = dailyTotal,
            recurringBillsTotal = recurringTotal,
            oneTimeExpensesTotal = oneTimeTotal,
            paidTotal = paidTotal,
            pendingTotal = pendingTotal,
            slices = slices
        )
    }
}
