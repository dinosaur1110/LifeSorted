package com.lifesorted.app.domain.bills.repository

import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface RecurringBillsRepository {
    fun observeAllExpenses(): Flow<List<RecurringExpense>>
    fun observeAllPayments(): Flow<List<RecurringPaymentRecord>>

    suspend fun getAllExpensesSnapshot(): List<RecurringExpense>
    suspend fun getAllPaymentsSnapshot(): List<RecurringPaymentRecord>

    suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String,
        markPaidImmediately: Boolean = false
    ): Long

    suspend fun updateExpense(
        id: Long,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        note: String
    )

    suspend fun pauseExpense(id: Long, pausedFromDate: LocalDate = LocalDate.now())
    suspend fun stopExpense(id: Long, stoppedOnDate: LocalDate = LocalDate.now())
    suspend fun resumeExpense(id: Long)
    suspend fun deleteExpense(id: Long)

    suspend fun markOccurrencePaid(
        expenseId: Long,
        dueDate: LocalDate,
        paidAmount: Double,
        paidOnDate: LocalDate = LocalDate.now()
    )

    suspend fun unmarkOccurrencePaid(expenseId: Long, dueDate: LocalDate)
}
