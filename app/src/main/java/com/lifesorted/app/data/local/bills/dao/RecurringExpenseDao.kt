package com.lifesorted.app.data.local.bills.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.lifesorted.app.data.local.bills.entity.RecurringExpenseEntity
import com.lifesorted.app.data.local.bills.entity.RecurringExpensePaymentEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface RecurringExpenseDao {
    @Query("SELECT * FROM recurring_expense ORDER BY id DESC")
    fun observeAllExpenses(): Flow<List<RecurringExpenseEntity>>

    @Query("SELECT * FROM recurring_expense ORDER BY id DESC")
    suspend fun getAllExpenses(): List<RecurringExpenseEntity>

    @Query("SELECT * FROM recurring_expense WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RecurringExpenseEntity?

    @Insert
    suspend fun insertExpense(entity: RecurringExpenseEntity): Long

    @Update
    suspend fun updateExpense(entity: RecurringExpenseEntity)

    @Query(
        "UPDATE recurring_expense SET status = :status, pausedFromDate = :pausedFrom, stoppedOnDate = :stoppedOn WHERE id = :id"
    )
    suspend fun updateLifecycleStatus(
        id: Long,
        status: String,
        pausedFrom: LocalDate?,
        stoppedOn: LocalDate?
    )

    @Query("DELETE FROM recurring_expense WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("SELECT * FROM recurring_expense_payment ORDER BY dueDate DESC")
    fun observeAllPayments(): Flow<List<RecurringExpensePaymentEntity>>

    @Query("SELECT * FROM recurring_expense_payment ORDER BY dueDate DESC")
    suspend fun getAllPayments(): List<RecurringExpensePaymentEntity>

    @Upsert
    suspend fun upsertPayment(payment: RecurringExpensePaymentEntity)

    @Query(
        "DELETE FROM recurring_expense_payment WHERE expenseId = :expenseId AND dueDate = :dueDate"
    )
    suspend fun deletePayment(expenseId: Long, dueDate: LocalDate)

    @Query("DELETE FROM recurring_expense_payment WHERE expenseId = :expenseId")
    suspend fun deleteAllPaymentsForExpense(expenseId: Long)

    @Query("SELECT COUNT(*) FROM recurring_expense WHERE frequency = 'ONE_TIME'")
    suspend fun countOneTimeExpenses(): Int

    @Query("SELECT COUNT(*) FROM recurring_expense WHERE frequency != 'ONE_TIME'")
    suspend fun countRecurringExpenses(): Int

    @Query("DELETE FROM recurring_expense_payment WHERE expenseId IN (SELECT id FROM recurring_expense WHERE frequency = 'ONE_TIME')")
    suspend fun deletePaymentsForOneTimeExpenses()

    @Query("DELETE FROM recurring_expense WHERE frequency = 'ONE_TIME'")
    suspend fun deleteAllOneTimeExpenses()

    @Query("DELETE FROM recurring_expense_payment WHERE expenseId IN (SELECT id FROM recurring_expense WHERE frequency != 'ONE_TIME')")
    suspend fun deletePaymentsForRecurringExpenses()

    @Query("DELETE FROM recurring_expense WHERE frequency != 'ONE_TIME'")
    suspend fun deleteAllRecurringExpenses()

    @Query("DELETE FROM recurring_expense_payment")
    suspend fun deleteAllPayments()

    @Query("DELETE FROM recurring_expense")
    suspend fun deleteAllExpenses()
}
