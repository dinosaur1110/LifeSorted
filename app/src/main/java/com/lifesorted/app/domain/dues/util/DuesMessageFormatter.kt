package com.lifesorted.app.domain.dues.util

import com.lifesorted.app.core.util.Formatters
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem

/**
 * Generates polite, WhatsApp-ready messages for personal dues.
 */
object DuesMessageFormatter {

    fun formatWhatsAppMessage(item: DueItem): String {
        val amountText = Formatters.formatRupees(item.amount)
        val noteSuffix = if (item.note.isNotBlank()) " for *${item.note.trim()}*" else ""

        return when (item.direction) {
            DueDirection.OWED_TO_ME -> {
                "Hi ${item.personName.trim()}, just a gentle reminder about *$amountText*$noteSuffix whenever convenient. Thanks!"
            }
            DueDirection.I_OWE -> {
                "Hi ${item.personName.trim()}, sharing a quick note regarding *$amountText*$noteSuffix — will settle this with you shortly."
            }
        }
    }
}
