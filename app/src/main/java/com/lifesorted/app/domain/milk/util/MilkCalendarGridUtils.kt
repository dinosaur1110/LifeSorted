package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.domain.milk.model.MilkDayRecord
import com.lifesorted.app.domain.milk.model.SessionDayRecord

/**
 * Pure calendar layout helpers for aligning any continuous date range to a Monday–Sunday week grid.
 */
object MilkCalendarGridUtils {

    val WEEKDAY_LABELS: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun buildCycleWeeks(days: List<MilkDayRecord>): List<List<MilkDayRecord?>> {
        if (days.isEmpty()) return emptyList()
        val leadingEmptyCells = days.first().date.dayOfWeek.value - 1
        val padded = buildList {
            repeat(leadingEmptyCells) { add(null) }
            addAll(days)
            val trailingRemainder = size % 7
            if (trailingRemainder != 0) {
                repeat(7 - trailingRemainder) { add(null) }
            }
        }
        return padded.chunked(7)
    }

    fun buildSessionWeeks(days: List<SessionDayRecord>): List<List<SessionDayRecord?>> {
        if (days.isEmpty()) return emptyList()
        val leadingEmptyCells = days.first().date.dayOfWeek.value - 1
        val padded = buildList {
            repeat(leadingEmptyCells) { add(null) }
            addAll(days)
            val trailingRemainder = size % 7
            if (trailingRemainder != 0) {
                repeat(7 - trailingRemainder) { add(null) }
            }
        }
        return padded.chunked(7)
    }
}
