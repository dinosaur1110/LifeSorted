package com.lifesorted.app.data.local.milk.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import java.time.LocalDate

@Entity(tableName = "daily_item")
data class DailyItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val unit: String,
    val startDate: LocalDate,
    val defaultQuantity: Double,
    val billingCycleDay: Int = BillingCycleUtils.DEFAULT_CYCLE_DAY,
    val trackingMode: String = DailyTrackingMode.QUANTITY.name,
    val scheduledDaysMask: Int = WeekdayScheduleMask.ALL_DAYS,
    val packSessionCount: Int = MilkConfigModel.DEFAULT_PACK_SESSIONS,
    val isSetupComplete: Boolean = true,
    val isArchived: Boolean = false
)

fun DailyItemEntity.toDomain(): MilkConfigModel = MilkConfigModel(
    id = id,
    name = name,
    unit = unit,
    startDate = startDate,
    defaultQuantityKg = defaultQuantity,
    billingCycleDay = BillingCycleUtils.clampCycleDay(billingCycleDay),
    trackingMode = runCatching { DailyTrackingMode.valueOf(trackingMode) }
        .getOrDefault(DailyTrackingMode.QUANTITY),
    scheduledDaysMask = if (scheduledDaysMask in 1..WeekdayScheduleMask.ALL_DAYS) {
        scheduledDaysMask
    } else {
        WeekdayScheduleMask.ALL_DAYS
    },
    packSessionCount = packSessionCount.coerceIn(1, 365),
    isSetupComplete = isSetupComplete,
    isArchived = isArchived
)

@Entity(
    tableName = "daily_item_rate",
    indices = [Index(value = ["itemId", "effectiveFrom"], unique = true)]
)
data class DailyItemRateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val itemId: Long,
    val effectiveFrom: LocalDate,
    val ratePerUnit: Double,
    val note: String = ""
)

fun DailyItemRateEntity.toDomain(): RateEntry = RateEntry(
    id = id,
    itemId = itemId,
    effectiveFrom = effectiveFrom,
    ratePerKg = ratePerUnit,
    note = note
)

@Entity(
    tableName = "daily_item_override",
    primaryKeys = ["itemId", "date"]
)
data class DailyItemOverrideEntity(
    val itemId: Long,
    val date: LocalDate,
    val quantity: Double,
    val overrideStatus: String = ""
)

fun DailyItemOverrideEntity.toDomain(): DayOverride = DayOverride(
    itemId = itemId,
    date = date,
    quantityKg = quantity,
    sessionOverride = overrideStatus.takeIf { it.isNotBlank() }?.let {
        runCatching { SessionOverrideType.valueOf(it) }.getOrNull()
    }
)

@Entity(
    tableName = "daily_item_settlement",
    primaryKeys = ["itemId", "cycleStartDate"]
)
data class DailyItemSettlementEntity(
    val itemId: Long,
    val cycleStartDate: LocalDate,
    val cycleEndDate: LocalDate,
    val settledOnDate: LocalDate,
    val settledAmount: Double
)

fun DailyItemSettlementEntity.toDomain(): CycleSettlementInfo = CycleSettlementInfo(
    itemId = itemId,
    cycleStartDate = cycleStartDate,
    cycleEndDate = cycleEndDate,
    settledOnDate = settledOnDate,
    settledAmount = settledAmount
)
