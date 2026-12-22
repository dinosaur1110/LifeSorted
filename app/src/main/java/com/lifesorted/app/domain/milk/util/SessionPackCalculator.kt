package com.lifesorted.app.domain.milk.util

import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionDayCellStatus
import com.lifesorted.app.domain.milk.model.SessionDayRecord
import com.lifesorted.app.domain.milk.model.SessionMonthViewSummary
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.model.SessionPackSummary
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure deterministic calculator for Class / Session Pack trackers (Tuition, Skating, Music, Yoga).
 *
 * Rules:
 * - Scheduled weekdays (e.g. Mon · Wed · Fri, Sunday off) default to [SessionDayCellStatus.ATTENDED]
 *   on active dates (`startDate..asOfDate`).
 * - [SessionOverrideType.ATTENDED] (including make-up classes on Sunday) counts `+1` toward the N-class pack.
 * - [SessionOverrideType.SKIP_PAID] (student took leave) STILL counts `+1` toward the N-class pack (billable).
 * - [SessionOverrideType.INSTRUCTOR_OFF] (teacher declared off / holiday) counts `0` (shifts pack completion forward).
 * - Every N billable classes form sequential packs (`Pack #1`, `Pack #2`, ...), each settled via a stable synthetic key.
 */
object SessionPackCalculator {

    /**
     * Stable synthetic `cycleStartDate` key for `daily_item_settlement` so editing individual
     * class dates inside Pack #k never orphans Pack #k's settlement record.
     */
    fun settlementKeyForPack(packNumber: Int): LocalDate =
        LocalDate.ofEpochDay(packNumber.coerceAtLeast(1).toLong())

    fun calculateAllPacks(
        config: MilkConfigModel,
        rates: List<RateEntry>,
        allOverrides: List<DayOverride>,
        settlements: List<CycleSettlementInfo>,
        asOfDate: LocalDate
    ): List<SessionPackSummary> {
        return computeTimeline(
            config = config,
            rates = rates,
            allOverrides = allOverrides,
            settlements = settlements,
            asOfDate = asOfDate
        ).packs
    }

    fun calculateMonthView(
        month: YearMonth,
        config: MilkConfigModel,
        rates: List<RateEntry>,
        allOverrides: List<DayOverride>,
        settlements: List<CycleSettlementInfo>,
        asOfDate: LocalDate,
        requestedPackNumber: Int? = null
    ): SessionMonthViewSummary {
        val timeline = computeTimeline(
            config = config,
            rates = rates,
            allOverrides = allOverrides,
            settlements = settlements,
            asOfDate = asOfDate
        )
        val overridesByDate = allOverrides.associateBy { it.date }
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()

        val days = mutableListOf<SessionDayRecord>()
        var cursor = monthStart
        while (!cursor.isAfter(monthEnd)) {
            val isScheduled = WeekdayScheduleMask.isScheduled(config.scheduledDaysMask, cursor.dayOfWeek)
            val override = overridesByDate[cursor]?.sessionOverride
            val slot = timeline.dayPackLookup[cursor]

            val status = when {
                cursor.isBefore(config.startDate) -> SessionDayCellStatus.BEFORE_START
                cursor.isAfter(asOfDate) -> {
                    if (isScheduled) SessionDayCellStatus.UPCOMING_SCHEDULED
                    else SessionDayCellStatus.UPCOMING_REST
                }
                else -> resolveActiveDayStatus(isScheduled, override)
            }

            days.add(
                SessionDayRecord(
                    date = cursor,
                    status = status,
                    isScheduledWeekday = isScheduled,
                    isOverride = override != null,
                    preloggedOverride = if (cursor.isAfter(asOfDate)) override else null,
                    isToday = cursor == asOfDate,
                    packNumber = slot?.packNumber,
                    sessionIndexInPack = slot?.sessionIndexInPack,
                    isPackCompletionDay = slot?.isCompletionDay == true
                )
            )
            cursor = cursor.plusDays(1)
        }

        val packs = timeline.packs
        val defaultPackIdx = when {
            requestedPackNumber != null -> {
                packs.indexOfFirst { it.packNumber == requestedPackNumber }
                    .takeIf { it >= 0 } ?: packs.lastIndex.coerceAtLeast(0)
            }
            else -> {
                // Prefer a pack overlapping the viewed month, otherwise the latest active pack
                val overlappingIdx = packs.indexOfLast { pack ->
                    val end = pack.completedOnDate ?: pack.projectedCompletionDate ?: pack.startDate
                    !pack.startDate.isAfter(monthEnd) && !end.isBefore(monthStart)
                }
                if (overlappingIdx >= 0) overlappingIdx else packs.lastIndex.coerceAtLeast(0)
            }
        }

        return SessionMonthViewSummary(
            month = month,
            asOfDate = asOfDate,
            days = days,
            packs = packs,
            activePackIndex = defaultPackIdx
        )
    }

