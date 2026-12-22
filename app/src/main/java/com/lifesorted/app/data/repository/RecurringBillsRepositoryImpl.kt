package com.lifesorted.app.data.repository

import androidx.room.withTransaction
import com.lifesorted.app.data.local.LifeSortedDatabase
import com.lifesorted.app.data.local.bills.entity.RecurringExpenseEntity
import com.lifesorted.app.data.local.bills.entity.RecurringExpensePaymentEntity
import com.lifesorted.app.data.local.bills.entity.toDomain
import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import com.lifesorted.app.domain.bills.model.RecurringStatus
import com.lifesorted.app.domain.bills.repository.RecurringBillsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class RecurringBillsRepositoryImpl(
    private val database: LifeSortedDatabase
) : RecurringBillsRepository {

    private val dao = database.recurringExpenseDao()

    override fun observeAllExpenses(): Flow<List<RecurringExpense>> =
        dao.observeAllExpenses().map { list -> list.map(RecurringExpenseEntity::toDomain) }

    override fun observeAllPayments(): Flow<List<RecurringPaymentRecord>> =
        dao.observeAllPayments().map { list -> list.map(RecurringExpensePaymentEntity::toDomain) }

    override suspend fun getAllExpensesSnapshot(): List<RecurringExpense> =
        dao.getAllExpenses().map(RecurringExpenseEntity::toDomain)

    override suspend fun getAllPaymentsSnapshot(): List<RecurringPaymentRecord> =
        dao.getAllPayments().map(RecurringExpensePaymentEntity::toDomain)

    override suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String,
        markPaidImmediately: Boolean
    ): Long {
        val cleanTitle = title.trim().ifEmpty { category.defaultLabel }
        require(cleanTitle.isNotEmpty()) { "Expense name is required." }
        require(amount > 0.0) { "Amount must be greater than 0." }

        return database.withTransaction {
            val newId = dao.insertExpense(
                RecurringExpenseEntity(
                    title = cleanTitle,
                    category = category.name,
                    amount = amount,
                    frequency = frequency.name,
                    startDate = startDate,
                    note = note.trim(),
                    status = RecurringStatus.ACTIVE.name
                )
            )
            if (markPaidImmediately) {
                dao.upsertPayment(
                    RecurringExpensePaymentEntity(
                        expenseId = newId,
                        dueDate = startDate,
                        paidOnDate = LocalDate.now(),
                        paidAmount = amount
                    )
                )
            }
            newId
        }
    }

    override suspend fun updateExpense(
        id: Long,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String
    ) {
        val cleanTitle = title.trim().ifEmpty { category.defaultLabel }
        require(cleanTitle.isNotEmpty()) { "Expense name is required." }
        require(amount > 0.0) { "Amount must be greater than 0." }
        val existing = dao.getById(id) ?: return

        database.withTransaction {
            // If a one-time expense's date changed and its old date was paid, move payment to new date
            if (existing.startDate != startDate && frequency.isOneTime) {
                val oldPayments = dao.getAllPayments().filter {
                    it.expenseId == id && it.dueDate == existing.startDate
                }
                if (oldPayments.isNotEmpty()) {
                    dao.deletePayment(id, existing.startDate)
                    dao.upsertPayment(
                        RecurringExpensePaymentEntity(
                            expenseId = id,
                            dueDate = startDate,
                            paidOnDate = oldPayments.first().paidOnDate,
                            paidAmount = amount
                        )
                    )
                }
            }

            dao.updateExpense(
                existing.copy(
                    title = cleanTitle,
                    category = category.name,
                    amount = amount,
                    frequency = frequency.name,
                    startDate = startDate,
                    note = note.trim()
                )
            )
        }
    }

    override suspend fun pauseExpense(id: Long, pausedFromDate: LocalDate) {
        dao.updateLifecycleStatus(
            id = id,
            status = RecurringStatus.PAUSED.name,
            pausedFrom = pausedFromDate,
            stoppedOn = null
        )
    }

    override suspend fun stopExpense(id: Long, stoppedOnDate: LocalDate) {
        dao.updateLifecycleStatus(
            id = id,
            status = RecurringStatus.STOPPED.name,
            pausedFrom = null,
            stoppedOn = stoppedOnDate
        )
    }

    override suspend fun resumeExpense(id: Long) {
        dao.updateLifecycleStatus(
            id = id,
            status = RecurringStatus.ACTIVE.name,
            pausedFrom = null,
            stoppedOn = null
        )
    }

    override suspend fun deleteExpense(id: Long) {
        database.withTransaction {
            dao.deleteAllPaymentsForExpense(id)
            dao.deleteExpenseById(id)
        }
    }

    override suspend fun markOccurrencePaid(
        expenseId: Long,
        dueDate: LocalDate,
        paidAmount: Double,
        paidOnDate: LocalDate
    ) {
        dao.upsertPayment(
            RecurringExpensePaymentEntity(
                expenseId = expenseId,
                dueDate = dueDate,
                paidOnDate = paidOnDate,
                paidAmount = paidAmount.coerceAtLeast(0.0)
            )
        )
    }

    override suspend fun unmarkOccurrencePaid(expenseId: Long, dueDate: LocalDate) {
        dao.deletePayment(expenseId = expenseId, dueDate = dueDate)
    }
}
