package com.lifesorted.app.data.repository

import androidx.room.withTransaction
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.data.local.LifeSortedDatabase
import com.lifesorted.app.data.local.milk.entity.DailyItemEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemOverrideEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemRateEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemSettlementEntity
import com.lifesorted.app.data.local.milk.entity.toDomain
import com.lifesorted.app.data.preferences.ModulePreferences
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.DailyTrackingMode
import com.lifesorted.app.domain.milk.model.DayOverride
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.model.SessionOverrideType
import com.lifesorted.app.domain.milk.model.WeekdayScheduleMask
import com.lifesorted.app.domain.milk.repository.MilkRepository
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

class MilkRepositoryImpl(
    private val database: LifeSortedDatabase,
    private val modulePreferences: ModulePreferences
) : MilkRepository {

    private val dao = database.dailyEssentialDao()
    private val seedMutex = Mutex()

    suspend fun ensureSeeded(today: LocalDate = LocalDate.now()) {
        seedMutex.withLock {
            val prefs = modulePreferences.getSnapshot()
            database.withTransaction {
                if (dao.countAllItems() == 0) {
                    val monthStart = today.withDayOfMonth(1)
                    val newId = dao.insertItem(
                        DailyItemEntity(
                            name = prefs.dailyItemName,
                            unit = prefs.dailyItemUnit,
                            startDate = monthStart,
                            defaultQuantity = DEFAULT_INITIAL_QTY,
                            billingCycleDay = BillingCycleUtils.DEFAULT_CYCLE_DAY,
                            trackingMode = DailyTrackingMode.QUANTITY.name,
                            scheduledDaysMask = WeekdayScheduleMask.ALL_DAYS,
                            packSessionCount = MilkConfigModel.DEFAULT_PACK_SESSIONS,
                            isSetupComplete = false
                        )
                    )
                    dao.insertRate(
                        DailyItemRateEntity(
                            itemId = newId,
                            effectiveFrom = monthStart,
                            ratePerUnit = DEFAULT_INITIAL_RATE,
                            note = "Initial rate"
                        )
                    )
                } else if (!modulePreferences.isLegacyLabelSynced()) {
                    val first = dao.getItemById(1L)
                    if (first != null &&
                        (prefs.dailyItemName != ModulePreferencesModel.DEFAULT_DAILY_ITEM_NAME ||
                            prefs.dailyItemUnit != ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT)
                    ) {
                        dao.updateItem(
                            first.copy(
                                name = prefs.dailyItemName,
                                unit = prefs.dailyItemUnit
                            )
                        )
                    }
                }
            }
            if (!modulePreferences.isLegacyLabelSynced()) {
                modulePreferences.markLegacyLabelSynced()
            }
        }
    }

    override fun observeActiveItems(): Flow<List<MilkConfigModel>> =
        dao.observeActiveItems().map { list -> list.map(DailyItemEntity::toDomain) }

    override fun observeAllItems(): Flow<List<MilkConfigModel>> =
        dao.observeAllItems().map { list -> list.map(DailyItemEntity::toDomain) }

    override fun observeRatesForItem(itemId: Long): Flow<List<RateEntry>> =
        dao.observeRatesForItem(itemId).map { list -> list.map(DailyItemRateEntity::toDomain) }

    override fun observeAllRates(): Flow<List<RateEntry>> =
        dao.observeAllRates().map { list -> list.map(DailyItemRateEntity::toDomain) }

    override fun observeOverridesInRange(
        itemId: Long,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<DayOverride>> =
        dao.observeOverridesInRange(itemId, startDate, endDate)
            .map { list -> list.map(DailyItemOverrideEntity::toDomain) }

    override fun observeAllOverridesForItem(itemId: Long): Flow<List<DayOverride>> =
        dao.observeAllOverridesForItem(itemId)
            .map { list -> list.map(DailyItemOverrideEntity::toDomain) }

    override fun observeAllOverrides(): Flow<List<DayOverride>> =
        dao.observeAllOverrides().map { list -> list.map(DailyItemOverrideEntity::toDomain) }

    override fun observeSettlementForCycle(
        itemId: Long,
        cycleStartDate: LocalDate
    ): Flow<CycleSettlementInfo?> =
        dao.observeSettlement(itemId, cycleStartDate).map { it?.toDomain() }

    override fun observeSettlementsForItem(itemId: Long): Flow<List<CycleSettlementInfo>> =
        dao.observeSettlementsForItem(itemId)
            .map { list -> list.map(DailyItemSettlementEntity::toDomain) }

    override fun observeAllSettlements(): Flow<List<CycleSettlementInfo>> =
        dao.observeAllSettlements().map { list -> list.map(DailyItemSettlementEntity::toDomain) }

    override suspend fun getActiveItemsSnapshot(): List<MilkConfigModel> =
        dao.getActiveItems().map(DailyItemEntity::toDomain)

    override suspend fun getAllRatesSnapshot(): List<RateEntry> =
        dao.getAllRates().map(DailyItemRateEntity::toDomain)

    override suspend fun getRatesForItemSnapshot(itemId: Long): List<RateEntry> =
        dao.getRatesForItem(itemId).map(DailyItemRateEntity::toDomain)

    override suspend fun getOverridesInRangeSnapshot(
        itemId: Long,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<DayOverride> =
        dao.getOverridesInRange(itemId, startDate, endDate).map(DailyItemOverrideEntity::toDomain)

    override suspend fun getAllOverridesForItemSnapshot(itemId: Long): List<DayOverride> =
        dao.getAllOverridesForItem(itemId).map(DailyItemOverrideEntity::toDomain)

    override suspend fun getAllOverridesSnapshot(): List<DayOverride> =
        dao.getAllOverrides().map(DailyItemOverrideEntity::toDomain)

    override suspend fun getSettlementSnapshot(
        itemId: Long,
        cycleStartDate: LocalDate
    ): CycleSettlementInfo? =
        dao.getSettlement(itemId, cycleStartDate)?.toDomain()

    override suspend fun getAllSettlementsSnapshot(): List<CycleSettlementInfo> =
        dao.getAllSettlements().map(DailyItemSettlementEntity::toDomain)

    override suspend fun addDailyItem(
        name: String,
        unit: String,
        startDate: LocalDate,
        defaultQuantity: Double,
        initialRatePerUnit: Double,
        billingCycleDay: Int,
        trackingMode: DailyTrackingMode,
        scheduledDaysMask: Int,
        packSessionCount: Int
    ): Long {
        val cleanName = name.trim()
        val cleanUnit = if (trackingMode == DailyTrackingMode.SESSION_PACK) {
            unit.trim().ifEmpty { "class" }
        } else {
            unit.trim().ifEmpty { ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT }
        }
        require(cleanName.isNotEmpty()) { "Item name is required." }
        require(defaultQuantity > 0.0) { "Default quantity must be greater than 0." }
        require(initialRatePerUnit > 0.0) { "Rate / Pack fee must be greater than 0." }
        val safeCycleDay = BillingCycleUtils.clampCycleDay(billingCycleDay)
        val safeMask = if (scheduledDaysMask in 1..WeekdayScheduleMask.ALL_DAYS) {
            scheduledDaysMask
        } else {
            WeekdayScheduleMask.MWF
        }
        val safePackSize = packSessionCount.coerceIn(1, 365)

        return database.withTransaction {
            val itemId = dao.insertItem(
                DailyItemEntity(
                    name = cleanName,
                    unit = cleanUnit,
                    startDate = startDate,
                    defaultQuantity = defaultQuantity,
                    billingCycleDay = safeCycleDay,
                    trackingMode = trackingMode.name,
                    scheduledDaysMask = safeMask,
                    packSessionCount = safePackSize,
                    isSetupComplete = true
                )
            )
            dao.insertRate(
                DailyItemRateEntity(
                    itemId = itemId,
                    effectiveFrom = startDate,
                    ratePerUnit = initialRatePerUnit,
                    note = if (trackingMode == DailyTrackingMode.SESSION_PACK) "Initial pack fee" else "Initial rate"
                )
            )
            itemId
        }
    }

    override suspend fun completeInitialSetup(
        itemId: Long,
        name: String,
        unit: String,
        startDate: LocalDate,
        defaultQuantity: Double,
        initialRatePerUnit: Double,
        billingCycleDay: Int,
        trackingMode: DailyTrackingMode,
        scheduledDaysMask: Int,
        packSessionCount: Int
    ) {
        val cleanName = name.trim().ifEmpty { ModulePreferencesModel.DEFAULT_DAILY_ITEM_NAME }
        val cleanUnit = if (trackingMode == DailyTrackingMode.SESSION_PACK) {
            unit.trim().ifEmpty { "class" }
        } else {
            unit.trim().ifEmpty { ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT }
        }
        require(defaultQuantity > 0.0) { "Default quantity must be greater than 0." }
        require(initialRatePerUnit > 0.0) { "Rate / Pack fee must be greater than 0." }
        val safeCycleDay = BillingCycleUtils.clampCycleDay(billingCycleDay)
        val safeMask = if (scheduledDaysMask in 1..WeekdayScheduleMask.ALL_DAYS) {
            scheduledDaysMask
        } else {
            WeekdayScheduleMask.ALL_DAYS
        }
        val safePackSize = packSessionCount.coerceIn(1, 365)

        database.withTransaction {
            val existing = dao.getItemById(itemId)
            if (existing != null) {
                dao.updateItem(
                    existing.copy(
                        name = cleanName,
                        unit = cleanUnit,
                        startDate = startDate,
                        defaultQuantity = defaultQuantity,
                        billingCycleDay = safeCycleDay,
                        trackingMode = trackingMode.name,
                        scheduledDaysMask = safeMask,
                        packSessionCount = safePackSize,
                        isSetupComplete = true
                    )
                )
            } else {
                val createdId = dao.insertItem(
                    DailyItemEntity(
                        name = cleanName,
                        unit = cleanUnit,
                        startDate = startDate,
                        defaultQuantity = defaultQuantity,
                        billingCycleDay = safeCycleDay,
                        trackingMode = trackingMode.name,
                        scheduledDaysMask = safeMask,
                        packSessionCount = safePackSize,
                        isSetupComplete = true
                    )
                )
                dao.insertRate(
                    DailyItemRateEntity(
                        itemId = createdId,
                        effectiveFrom = startDate,
                        ratePerUnit = initialRatePerUnit,
                        note = "Initial rate"
                    )
                )
                return@withTransaction
            }

            val existingRates = dao.getRatesForItem(itemId)
            if (existingRates.isEmpty()) {
                dao.insertRate(
                    DailyItemRateEntity(
                        itemId = itemId,
                        effectiveFrom = startDate,
                        ratePerUnit = initialRatePerUnit,
                        note = "Initial rate"
                    )
                )
            } else {
                val earliest = existingRates.first()
                dao.updateRate(
                    earliest.copy(
                        effectiveFrom = startDate,
                        ratePerUnit = initialRatePerUnit,
                        note = earliest.note.ifBlank { "Initial rate" }
                    )
                )
            }
        }
    }

    override suspend fun updateItemConfig(
        itemId: Long,
        name: String,
        unit: String,
        startDate: LocalDate,
        defaultQuantity: Double,
        billingCycleDay: Int,
        trackingMode: DailyTrackingMode,
        scheduledDaysMask: Int,
        packSessionCount: Int
    ) {
        val cleanName = name.trim()
        val cleanUnit = if (trackingMode == DailyTrackingMode.SESSION_PACK) {
            unit.trim().ifEmpty { "class" }
        } else {
            unit.trim().ifEmpty { ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT }
        }
        require(cleanName.isNotEmpty()) { "Item name is required." }
        require(defaultQuantity > 0.0) { "Default quantity must be greater than 0." }
        val safeCycleDay = BillingCycleUtils.clampCycleDay(billingCycleDay)
        val safeMask = if (scheduledDaysMask in 1..WeekdayScheduleMask.ALL_DAYS) {
            scheduledDaysMask
        } else {
            WeekdayScheduleMask.ALL_DAYS
        }
        val safePackSize = packSessionCount.coerceIn(1, 365)

        database.withTransaction {
            val current = dao.getItemById(itemId) ?: return@withTransaction
            dao.updateItem(
                current.copy(
                    name = cleanName,
                    unit = cleanUnit,
                    startDate = startDate,
                    defaultQuantity = defaultQuantity,
                    billingCycleDay = safeCycleDay,
                    trackingMode = trackingMode.name,
                    scheduledDaysMask = safeMask,
                    packSessionCount = safePackSize,
                    isSetupComplete = true
                )
            )
            val rates = dao.getRatesForItem(itemId)
            val earliest = rates.firstOrNull()
            if (earliest != null && earliest.effectiveFrom.isAfter(startDate)) {
                val conflict = dao.getRateByEffectiveDate(itemId, startDate)
                if (conflict == null) {
                    dao.updateRate(earliest.copy(effectiveFrom = startDate))
                }
            }
        }
    }

    override suspend fun deleteDailyItem(itemId: Long) {
        database.withTransaction {
            if (dao.getActiveItems().size <= 1) {
                throw IllegalStateException(
                    "Keep at least one Daily item, or hide the Daily tab in Settings."
                )
            }
            dao.deleteAllRatesForItem(itemId)
            dao.deleteAllOverridesForItem(itemId)
            dao.deleteAllSettlementsForItem(itemId)
            dao.deleteItemById(itemId)
        }
    }

    override suspend fun setDayQuantityOverride(itemId: Long, date: LocalDate, quantity: Double) {
        require(quantity >= 0.0) { "Quantity cannot be negative." }
        dao.upsertOverride(
            DailyItemOverrideEntity(
                itemId = itemId,
                date = date,
                quantity = quantity,
                overrideStatus = ""
            )
        )
    }

    override suspend fun setSessionDayOverride(
        itemId: Long,
        date: LocalDate,
        status: SessionOverrideType
    ) {
        val qtyFlag = when (status) {
            SessionOverrideType.ATTENDED, SessionOverrideType.SKIP_PAID -> 1.0
            SessionOverrideType.INSTRUCTOR_OFF, SessionOverrideType.REST_DAY -> 0.0
        }
        dao.upsertOverride(
            DailyItemOverrideEntity(
                itemId = itemId,
                date = date,
                quantity = qtyFlag,
                overrideStatus = status.name
            )
        )
    }

    override suspend fun resetDayToDefault(itemId: Long, date: LocalDate) {
        dao.deleteOverride(itemId, date)
    }

    override suspend fun markCycleSettled(
        itemId: Long,
        cycleStartDate: LocalDate,
        cycleEndDate: LocalDate,
        settledAmount: Double,
        settledOnDate: LocalDate
    ) {
        dao.upsertSettlement(
            DailyItemSettlementEntity(
                itemId = itemId,
                cycleStartDate = cycleStartDate,
                cycleEndDate = cycleEndDate,
                settledOnDate = settledOnDate,
                settledAmount = settledAmount.coerceAtLeast(0.0)
            )
        )
    }

    override suspend fun unmarkCycleSettled(itemId: Long, cycleStartDate: LocalDate) {
        dao.deleteSettlement(itemId, cycleStartDate)
    }

    override suspend fun addRate(
        itemId: Long,
        effectiveFrom: LocalDate,
        ratePerUnit: Double,
        note: String
    ) {
        require(ratePerUnit > 0.0) { "Rate must be greater than 0." }
        val existing = dao.getRateByEffectiveDate(itemId, effectiveFrom)
        if (existing != null) {
            throw IllegalArgumentException(
                "A rate entry already exists for $effectiveFrom. Edit that entry instead."
            )
        }
        dao.insertRate(
            DailyItemRateEntity(
                itemId = itemId,
                effectiveFrom = effectiveFrom,
                ratePerUnit = ratePerUnit,
                note = note.trim()
            )
        )
    }

    override suspend fun updateRate(
        id: Long,
        itemId: Long,
        effectiveFrom: LocalDate,
        ratePerUnit: Double,
        note: String
    ) {
        require(ratePerUnit > 0.0) { "Rate must be greater than 0." }
        val existing = dao.getRateByEffectiveDate(itemId, effectiveFrom)
        if (existing != null && existing.id != id) {
            throw IllegalArgumentException("Another rate entry already uses $effectiveFrom.")
        }
        dao.updateRate(
            DailyItemRateEntity(
                id = id,
                itemId = itemId,
                effectiveFrom = effectiveFrom,
                ratePerUnit = ratePerUnit,
                note = note.trim()
            )
        )
    }

    override suspend fun deleteRate(itemId: Long, rateId: Long) {
        database.withTransaction {
            if (dao.countRatesForItem(itemId) <= 1) {
                throw IllegalStateException("At least one base rate entry is required.")
            }
            dao.deleteRateById(rateId)
        }
    }

    companion object {
        const val DEFAULT_INITIAL_QTY = 1.0
        const val DEFAULT_INITIAL_RATE = 70.0
    }
}
