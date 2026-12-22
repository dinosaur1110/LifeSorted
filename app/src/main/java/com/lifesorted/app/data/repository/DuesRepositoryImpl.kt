package com.lifesorted.app.data.repository

import com.lifesorted.app.data.local.LifeSortedDatabase
import com.lifesorted.app.data.local.dues.entity.PersonalDueEntity
import com.lifesorted.app.data.local.dues.entity.toDomain
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.dues.repository.DuesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class DuesRepositoryImpl(
    database: LifeSortedDatabase
) : DuesRepository {

    private val dao = database.personalDueDao()

    override fun observeAllDues(): Flow<List<DueItem>> =
        dao.observeAll().map { list -> list.map(PersonalDueEntity::toDomain) }

    override suspend fun getPendingDuesSnapshot(): List<DueItem> =
        dao.getPending().map(PersonalDueEntity::toDomain)

    override suspend fun addDue(
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?,
        createdDate: LocalDate
    ): Long {
        val cleanName = personName.trim()
        require(cleanName.isNotEmpty()) { "Person name is required." }
        require(amount > 0.0) { "Amount must be greater than 0." }

        return dao.insert(
            PersonalDueEntity(
                personName = cleanName,
                amount = amount,
                direction = direction.name,
                note = note.trim(),
                createdDate = createdDate,
                reminderDate = reminderDate,
                isSettled = false,
                settledOnDate = null
            )
        )
    }

    override suspend fun updateDue(
        id: Long,
        personName: String,
        amount: Double,
        direction: DueDirection,
        note: String,
        reminderDate: LocalDate?
    ) {
        val cleanName = personName.trim()
        require(cleanName.isNotEmpty()) { "Person name is required." }
        require(amount > 0.0) { "Amount must be greater than 0." }
        val existing = dao.getById(id) ?: return

        dao.update(
            existing.copy(
                personName = cleanName,
                amount = amount,
                direction = direction.name,
                note = note.trim(),
                reminderDate = reminderDate
            )
        )
    }

    override suspend fun markSettled(id: Long, settledOnDate: LocalDate) {
        dao.markSettled(id = id, settledOnDate = settledOnDate)
    }

    override suspend fun reopenDue(id: Long) {
        dao.reopen(id = id)
    }

    override suspend fun snoozeReminder(id: Long, newReminderDate: LocalDate) {
        dao.updateReminderDate(id = id, newReminderDate = newReminderDate)
    }

    override suspend fun deleteDue(id: Long) {
        dao.deleteById(id = id)
    }
}
