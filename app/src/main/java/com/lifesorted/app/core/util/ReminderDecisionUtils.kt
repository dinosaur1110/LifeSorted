package com.lifesorted.app.core.util

import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.model.RecurringStatus
import com.lifesorted.app.domain.bills.util.RecurringScheduleUtils
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.milk.model.MonthlyMilkSummary
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

data class ReminderMessage(
    val notificationId: Int,
    val title: String,
    val body: String,
    val dedupeKey: String
)

/**
 * Pure, deterministic rules for deciding when and what to notify for:
 * 1) End-of-cycle Milk settlements ("tomorrow is due")
 * 2) Personal Dues ("I Owe / Owed to Me") on their configured reminder dates
 */
object ReminderDecisionUtils {

    const val DEFAULT_REMINDER_HOUR = 20 // 8:00 PM local time
    private const val MILK_NOTIFICATION_ID = 1001
    private const val DUE_NOTIFICATION_BASE_ID = 2000
    private const val BILL_NOTIFICATION_BASE_ID = 8000

    fun evaluateCycleEndReminder(
        summary: MonthlyMilkSummary,
        today: LocalDate,
        isSetupComplete: Boolean,
        remindersEnabled: Boolean,
        lastNotifiedCycleKey: String?,
        itemName: String = "Milk",
        unitLabel: String = "kg",
        itemId: Long = 1L
    ): ReminderMessage? {
        if (!remindersEnabled || !isSetupComplete) return null
        if (summary.isSettled || summary.activeDayCount == 0) return null
        if (today != summary.cycle.endDate) return null

        val cycleKey = if (itemId == 1L) {
            summary.cycle.startDate.toString()
        } else {
            "daily:$itemId:${summary.cycle.startDate}"
        }
        if (lastNotifiedCycleKey == cycleKey) return null

        val periodLabel = Formatters.formatCycleTitle(summary.cycle)
        val qtyLabel = Formatters.formatQty(summary.totalQuantityKg)
        val amountLabel = Formatters.formatRupees(summary.totalAmount)

        return ReminderMessage(
            notificationId = MILK_NOTIFICATION_ID + (itemId % 500).toInt(),
            title = "$itemName settlement due tomorrow",
            body = "Your $periodLabel cycle ends today ($qtyLabel $unitLabel • $amountLabel). Tap to review & share.",
            dedupeKey = cycleKey
        )
    }

    /**
     * Evaluates pending [DueItem] entries whose [DueItem.reminderDate] has arrived (`<= today`)
     * and haven't yet notified for `(id, reminderDate)`.
     *
     * Keying by `id:reminderDate` means snoozing an entry to a later date will
     * notify cleanly again on the newly chosen date.
     */
    fun evaluateDueReminders(
        pendingDues: List<DueItem>,
        today: LocalDate,
        remindersEnabled: Boolean,
        notifiedDueKeys: Set<String>
    ): List<ReminderMessage> {
        if (!remindersEnabled) return emptyList()

        return pendingDues.mapNotNull { item ->
            val reminderDate = item.reminderDate ?: return@mapNotNull null
            if (item.isSettled || reminderDate.isAfter(today)) return@mapNotNull null

            val key = "${item.id}:$reminderDate"
            if (key in notifiedDueKeys) return@mapNotNull null

            val amountLabel = Formatters.formatRupees(item.amount)
            val notePrefix = if (item.note.isNotBlank()) "For ${item.note}. " else ""

            val (title, body) = when (item.direction) {
                DueDirection.OWED_TO_ME -> {
                    "Reminder: ${item.personName} owes you $amountLabel" to
                        "${notePrefix}Tap to send a polite reminder or mark settled."
                }
                DueDirection.I_OWE -> {
                    "Reminder: Pay $amountLabel to ${item.personName}" to
                        "${notePrefix}Tap to review or mark settled."
                }
            }

            ReminderMessage(
                notificationId = DUE_NOTIFICATION_BASE_ID + (item.id % 5000).toInt(),
                title = title,
                body = body,
                dedupeKey = key
            )
        }
    }

    /**
     * Evaluates active recurring expenses that have an unpaid occurrence due tomorrow
     * (`today + 1 day`) or due today (`today`), skipping paused/stopped expenses.
     */
    fun evaluateRecurringBillReminders(
        expenses: List<RecurringExpense>,
        payments: List<RecurringPaymentRecord>,
        today: LocalDate,
        remindersEnabled: Boolean,
        notifiedKeys: Set<String>
    ): List<ReminderMessage> {
        if (!remindersEnabled) return emptyList()
        val tomorrow = today.plusDays(1)
        val paymentsByExpense = payments
            .groupBy { it.expenseId }
            .mapValues { (_, list) -> list.associateBy { it.dueDate } }

        val messages = mutableListOf<ReminderMessage>()
        for (expense in expenses) {
            if (expense.status != RecurringStatus.ACTIVE) continue
            val occurrences = RecurringScheduleUtils.occurrencesInRange(
                expense = expense,
                rangeStart = today,
                rangeEnd = tomorrow,
                paymentsForExpense = paymentsByExpense[expense.id].orEmpty()
            )
            for (occ in occurrences) {
                if (occ.isPaid) continue
                val key = "bill:${expense.id}:${occ.dueDate}"
                if (key in notifiedKeys) continue

                val amountLabel = Formatters.formatRupees(occ.effectiveAmount)
                val whenLabel = if (occ.dueDate == tomorrow) "due tomorrow" else "due today"
                messages.add(
                    ReminderMessage(
                        notificationId = BILL_NOTIFICATION_BASE_ID + (expense.id % 5000).toInt(),
                        title = "${expense.title} $whenLabel ($amountLabel)",
                        body = "Tap to review your ${expense.frequency.label.lowercase()} expense or mark it as paid.",
                        dedupeKey = key
                    )
                )
            }
        }
        return messages
    }

    fun buildPreviewReminder(
        summary: MonthlyMilkSummary?,
        itemName: String = "Milk",
        unitLabel: String = "kg"
    ): ReminderMessage {
        if (summary == null) {
            return ReminderMessage(
                notificationId = MILK_NOTIFICATION_ID,
                title = "LifeSorted reminder active",
                body = "Reminders will notify you before due dates. Tap to open LifeSorted.",
                dedupeKey = "preview"
            )
        }
        val periodLabel = Formatters.formatCycleTitle(summary.cycle)
        val qtyLabel = Formatters.formatQty(summary.totalQuantityKg)
        val amountLabel = Formatters.formatRupees(summary.totalAmount)
        return ReminderMessage(
            notificationId = MILK_NOTIFICATION_ID,
            title = "$itemName settlement due tomorrow",
            body = "Preview for $periodLabel: $qtyLabel $unitLabel • $amountLabel so far. Tap to open LifeSorted.",
            dedupeKey = summary.cycle.startDate.toString()
        )
    }

    fun computeDelayMillisUntilNextHour(
        now: LocalDateTime,
        targetHour: Int = DEFAULT_REMINDER_HOUR
    ): Long {
        val todayTarget = now.toLocalDate().atTime(targetHour, 0)
        val nextRun = if (now.isBefore(todayTarget)) todayTarget else todayTarget.plusDays(1)
        return Duration.between(now, nextRun).toMillis().coerceAtLeast(60_000L)
    }
}
