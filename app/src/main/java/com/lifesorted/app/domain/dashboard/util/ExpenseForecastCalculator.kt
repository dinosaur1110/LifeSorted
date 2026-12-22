package com.lifesorted.app.domain.dashboard.util

import com.lifesorted.app.core.util.BillingCycle
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.util.RecurringScheduleUtils
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.util.MilkCalculator
import com.lifesorted.app.domain.milk.util.SessionPackCalculator
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

data class ExpectedMonthForecast(
    val month: YearMonth,
    val totalExpected: BigDecimal,
    val loggedDailySoFar: BigDecimal,
    val projectedRemainingDaily: BigDecimal,
    val scheduledRecurringTotal: BigDecimal,
    val oneTimeTotal: BigDecimal,
    val paidSoFar: BigDecimal,
    val remainingToPay: BigDecimal,
    val lineItems: List<Pair<String, BigDecimal>>
)

/**
 * Projects full-month expected household outflow ("What is my expected expense this month?"),
 * combining Daily Deliveries, Class / Session Packs, Recurring Bills, and One-Time Expenses.
 */
object ExpenseForecastCalculator {

    private val ZERO: BigDecimal = BigDecimal.ZERO

    fun forecastMonth(
        targetMonth: YearMonth,
        dailyItems: List<MilkConfigModel>,
        allDailyRates: List<RateEntry>,
        allDailyOverrides: List<DayOverride>,
        recurringExpenses: List<RecurringExpense>,
        recurringPayments: List<RecurringPaymentRecord>,
        today: LocalDate
    ): ExpectedMonthForecast {
        val monthStart = targetMonth.atDay(1)
        val monthEnd = targetMonth.atEndOfMonth()
        val ratesByItem = allDailyRates.groupBy { it.itemId }
        val overridesByItem = allDailyOverrides.groupBy { it.itemId }

        val fullMonthCycle = BillingCycle(
            anchorMonth = targetMonth,
            cycleStartDay = 1,
            startDate = monthStart,
            endDate = monthEnd
        )

        var loggedDailySoFar = ZERO
        var projectedFullDaily = ZERO
        val itemsList = mutableListOf<Pair<String, BigDecimal>>()

        dailyItems
            .filter { it.isSetupComplete && !it.isArchived }
            .forEach { item ->
                val itemRates = ratesByItem[item.id].orEmpty()
                val itemOverrides = overridesByItem[item.id].orEmpty()

                when (item.trackingMode) {
                    DailyTrackingMode.QUANTITY -> {
                        val soFarSummary = MilkCalculator.calculateCycle(
                            cycle = fullMonthCycle,
                            config = item,
                            rates = itemRates,
                            overrides = itemOverrides,
                            asOfDate = today
                        )
                        val fullProjectedSummary = MilkCalculator.calculateCycle(
                            cycle = fullMonthCycle,
                            config = item,
                            rates = itemRates,
                            overrides = itemOverrides,
                            asOfDate = maxOf(today, monthEnd)
                        )
                        loggedDailySoFar += soFarSummary.totalAmount
                        projectedFullDaily += fullProjectedSummary.totalAmount
                        if (fullProjectedSummary.totalAmount > ZERO) {
                            itemsList.add("${item.name} (Daily projected)" to fullProjectedSummary.totalAmount)
                        }
                    }
                    DailyTrackingMode.SESSION_PACK -> {
                        val simulatedPacks = SessionPackCalculator.calculateAllPacks(
                            config = item,
                            rates = itemRates,
                            allOverrides = itemOverrides,
                            settlements = emptyList(),
                            asOfDate = maxOf(today, monthEnd)
                        ).filter { pack ->
                            val accDate = pack.accountingDate
                            pack.billableCount > 0 &&
                                accDate != null &&
                                !accDate.isBefore(monthStart) &&
                                !accDate.isAfter(monthEnd)
                        }
                        val packSum = simulatedPacks.fold(ZERO) { acc, p -> acc + p.packFee }
                            .setScale(2, RoundingMode.HALF_UP)
                        val completedSoFar = SessionPackCalculator.calculateAllPacks(
                            config = item,
                            rates = itemRates,
                            allOverrides = itemOverrides,
                            settlements = emptyList(),
                            asOfDate = today
                        ).filter { pack ->
                            pack.isComplete &&
                                pack.completedOnDate != null &&
                                !pack.completedOnDate.isBefore(monthStart) &&
                                !pack.completedOnDate.isAfter(monthEnd)
                        }.fold(ZERO) { acc, p -> acc + p.packFee }
                            .setScale(2, RoundingMode.HALF_UP)

                        loggedDailySoFar += completedSoFar
                        projectedFullDaily += packSum
                        if (packSum > ZERO) {
                            itemsList.add("${item.name} (Class Pack projected)" to packSum)
                        }
                    }
                }
            }

        val projectedRemainingDaily = (projectedFullDaily - loggedDailySoFar)
            .coerceAtLeast(ZERO)
            .setScale(2, RoundingMode.HALF_UP)

        val paymentsByExpense = recurringPayments
            .groupBy { it.expenseId }
            .mapValues { (_, list) -> list.associateBy { it.dueDate } }

        val occurrences = recurringExpenses.flatMap { expense ->
            RecurringScheduleUtils.occurrencesInRange(
                expense = expense,
                rangeStart = monthStart,
                rangeEnd = monthEnd,
                paymentsForExpense = paymentsByExpense[expense.id].orEmpty()
            )
        }

        val recurringTotal = occurrences
            .filter { !it.expense.isOneTime }
            .fold(ZERO) { acc, o -> acc + BigDecimal.valueOf(o.effectiveAmount.coerceAtLeast(0.0)) }
            .setScale(2, RoundingMode.HALF_UP)

        val oneTimeTotal = occurrences
            .filter { it.expense.isOneTime }
            .fold(ZERO) { acc, o -> acc + BigDecimal.valueOf(o.effectiveAmount.coerceAtLeast(0.0)) }
            .setScale(2, RoundingMode.HALF_UP)

        val paidBills = occurrences
            .filter { it.isPaid }
            .fold(ZERO) { acc, o -> acc + BigDecimal.valueOf(o.effectiveAmount.coerceAtLeast(0.0)) }
            .setScale(2, RoundingMode.HALF_UP)

        occurrences.groupBy { it.expense.id }.forEach { (_, occs) ->
            val title = occs.first().expense.title
            val sum = occs.fold(ZERO) { acc, o ->
                acc + BigDecimal.valueOf(o.effectiveAmount.coerceAtLeast(0.0))
            }.setScale(2, RoundingMode.HALF_UP)
            if (sum > ZERO) {
                itemsList.add(title to sum)
            }
        }

        val totalExpected = (projectedFullDaily + recurringTotal + oneTimeTotal)
            .setScale(2, RoundingMode.HALF_UP)
        val remainingToPay = (totalExpected - paidBills)
            .coerceAtLeast(ZERO)
            .setScale(2, RoundingMode.HALF_UP)

        return ExpectedMonthForecast(
            month = targetMonth,
            totalExpected = totalExpected,
            loggedDailySoFar = loggedDailySoFar.setScale(2, RoundingMode.HALF_UP),
            projectedRemainingDaily = projectedRemainingDaily,
            scheduledRecurringTotal = recurringTotal,
            oneTimeTotal = oneTimeTotal,
            paidSoFar = paidBills,
            remainingToPay = remainingToPay,
            lineItems = itemsList.sortedByDescending { it.second }
        )
    }
}