    private fun computeTimeline(
        config: MilkConfigModel,
        rates: List<RateEntry>,
        allOverrides: List<DayOverride>,
        settlements: List<CycleSettlementInfo>,
        asOfDate: LocalDate
    ): TimelineResult {
        val packSize = config.packSessionCount.coerceAtLeast(1)
        val sortedRates = rates.sortedBy { it.effectiveFrom }
        val overridesByDate = allOverrides.associateBy { it.date }
        val settlementsByKey = settlements.associateBy { it.cycleStartDate }

        val builders = mutableListOf<PackAcc>()
        val dayLookup = HashMap<LocalDate, DayPackSlot>()

        fun currentOpenPack(anchorDate: LocalDate): PackAcc {
            val last = builders.lastOrNull()
            return if (last == null || last.billableCount >= packSize) {
                val nextNum = (last?.packNumber ?: 0) + 1
                PackAcc(packNumber = nextNum, startDate = anchorDate).also { builders.add(it) }
            } else {
                last
            }
        }

        if (!asOfDate.isBefore(config.startDate)) {
            var cursor = config.startDate
            while (!cursor.isAfter(asOfDate)) {
                val isScheduled = WeekdayScheduleMask.isScheduled(config.scheduledDaysMask, cursor.dayOfWeek)
                val override = overridesByDate[cursor]?.sessionOverride
                when (resolveActiveDayStatus(isScheduled, override)) {
                    SessionDayCellStatus.ATTENDED -> {
                        val pack = currentOpenPack(cursor)
                        if (pack.billableCount == 0) pack.startDate = cursor
                        pack.attendedDates.add(cursor)
                        val idx = pack.billableCount
                        val completes = idx == packSize
                        if (completes) pack.completedOnDate = cursor
                        dayLookup[cursor] = DayPackSlot(pack.packNumber, idx, completes)
                    }
                    SessionDayCellStatus.SKIP_PAID -> {
                        val pack = currentOpenPack(cursor)
                        if (pack.billableCount == 0) pack.startDate = cursor
                        pack.skipPaidDates.add(cursor)
                        val idx = pack.billableCount
                        val completes = idx == packSize
                        if (completes) pack.completedOnDate = cursor
                        dayLookup[cursor] = DayPackSlot(pack.packNumber, idx, completes)
                    }
                    SessionDayCellStatus.INSTRUCTOR_OFF -> {
                        val pack = currentOpenPack(cursor)
                        pack.instructorOffDates.add(cursor)
                        dayLookup[cursor] = DayPackSlot(pack.packNumber, null, false)
                    }
                    else -> Unit
                }
                cursor = cursor.plusDays(1)
            }
        }

        // Always expose an open pack if none exist yet OR if the last pack just completed so user sees next pack too
        if (builders.isEmpty()) {
            builders.add(PackAcc(packNumber = 1, startDate = config.startDate))
        } else if (builders.last().billableCount >= packSize) {
            // Also include any already-settled future pack or start the next pack ready for upcoming classes
            val nextStart = maxOf(asOfDate.plusDays(1), config.startDate)
            builders.add(PackAcc(packNumber = builders.last().packNumber + 1, startDate = nextStart))
        }

        val summaries = builders.map { acc ->
            val feeDate = acc.attendedDates.firstOrNull()
                ?: acc.skipPaidDates.firstOrNull()
                ?: acc.startDate
            val fee = resolvePackFee(sortedRates, feeDate)
            val projectedEnd = acc.completedOnDate ?: projectPackCompletionDate(
                config = config,
                overridesByDate = overridesByDate,
                alreadyBillable = acc.billableCount,
                packSize = packSize,
                fromDate = maxOf(asOfDate.plusDays(1), config.startDate)
            )
            val keyDate = settlementKeyForPack(acc.packNumber)
            SessionPackSummary(
                packNumber = acc.packNumber,
                packSize = packSize,
                packFee = fee,
                settlementKeyDate = keyDate,
                startDate = acc.startDate,
                completedOnDate = acc.completedOnDate,
                projectedCompletionDate = projectedEnd,
                attendedDates = acc.attendedDates.toList(),
                skipPaidDates = acc.skipPaidDates.toList(),
                instructorOffDates = acc.instructorOffDates.toList(),
                settlement = settlementsByKey[keyDate]
            )
        }

        return TimelineResult(summaries, dayLookup)
    }

