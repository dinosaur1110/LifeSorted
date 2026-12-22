package com.lifesorted.app.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * UTC epoch-millis conversion helpers for Material 3 DatePicker interoperability.
 */
object DateUtils {

    fun toUtcEpochMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun fromUtcEpochMillis(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
}
