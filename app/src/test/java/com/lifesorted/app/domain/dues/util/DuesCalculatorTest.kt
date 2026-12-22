package com.lifesorted.app.domain.dues.util

import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.dues.model.DueStatusFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class DuesCalculatorTest {

    @Test
    fun summarize_computesOwedToMeIOweNetBalanceAndOverdueCount() {
        val today = LocalDate.of(2026, 12, 21)
        val items = listOf(
            DueItem(
                id = 1,
                personName = "Rahul",
                amount = 2500.50,
                direction = DueDirection.OWED_TO_ME,
                note = "Dinner",
                createdDate = today.minusDays(3),
                reminderDate = today // Due today
            ),
            DueItem(
                id = 2,
                personName = "Priya",
                amount = 500.0,
                direction = DueDirection.OWED_TO_ME,
                createdDate = today.minusDays(1),
                reminderDate = today.plusDays(4)
            ),
            DueItem(
                id = 3,
                personName = "Aman",
                amount = 1200.0,
                direction = DueDirection.I_OWE,
                note = "Tickets",
                createdDate = today.minusDays(2),
                reminderDate = today.minusDays(1) // Overdue
            ),
            DueItem(
                id = 4,
                personName = "Old Settled",
                amount = 9000.0,
                direction = DueDirection.OWED_TO_ME,
                createdDate = today.minusDays(10),
                isSettled = true,
                settledOnDate = today.minusDays(5)
            )
        )

        val summary = DuesCalculator.summarize(items, today)

        assertEquals(0, summary.totalOwedToMe.compareTo(BigDecimal("3000.50")))
        assertEquals(0, summary.totalIOwe.compareTo(BigDecimal("1200.00")))
        assertEquals(0, summary.netBalance.compareTo(BigDecimal("1800.50")))
        assertEquals(3, summary.pendingCount)
        assertEquals(1, summary.settledCount)
        assertEquals(2, summary.dueOrOverdueCount)

        // Pending filter orders earliest reminder dates first (Aman Dec 20, Rahul Dec 21, Priya Dec 25)
        val pendingOrdered = DuesCalculator.filterAndSort(
            items = items,
            statusFilter = DueStatusFilter.PENDING,
            directionFilter = null
        )
        assertEquals(listOf(3L, 1L, 2L), pendingOrdered.map { it.id })

        val message = DuesMessageFormatter.formatWhatsAppMessage(items[0])
        assertTrue(message.contains("Rahul"))
        assertTrue(message.contains("₹2,500.50"))
        assertTrue(message.contains("Dinner"))
    }
}
