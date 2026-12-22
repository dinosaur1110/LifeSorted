package com.lifesorted.app.domain.dues.repository

import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface DuesRepository {
    fun observeAllDues(): Flow<List<DueItem>>
    suspend fun getPendingDuesSnapshot(): List<DueItem>

    suspend fun addDue(
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?,
        createdDate: LocalDate = LocalDate.now()
    ): Long

    suspend fun updateDue(
        id: Long,
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?
    )

    suspend fun markSettled(id: Long, settledOnDate: LocalDate = LocalDate.now())
    suspend fun reopenDue(id: Long)
    suspend fun snoozeReminder(id: Long, newReminderDate: LocalDate)
    suspend fun deleteDue(id: Long)
}
