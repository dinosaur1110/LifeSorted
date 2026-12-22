package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.MonthlyMilkSummary
import com.lifesorted.app.domain.settings.ModulePreferencesModel

/**
 * Generates a calm, plain-text, WhatsApp-ready bill summary for the Daily Essential tracker.
 */
object MilkSettlementFormatter {

    fun formatWhatsAppSummary(
        summary: MonthlyMilkSummary,
        itemName: String = ModulePreferencesModel.DEFAULT_DAILY_ITEM_NAME,
        unitLabel: String = ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT
    ): String = buildString {
        val periodLabel = Formatters.formatCycleTitle(summary.cycle)
        appendLine("📋 *$itemName Bill Summary — $periodLabel*")
        appendLine("━━━━━━━━━━━━━━━━━━━━")

        if (summary.activeDayCount == 0) {
            appendLine("No active delivery days recorded for this billing period.")
            return@buildString
        }

        appendLine("Days Delivered: ${summary.daysDelivered}")
        if (summary.daysSkipped > 0) {
            val skippedText = summary.skippedDates.joinToString(", ") {
                Formatters.formatDateRange(it, it)
            }
            appendLine("Days Skipped (${summary.daysSkipped}): $skippedText")
        } else {
            appendLine("Days Skipped: 0")
        }

        if (summary.modifiedDays.isNotEmpty()) {
            appendLine()
            appendLine("*Modified Days:*")
            summary.modifiedDays.forEach { day ->
                val dateLabel = Formatters.formatDateRange(day.date, day.date)
                appendLine("• $dateLabel: ${Formatters.formatQty(day.quantityKg)} $unitLabel")
            }
        }

        appendLine()
        appendLine("*Rate Breakdown:*")
        summary.ratePeriods.forEach { period ->
            val range = Formatters.formatDateRange(period.startDate, period.endDate)
            val qty = Formatters.formatQty(period.totalQuantityKg)
            val rate = Formatters.formatRupees(period.ratePerKg)
            val amount = Formatters.formatRupees(period.totalAmount)
            appendLine("• $range: $qty $unitLabel × $rate = $amount")
        }

        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("Total Quantity: *${Formatters.formatQty(summary.totalQuantityKg)} $unitLabel*")
        appendLine("Total Amount Due: *${Formatters.formatRupees(summary.totalAmount)}*")
        summary.settlement?.let { settled ->
            appendLine("Status: *Settled ✓ (${Formatters.formatFullDate(settled.settledOnDate)})*")
        }
        appendLine()
        append("_Shared via LifeSorted_")
    }.trimEnd()
}
