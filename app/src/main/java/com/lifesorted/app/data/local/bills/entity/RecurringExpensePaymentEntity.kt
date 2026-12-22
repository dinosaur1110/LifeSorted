package com.lifesorted.app.data.local.bills.entity

import androidx.room.Entity
import com.lifesorted.app.domain.bills.model.RecurringPaymentRecord
import java.time.LocalDate

@Entity(
    tableName = "recurring_expense_payment",
    primaryKeys = ["expenseId", "dueDate"]
)
data class RecurringExpensePaymentEntity(
    val expenseId: Long,
    val dueDate: LocalDate,
    val paidOnDate: LocalDate,
    val paidAmount: Double
)

fun RecurringExpensePaymentEntity.toDomain(): RecurringPaymentRecord = RecurringPaymentRecord(
    expenseId = expenseId,
    dueDate = dueDate,
    paidOnDate = paidOnDate,
    paidAmount = paidAmount
)
