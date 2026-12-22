package com.lifesorted.app.data.local.bills.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lifesorted.app.domain.bills.model.ExpenseCategory
import com.lifesorted.app.domain.bills.model.RecurrenceFrequency
import com.lifesorted.app.domain.bills.model.RecurringExpense
import com.lifesorted.app.domain.bills.model.RecurringStatus
import java.time.LocalDate

@Entity(tableName = "recurring_expense")
data class RecurringExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val category: String,
    val amount: Double,
    val frequency: String,
    val startDate: LocalDate,
    val note: String = "",
    val status: String = RecurringStatus.ACTIVE.name,
    val pausedFromDate: LocalDate? = null,
    val stoppedOnDate: LocalDate? = null
)

fun RecurringExpenseEntity.toDomain(): RecurringExpense = RecurringExpense(
    id = id,
    title = title,
    category = runCatching { ExpenseCategory.valueOf(category) }
        .getOrDefault(ExpenseCategory.OTHER),
    amount = amount,
    frequency = runCatching { RecurrenceFrequency.valueOf(frequency) }
        .getOrDefault(RecurrenceFrequency.MONTHLY),
    startDate = startDate,
    note = note,
    status = runCatching { RecurringStatus.valueOf(status) }
        .getOrDefault(RecurringStatus.ACTIVE),
    pausedFromDate = pausedFromDate,
    stoppedOnDate = stoppedOnDate
)
