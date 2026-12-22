package com.lifesorted.app.domain.dues.util

import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.dues.model.DueStatusFilter
import com.lifesorted.app.domain.dues.model.DuesOverviewSummary
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * Pure calculation and sorting helpers for the Personal Dues ("I Owe / Owed to Me") module.
 */
object DuesCalculator {

    private val ZERO: BigDecimal = BigDecimal.ZERO

    fun summarize(items: List<DueItem>, today: LocalDate): DuesOverviewSummary {
        val pending = items.filter { !it.isSettled }
        val settledCount = items.size - pending.size

        val owedToMe = pending
            .filter { it.direction == DueDirection.OWED_TO_ME }
            .fold(ZERO) { acc, item -> acc + toMoneyDecimal(item.amount) }
            .setScale(2, RoundingMode.HALF_UP)

        val iOwe = pending
            .filter { it.direction == DueDirection.I_OWE }
            .fold(ZERO) { acc, item -> acc + toMoneyDecimal(item.amount) }
            .setScale(2, RoundingMode.HALF_UP)

        val dueOrOverdue = pending.count { isReminderDueOrOverdue(it, today) }

        return DuesOverviewSummary(
            totalOwedToMe = owedToMe,
            totalIOwe = iOwe,
            netBalance = (owedToMe - iOwe).setScale(2, RoundingMode.HALF_UP),
            pendingCount = pending.size,
            settledCount = settledCount,
            dueOrOverdueCount = dueOrOverdue
        )
    }

    fun filterAndSort(
        items: List<DueItem>,
        statusFilter: DueStatusFilter,
        directionFilter: DueDirection?
    ): List<DueItem> {
        val filtered = items.filter { item ->
            val matchesStatus = when (statusFilter) {
                DueStatusFilter.PENDING -> !item.isSettled
                DueStatusFilter.SETTLED -> item.isSettled
            }
            val matchesDirection = directionFilter == null || item.direction == directionFilter
            matchesStatus && matchesDirection
        }

        return when (statusFilter) {
            DueStatusFilter.PENDING -> filtered.sortedWith(
                compareBy<DueItem> { it.reminderDate == null }
                    .thenBy { it.reminderDate }
                    .thenByDescending { it.createdDate }
                    .thenByDescending { it.id }
            )
            DueStatusFilter.SETTLED -> filtered.sortedWith(
                compareByDescending<DueItem> { it.settledOnDate ?: it.createdDate }
                    .thenByDescending { it.id }
            )
        }
    }

    fun isReminderDueOrOverdue(item: DueItem, today: LocalDate): Boolean {
        if (item.isSettled) return false
        val reminder = item.reminderDate ?: return false
        return !reminder.isAfter(today)
    }

    private fun toMoneyDecimal(amount: Double): BigDecimal =
        BigDecimal.valueOf(amount.coerceAtLeast(0.0)).setScale(2, RoundingMode.HALF_UP)
}
