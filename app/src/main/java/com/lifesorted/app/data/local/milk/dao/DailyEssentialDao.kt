package com.lifesorted.app.data.local.milk.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.lifesorted.app.data.local.milk.entity.DailyItemEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemOverrideEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemRateEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemSettlementEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyEssentialDao {
    // --- Daily Items ---
    @Query("SELECT * FROM daily_item WHERE isArchived = 0 ORDER BY id ASC")
    fun observeActiveItems(): Flow<List<DailyItemEntity>>

    @Query("SELECT * FROM daily_item ORDER BY id ASC")
    fun observeAllItems(): Flow<List<DailyItemEntity>>

    @Query("SELECT * FROM daily_item WHERE isArchived = 0 ORDER BY id ASC")
    suspend fun getActiveItems(): List<DailyItemEntity>

    @Query("SELECT * FROM daily_item WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): DailyItemEntity?

    @Query("SELECT COUNT(*) FROM daily_item")
    suspend fun countAllItems(): Int

    @Insert
    suspend fun insertItem(item: DailyItemEntity): Long

    @Update
    suspend fun updateItem(item: DailyItemEntity)

    @Query("DELETE FROM daily_item WHERE id = :itemId")
    suspend fun deleteItemById(itemId: Long)

    // --- Rates ---
    @Query("SELECT * FROM daily_item_rate WHERE itemId = :itemId ORDER BY effectiveFrom ASC")
    fun observeRatesForItem(itemId: Long): Flow<List<DailyItemRateEntity>>

    @Query("SELECT * FROM daily_item_rate ORDER BY itemId ASC, effectiveFrom ASC")
    fun observeAllRates(): Flow<List<DailyItemRateEntity>>

    @Query("SELECT * FROM daily_item_rate WHERE itemId = :itemId ORDER BY effectiveFrom ASC")
    suspend fun getRatesForItem(itemId: Long): List<DailyItemRateEntity>

    @Query("SELECT * FROM daily_item_rate ORDER BY itemId ASC, effectiveFrom ASC")
    suspend fun getAllRates(): List<DailyItemRateEntity>

    @Query(
        "SELECT * FROM daily_item_rate WHERE itemId = :itemId AND effectiveFrom = :date LIMIT 1"
    )
    suspend fun getRateByEffectiveDate(itemId: Long, date: LocalDate): DailyItemRateEntity?

    @Query("SELECT COUNT(*) FROM daily_item_rate WHERE itemId = :itemId")
    suspend fun countRatesForItem(itemId: Long): Int

    @Insert
    suspend fun insertRate(rate: DailyItemRateEntity): Long

    @Update
    suspend fun updateRate(rate: DailyItemRateEntity)

    @Query("DELETE FROM daily_item_rate WHERE id = :rateId")
    suspend fun deleteRateById(rateId: Long)

    @Query("DELETE FROM daily_item_rate WHERE itemId = :itemId")
    suspend fun deleteAllRatesForItem(itemId: Long)

    // --- Overrides ---
    @Query(
        "SELECT * FROM daily_item_override WHERE itemId = :itemId AND date BETWEEN :startDate AND :endDate ORDER BY date ASC"
    )
    fun observeOverridesInRange(
        itemId: Long,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<DailyItemOverrideEntity>>

    @Query("SELECT * FROM daily_item_override ORDER BY itemId ASC, date ASC")
    fun observeAllOverrides(): Flow<List<DailyItemOverrideEntity>>

    @Query(
        "SELECT * FROM daily_item_override WHERE itemId = :itemId AND date BETWEEN :startDate AND :endDate ORDER BY date ASC"
    )
    suspend fun getOverridesInRange(
        itemId: Long,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<DailyItemOverrideEntity>

    @Query("SELECT * FROM daily_item_override ORDER BY itemId ASC, date ASC")
    suspend fun getAllOverrides(): List<DailyItemOverrideEntity>

    @Upsert
    suspend fun upsertOverride(override: DailyItemOverrideEntity)

    @Query("DELETE FROM daily_item_override WHERE itemId = :itemId AND date = :date")
    suspend fun deleteOverride(itemId: Long, date: LocalDate)

    @Query("DELETE FROM daily_item_override WHERE itemId = :itemId")
    suspend fun deleteAllOverridesForItem(itemId: Long)

    // --- Settlements ---
    @Query(
        "SELECT * FROM daily_item_settlement WHERE itemId = :itemId AND cycleStartDate = :cycleStartDate LIMIT 1"
    )
    fun observeSettlement(itemId: Long, cycleStartDate: LocalDate): Flow<DailyItemSettlementEntity?>

    @Query("SELECT * FROM daily_item_settlement")
    fun observeAllSettlements(): Flow<List<DailyItemSettlementEntity>>

    @Query(
        "SELECT * FROM daily_item_settlement WHERE itemId = :itemId AND cycleStartDate = :cycleStartDate LIMIT 1"
    )
    suspend fun getSettlement(itemId: Long, cycleStartDate: LocalDate): DailyItemSettlementEntity?

    @Query("SELECT * FROM daily_item_settlement")
    suspend fun getAllSettlements(): List<DailyItemSettlementEntity>

    @Upsert
    suspend fun upsertSettlement(settlement: DailyItemSettlementEntity)

    @Query(
        "DELETE FROM daily_item_settlement WHERE itemId = :itemId AND cycleStartDate = :cycleStartDate"
    )
    suspend fun deleteSettlement(itemId: Long, cycleStartDate: LocalDate)

    @Query("SELECT * FROM daily_item_override WHERE itemId = :itemId ORDER BY date ASC")
    fun observeAllOverridesForItem(itemId: Long): Flow<List<DailyItemOverrideEntity>>

    @Query("SELECT * FROM daily_item_override WHERE itemId = :itemId ORDER BY date ASC")
    suspend fun getAllOverridesForItem(itemId: Long): List<DailyItemOverrideEntity>

    @Query("SELECT * FROM daily_item_settlement WHERE itemId = :itemId")
    fun observeSettlementsForItem(itemId: Long): Flow<List<DailyItemSettlementEntity>>

    @Query("SELECT * FROM daily_item_settlement WHERE itemId = :itemId")
    suspend fun getSettlementsForItem(itemId: Long): List<DailyItemSettlementEntity>

    @Query("DELETE FROM daily_item_override")
    suspend fun deleteAllOverrides()

    @Query("DELETE FROM daily_item_settlement")
    suspend fun deleteAllSettlements()

    @Query("DELETE FROM daily_item_rate")
    suspend fun deleteAllRates()

    @Query("DELETE FROM daily_item")
    suspend fun deleteAllItems()

    @Query("SELECT COUNT(*) FROM daily_item_override")
    suspend fun countAllOverrides(): Int

    @Query("SELECT COUNT(*) FROM daily_item_settlement")
    suspend fun countAllSettlements(): Int

    @Query("DELETE FROM daily_item_settlement WHERE itemId = :itemId")
    suspend fun deleteAllSettlementsForItem(itemId: Long)
}
