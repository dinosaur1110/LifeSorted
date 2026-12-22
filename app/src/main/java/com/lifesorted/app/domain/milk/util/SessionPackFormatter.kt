package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.SessionPackSummary
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import java.time.LocalDate

/**
 * Formats a clean, WhatsApp-ready attendance & fee summary for a Class / Session Pack
 * (explicitly distinguishing Attended, Skip [Your Leave — Paid], and Instructor Off [Free]).
 */
object SessionPackFormatter {

    fun formatWhatsAppSummary(
        item: MilkConfigModel,
        pack: SessionPackSummary
    ): String = buildString {
        appendLine("*${item.name} — Pack #${pack.packNumber} Summary*")
        appendLine("Schedule: ${WeekdayScheduleMask.formatShort(item.scheduledDaysMask)} (${pack.packSize} classes/pack)")

        val endDate = pack.completedOnDate ?: pack.projectedCompletionDate
        if (endDate != null) {
            val endLabel = if (pack.isComplete) {
                Formatters.formatDateRange(pack.startDate, endDate)
            } else {
                "Started ${Formatters.formatDayMonth(pack.startDate)} (Est. end ${Formatters.formatDayMonth(endDate)})"
            }
            appendLine("Period: $endLabel")
        }
        appendLine()

        appendLine("*Progress:* ${pack.billableCount} / ${pack.packSize} billable classes")
        appendLine("• Attended (${pack.attendedDates.size}): ${formatDateList(pack.attendedDates)}")
        appendLine("• Skipped — Paid Leave (${pack.skipPaidDates.size}): ${formatDateList(pack.skipPaidDates)}")
        appendLine("• Instructor Off — Free (${pack.instructorOffDates.size}): ${formatDateList(pack.instructorOffDates)}")
        appendLine()

        val statusText = when {
            pack.isSettled -> "Paid / Settled (${Formatters.formatRupees(pack.packFee)})"
            pack.isComplete -> "Pack Complete — Fee Due: *${Formatters.formatRupees(pack.packFee)}*"
            else -> "${pack.remainingClasses} class(es) remaining • Pack Fee: *${Formatters.formatRupees(pack.packFee)}*"
        }
        append("Status: $statusText")
    }

    private fun formatDateList(dates: List<LocalDate>): String =
        if (dates.isEmpty()) "None"
        else dates.joinToString(", ") { Formatters.formatDayMonth(it) }
}
