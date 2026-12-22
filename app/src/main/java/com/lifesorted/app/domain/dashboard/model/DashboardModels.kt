package com.lifesorted.app.domain.dashboard.model

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

enum class DashboardHorizon(val label: String, val monthsCount: Int) {
    MONTHLY("Monthly", 1),
    QUARTERLY("Quarterly", 3),
    BI_ANNUAL("Bi-Annual", 6),
    YEARLY("Yearly", 12)
}

data class DashboardWindow(
    val horizon: DashboardHorizon,
    val startMonth: YearMonth,
    val endMonth: YearMonth,
    val startDate: LocalDate,
    val endDate: LocalDate
)

data class ExpenseBreakdownSlice(
    val key: String,
    val label: String,
    val subtitle: String,
    val amount: BigDecimal,
    val shareFraction: Float
)

data class ExpenseDashboardSummary(
    val window: DashboardWindow,
    val totalExpense: BigDecimal,
    val monthlyAverage: BigDecimal,
    val milkTotal: BigDecimal,
    val recurringBillsTotal: BigDecimal,
    val oneTimeExpensesTotal: BigDecimal,
    val paidTotal: BigDecimal,
    val pendingTotal: BigDecimal,
    val slices: List<ExpenseBreakdownSlice>
)