    private fun resolveActiveDayStatus(
        isScheduled: Boolean,
        override: SessionOverrideType?
    ): SessionDayCellStatus = when (override) {
        SessionOverrideType.ATTENDED -> SessionDayCellStatus.ATTENDED
        SessionOverrideType.SKIP_PAID -> SessionDayCellStatus.SKIP_PAID
        SessionOverrideType.INSTRUCTOR_OFF -> SessionDayCellStatus.INSTRUCTOR_OFF
        SessionOverrideType.REST_DAY -> SessionDayCellStatus.REST_DAY
        null -> if (isScheduled) SessionDayCellStatus.ATTENDED else SessionDayCellStatus.REST_DAY
    }

    private fun resolvePackFee(sortedRates: List<RateEntry>, date: LocalDate): BigDecimal {
        val active = sortedRates.lastOrNull { !it.effectiveFrom.isAfter(date) }
            ?: sortedRates.firstOrNull()
        return BigDecimal.valueOf((active?.ratePerKg ?: 0.0).coerceAtLeast(0.0))
            .setScale(2, RoundingMode.HALF_UP)
    }

    private fun projectPackCompletionDate(
        config: MilkConfigModel,
        overridesByDate: Map<LocalDate, DayOverride>,
        alreadyBillable: Int,
        packSize: Int,
        fromDate: LocalDate
    ): LocalDate? {
        var remaining = (packSize - alreadyBillable).coerceAtLeast(0)
        if (remaining == 0) return fromDate
        var cursor = fromDate
        var guard = 0
        while (remaining > 0 && guard < 400) {
            val isScheduled = WeekdayScheduleMask.isScheduled(config.scheduledDaysMask, cursor.dayOfWeek)
            val override = overridesByDate[cursor]?.sessionOverride
            val countsAsBillable = when (override) {
                SessionOverrideType.ATTENDED, SessionOverrideType.SKIP_PAID -> true
                SessionOverrideType.INSTRUCTOR_OFF, SessionOverrideType.REST_DAY -> false
                null -> isScheduled
            }
            if (countsAsBillable) {
                remaining--
                if (remaining == 0) return cursor
            }
            cursor = cursor.plusDays(1)
            guard++
        }
        return null
    }

    private class PackAcc(
        val packNumber: Int,
        var startDate: LocalDate,
        var completedOnDate: LocalDate? = null,
        val attendedDates: MutableList<LocalDate> = mutableListOf(),
        val skipPaidDates: MutableList<LocalDate> = mutableListOf(),
        val instructorOffDates: MutableList<LocalDate> = mutableListOf()
    ) {
        val billableCount: Int
            get() = attendedDates.size + skipPaidDates.size
    }

    private data class DayPackSlot(
        val packNumber: Int,
        val sessionIndexInPack: Int?,
        val isCompletionDay: Boolean
    )

    private data class TimelineResult(
        val packs: List<SessionPackSummary>,
        val dayPackLookup: Map<LocalDate, DayPackSlot>
    )
}
