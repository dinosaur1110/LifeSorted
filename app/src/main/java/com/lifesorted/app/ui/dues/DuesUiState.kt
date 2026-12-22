package com.lifesorted.app.ui.dues

import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.dues.model.DueStatusFilter
import com.lifesorted.app.domain.dues.model.DuesOverviewSummary
import java.math.BigDecimal

data class DuesUiState(
    val overview: DuesOverviewSummary = DuesOverviewSummary(
        totalOwedToMe = BigDecimal.ZERO,
        totalIOwe = BigDecimal.ZERO,
        netBalance = BigDecimal.ZERO,
        pendingCount = 0,
        settledCount = 0,
        dueOrOverdueCount = 0
    ),
    val visibleItems: List<DueItem> = emptyList(),
    val statusFilter: DueStatusFilter = DueStatusFilter.PENDING,
    val directionFilter: DueDirection? = null,
    val showAddDialog: Boolean = false,
    val editingItem: DueItem? = null,
    val snackbarMessage: String? = null
)
