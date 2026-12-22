package com.lifesorted.app.data.local.dues.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import java.time.LocalDate

@Entity(tableName = "personal_due")
data class PersonalDueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val personName: String,
    val amount: Double,
    val direction: String,
    val note: String = "",
    val createdDate: LocalDate,
    val reminderDate: LocalDate? = null,
    val isSettled: Boolean = false,
    val settledOnDate: LocalDate? = null
)

fun PersonalDueEntity.toDomain(): DueItem = DueItem(
    id = id,
    personName = personName,
    amount = amount,
    direction = runCatching { DueDirection.valueOf(direction) }
        .getOrDefault(DueDirection.OWED_TO_ME),
    note = note,
    createdDate = createdDate,
    reminderDate = reminderDate,
    isSettled = isSettled,
    settledOnDate = settledOnDate
)
