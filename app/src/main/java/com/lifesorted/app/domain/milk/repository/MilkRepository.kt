package com.lifesorted.app.domain.milk.repository

import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Multi-item Daily Essential & Class/Session Pack persistence contract.
 */
interface MilkRepository {
    fun observeActiveItems(): Flow<List<MilkConfigModel>>
    fun observeAllItems(): Flow<List<MilkConfigModel>>

    fun observeRatesForItem(itemId: Long): Flow<List<RateEntry>>
    fun observeAllRates(): Flow<List<RateEntry>>

    fun observeOverridesInRange(
        itemId: Long,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<DayOverride>>
    fun observeAllOverridesForItem(itemId: Long): Flow<List<DayOverride>>
    fun observeAllOverrides(): Flow<List<DayOverride>>

    fun observeSettlementForCycle(
        itemId: Long,
        cycleStartDate: LocalDate
    ): Flow<CycleSettlementInfo?>
    fun observeSettlementsForItem(itemId: Long): Flow<List<CycleSettlementInfo>>
    fun observeAllSettlements(): Flow<List<CycleSettlementInfo>>

    suspend fun getActiveItemsSnapshot(): List<MilkConfigModel>
    suspend fun getAllRatesSnapshot(): List<RateEntry>
    suspend fun getRatesForItemSnapshot(itemId: Long): List<RateEntry>
    suspend fun getOverridesInRangeSnapshot(
        itemId: Long,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<DayOverride>
    suspend fun getAllOverridesForItemSnapshot(itemId: Long): List<DayOverride>
    suspend fun getAllOverridesSnapshot(): List<DayOverride>
    suspend fun getSettlementSnapshot(
        itemId: Long,
        cycleStartDate: LocalDate
    ): CycleSettlementInfo?
    suspend fun getAllSettlementsSnapshot(): List<CycleSettlementInfo>

    suspend fun addDailyItem(
        name: String,
        unit: String,
        startDate: LocalDate,
        defaultQuantity: Double,
        initialRatePerUnit: Double,
        billingCycleDay: Int = BillingCycleUtils.DEFAULT_CYCLE_DAY,
        trackingMode: DailyTrackingMode = DailyTrackingMode.QUANTITY,
        scheduledDaysMask: Int = WeekdayScheduleMask.ALL_DAYS,
        packSessionCount: Int = MilkConfigModel.DEFAULT_PACK_SESSIONS
    ): Long

    suspend fun completeInitialSetup(
        itemId: Long,
        name: String,
        unit: String,
        startDate: LocalDate,
        defaultQuantity: Double,
        initialRatePerUnit: Double,
        billingCycleDay: Int = BillingCycleUtils.DEFAULT_CYCLE_DAY,
        trackingMode: DailyTrackingMode = DailyTrackingMode.QUANTITY,
        scheduledDaysMask: Int = WeekdayScheduleMask.ALL_DAYS,
        packSessionCount: Int = MilkConfigModel.DEFAULT_PACK_SESSIONS
    )

    suspend fun updateItemConfig(
        itemId: Long,
        name: String,
        unit: String,
        startDate: LocalDate,
        defaultQuantity: Double,
        billingCycleDay: Int = BillingCycleUtils.DEFAULT_CYCLE_DAY,
        trackingMode: DailyTrackingMode = DailyTrackingMode.QUANTITY,
        scheduledDaysMask: Int = WeekdayScheduleMask.ALL_DAYS,
        packSessionCount: Int = MilkConfigModel.DEFAULT_PACK_SESSIONS
    )

    suspend fun deleteDailyItem(itemId: Long)

    suspend fun setDayQuantityOverride(itemId: Long, date: LocalDate, quantity: Double)
    suspend fun setSessionDayOverride(itemId: Long, date: LocalDate, status: SessionOverrideType)
    suspend fun resetDayToDefault(itemId: Long, date: LocalDate)

    suspend fun markCycleSettled(
        itemId: Long,
        cycleStartDate: LocalDate,
        cycleEndDate: LocalDate,
        settledAmount: Double,
        settledOnDate: LocalDate = LocalDate.now()
    )

    suspend fun unmarkCycleSettled(itemId: Long, cycleStartDate: LocalDate)

    suspend fun addRate(
        itemId: Long,
        effectiveFrom: LocalDate,
        ratePerUnit: Double,
        note: String = ""
    )

    suspend fun updateRate(
        id: Long,
        itemId: Long,
        effectiveFrom: LocalDate,
        ratePerUnit: Double,
        note: String = ""
    )

    suspend fun deleteRate(itemId: Long, rateId: Long)
}
