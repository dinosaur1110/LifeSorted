package com.lifesorted.app.data.local.dues.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.lifesorted.app.data.local.dues.entity.PersonalDueEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PersonalDueDao {
    @Query("SELECT * FROM personal_due ORDER BY id DESC")
    fun observeAll(): Flow<List<PersonalDueEntity>>

    @Query("SELECT * FROM personal_due WHERE isSettled = 0 ORDER BY id DESC")
    suspend fun getPending(): List<PersonalDueEntity>

    @Query("SELECT * FROM personal_due WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PersonalDueEntity?

    @Insert
    suspend fun insert(entity: PersonalDueEntity): Long

    @Update
    suspend fun update(entity: PersonalDueEntity)

    @Query(
        "UPDATE personal_due SET isSettled = 1, settledOnDate = :settledOnDate WHERE id = :id"
    )
    suspend fun markSettled(id: Long, settledOnDate: LocalDate)

    @Query(
        "UPDATE personal_due SET isSettled = 0, settledOnDate = NULL WHERE id = :id"
    )
    suspend fun reopen(id: Long)

    @Query(
        "UPDATE personal_due SET reminderDate = :newReminderDate WHERE id = :id"
    )
    suspend fun updateReminderDate(id: Long, newReminderDate: LocalDate?)

    @Query("DELETE FROM personal_due WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM personal_due WHERE isSettled = 0")
    suspend fun countPending(): Int

    @Query("SELECT COUNT(*) FROM personal_due WHERE isSettled = 1")
    suspend fun countSettled(): Int

    @Query("DELETE FROM personal_due WHERE isSettled = 1")
    suspend fun deleteSettledDues()

    @Query("DELETE FROM personal_due")
    suspend fun deleteAllDues()
}
