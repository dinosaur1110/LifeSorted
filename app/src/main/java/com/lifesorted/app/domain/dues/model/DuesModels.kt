package com.lifesorted.app.domain.dues.model

import java.math.BigDecimal
import java.time.LocalDate

enum class DueDirection {
    /** Someone owes money to the user (receivable). */
    OWED_TO_ME,
    /** The user owes money to someone else (payable). */
    I_OWE
}

enum class DueStatusFilter {
    PENDING,
    SETTLED
}

data class DueItem(
    val id: Long = 0,
    val personName: String,
    val amount: Double,
    val direction: DueDirection,
    val note: String = "",
    val createdDate: LocalDate,
    val reminderDate: LocalDate? = null,
    val isSettled: Boolean = false,
    val settledOnDate: LocalDate? = null
)

data class DuesOverviewSummary(
    val totalOwedToMe: BigDecimal,
    val totalIOwe: BigDecimal,
    val netBalance: BigDecimal,
    val pendingCount: Int,
    val settledCount: Int,
    val dueOrOverdueCount: Int
)
