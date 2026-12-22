package com.lifesorted.app.domain.bills.util

import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringExpenseOverviewItem
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.model.RecurringStatus
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class ScheduledOccurrence(
    val expense: RecurringExpense,
    val dueDate: LocalDate,
    val effectiveAmount: Double,
    val isPaid: Boolean
)

/**
 * Pure schedule engine supporting both One-Time expenses and Monthly / Quarterly /
 * Bi-Annual / Yearly recurring bills, honoring Pause and Stop dates without erasing history.
 */
object RecurringScheduleUtils {

    fun occurrencesInRange(
        expense: RecurringExpense,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        paymentsForExpense: Map<LocalDate, RecurringPaymentRecord>
    ): List<ScheduledOccurrence> {
        if (rangeEnd.isBefore(rangeStart) || rangeEnd.isBefore(expense.startDate)) {
            return emptyList()
        }

        // One-Time expense occurs strictly once on its startDate
        if (expense.isOneTime) {
            val date = expense.startDate
            if (date.isBefore(rangeStart) || date.isAfter(rangeEnd)) return emptyList()
            val payment = paymentsForExpense[date]
            if (payment == null && !isOccurrenceActive(expense, date)) return emptyList()
            return listOf(
                ScheduledOccurrence(
                    expense = expense,
                    dueDate = date,
                    effectiveAmount = payment?.paidAmount ?: expense.amount,
                    isPaid = payment != null
                )
            )
        }

        val anchorMonth = YearMonth.from(expense.startDate)
        val firstMonth = maxOf(anchorMonth, YearMonth.from(rangeStart))
        val lastMonth = YearMonth.from(rangeEnd)
        val step = expense.frequency.monthsStep

        val results = mutableListOf<ScheduledOccurrence>()
        var cursorMonth = firstMonth
        while (!cursorMonth.isAfter(lastMonth)) {
            val monthsFromAnchor = ChronoUnit.MONTHS.between(anchorMonth, cursorMonth).toInt()
            if (monthsFromAnchor >= 0 && monthsFromAnchor % step == 0) {
                val dueDate = dueDateInMonth(cursorMonth, expense.startDate.dayOfMonth)
                if (!dueDate.isBefore(expense.startDate) &&
                    !dueDate.isBefore(rangeStart) &&
                    !dueDate.isAfter(rangeEnd)
                ) {
                    val payment = paymentsForExpense[dueDate]
                    if (payment != null || isOccurrenceActive(expense, dueDate)) {
                        results.add(
                            ScheduledOccurrence(
                                expense = expense,
                                dueDate = dueDate,
                                effectiveAmount = payment?.paidAmount ?: expense.amount,
                                isPaid = payment != null
                            )
                        )
                    }
                }
            }
            cursorMonth = cursorMonth.plusMonths(1)
        }
        return results
    }

    fun buildOverviewItems(
        expenses: List<RecurringExpense>,
        allPayments: List<RecurringPaymentRecord>,
        today: LocalDate
    ): List<RecurringExpenseOverviewItem> {
        val paymentsByExpense = allPayments
            .groupBy { it.expenseId }
            .mapValues { (_, list) -> list.associateBy { it.dueDate } }

        return expenses.map { expense ->
            val paymentMap = paymentsByExpense[expense.id].orEmpty()

            if (expense.isOneTime) {
                val dueDate = expense.startDate
                val payment = paymentMap[dueDate]
                val isPaid = payment != null
                return@map RecurringExpenseOverviewItem(
                    expense = expense,
                    currentOrNextDueDate = dueDate,
                    isCurrentCyclePaid = isPaid,
                    paidRecordForCurrentCycle = payment,
                    isDueSoonOrOverdue = !isPaid && !dueDate.isAfter(today.plusDays(3))
                )
            }

            if (expense.status != RecurringStatus.ACTIVE) {
                return@map RecurringExpenseOverviewItem(
                    expense = expense,
                    currentOrNextDueDate = null,
                    isCurrentCyclePaid = false,
                    paidRecordForCurrentCycle = null,
                    isDueSoonOrOverdue = false
                )
            }

            val lookbackStart = maxOf(
                expense.startDate,
                today.minusMonths(expense.frequency.monthsStep.toLong())
            )
            val lookaheadEnd = maxOf(today, expense.startDate).plusMonths(14)

            val occurrences = occurrencesInRange(
                expense = expense,
                rangeStart = lookbackStart,
                rangeEnd = lookaheadEnd,
                paymentsForExpense = paymentMap
            )

            val target = occurrences.firstOrNull { !it.isPaid }
                ?: occurrences.firstOrNull { !it.dueDate.isBefore(today) }
                ?: occurrences.lastOrNull()

            val dueDate = target?.dueDate
            val payment = dueDate?.let { paymentMap[it] }
            val isPaid = payment != null
            val isDueSoonOrOverdue = !isPaid && dueDate != null && !dueDate.isAfter(today.plusDays(3))

            RecurringExpenseOverviewItem(
                expense = expense,
                currentOrNextDueDate = dueDate,
                isCurrentCyclePaid = isPaid,
                paidRecordForCurrentCycle = payment,
                isDueSoonOrOverdue = isDueSoonOrOverdue
            )
        }.sortedWith(
            compareBy<RecurringExpenseOverviewItem> { it.expense.status != RecurringStatus.ACTIVE }
                .thenBy { if (it.expense.isOneTime) 0 else if (it.isCurrentCyclePaid) 1 else 0 }
                .thenByDescending { if (it.expense.isOneTime) it.expense.startDate.toEpochDay() else 0L }
                .thenBy { if (!it.expense.isOneTime) it.currentOrNextDueDate ?: LocalDate.MAX else LocalDate.MIN }
                .thenBy { it.expense.title.lowercase() }
        )
    }

    fun isOccurrenceActive(expense: RecurringExpense, dueDate: LocalDate): Boolean {
        return when (expense.status) {
            RecurringStatus.ACTIVE -> true
            RecurringStatus.PAUSED -> {
                val pausedFrom = expense.pausedFromDate ?: return false
                dueDate.isBefore(pausedFrom)
            }
            RecurringStatus.STOPPED -> {
                val stoppedOn = expense.stoppedOnDate ?: return false
                !dueDate.isAfter(stoppedOn)
            }
        }
    }

    private fun dueDateInMonth(month: YearMonth, preferredDay: Int): LocalDate {
        val clampedDay = minOf(preferredDay.coerceIn(1, 31), month.lengthOfMonth())
        return month.atDay(clampedDay)
    }
}
