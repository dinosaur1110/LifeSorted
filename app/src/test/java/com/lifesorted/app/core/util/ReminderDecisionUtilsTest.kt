package com.lifesorted.app.core.util

import com.lifesorted.app.domain.dues.model.DueDirection
import com.lifesorted.app.domain.dues.model.DueItem
import com.lifesorted.app.domain.milk.model.CycleSettlementInfo
import com.lifesorted.app.domain.milk.model.MilkConfigModel
import com.lifesorted.app.domain.milk.model.RateEntry
import com.lifesorted.app.domain.milk.util.MilkCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class ReminderDecisionUtilsTest {

    private val config = MilkConfigModel(
        startDate = LocalDate.of(2026, 12, 8),
        defaultQuantityKg = 1.0,
        billingCycleDay = 8,
        isSetupComplete = true
    )
    private val cycle = BillingCycleUtils.buildCycle(YearMonth.of(2026, 12), cycleStartDay = 8)
    private val rates = listOf(
        RateEntry(id = 1, effectiveFrom = LocalDate.of(2026, 12, 8), ratePerKg = 70.0)
    )

    @Test
    fun evaluateCycleEndReminder_firesOnLastDayOfUnsettledCycle() {
        val lastDay = LocalDate.of(2027, 1, 7)
        val summary = MilkCalculator.calculateCycle(
            cycle = cycle,
            config = config,
            rates = rates,
            overrides = emptyList(),
            asOfDate = lastDay
        )

        val reminder = ReminderDecisionUtils.evaluateCycleEndReminder(
            summary = summary,
            today = lastDay,
            isSetupComplete = true,
            remindersEnabled = true,
            lastNotifiedCycleKey = null
        )

        assertNotNull(reminder)
        assertEquals("Milk settlement due tomorrow", reminder?.title)
        assertTrue(reminder!!.body.contains("8 Dec 2026 – 7 Jan 2027"))
        assertTrue(reminder.body.contains("31 kg"))
        assertTrue(reminder.body.contains("₹2,170"))
        assertEquals("2026-12-08", reminder.dedupeKey)
    }

    @Test
    fun evaluateCycleEndReminder_skipsWhenMidCycleOrAlreadySettledOrAlreadyNotified() {
        val midDay = LocalDate.of(2026, 12, 21)
        val midSummary = MilkCalculator.calculateCycle(
            cycle = cycle,
            config = config,
            rates = rates,
            overrides = emptyList(),
            asOfDate = midDay
        )
        assertNull(
            ReminderDecisionUtils.evaluateCycleEndReminder(
                summary = midSummary,
                today = midDay,
                isSetupComplete = true,
                remindersEnabled = true,
                lastNotifiedCycleKey = null
            )
        )

        val lastDay = LocalDate.of(2027, 1, 7)
        val settledSummary = MilkCalculator.calculateCycle(
            cycle = cycle,
            config = config,
            rates = rates,
            overrides = emptyList(),
            asOfDate = lastDay,
            settlement = CycleSettlementInfo(
                cycleStartDate = cycle.startDate,
                cycleEndDate = cycle.endDate,
                settledOnDate = lastDay,
                settledAmount = 2170.0
            )
        )
        assertNull(
            ReminderDecisionUtils.evaluateCycleEndReminder(
                summary = settledSummary,
                today = lastDay,
                isSetupComplete = true,
                remindersEnabled = true,
                lastNotifiedCycleKey = null
            )
        )

        val unsettledLastDaySummary = settledSummary.copy(settlement = null)
        assertNull(
            ReminderDecisionUtils.evaluateCycleEndReminder(
                summary = unsettledLastDaySummary,
                today = lastDay,
                isSetupComplete = true,
                remindersEnabled = true,
                lastNotifiedCycleKey = "2026-12-08"
            )
        )
    }

    @Test
    fun evaluateDueReminders_firesOnReminderDateAndReNotifiesAfterSnooze() {
        val today = LocalDate.of(2026, 12, 25)
        val items = listOf(
            DueItem(
                id = 10,
                personName = "Rahul",
                amount = 2500.0,
                direction = DueDirection.OWED_TO_ME,
                note = "Dinner split",
                createdDate = LocalDate.of(2026, 12, 20),
                reminderDate = LocalDate.of(2026, 12, 25)
            ),
            DueItem(
                id = 11,
                personName = "Aman",
                amount = 1200.0,
                direction = DueDirection.I_OWE,
                note = "Cab",
                createdDate = LocalDate.of(2026, 12, 20),
                reminderDate = LocalDate.of(2026, 12, 28) // Future — should not fire today
            )
        )

        val reminders = ReminderDecisionUtils.evaluateDueReminders(
            pendingDues = items,
            today = today,
            remindersEnabled = true,
            notifiedDueKeys = emptySet()
        )
        assertEquals(1, reminders.size)
        assertTrue(reminders[0].title.contains("Rahul owes you ₹2,500"))
        assertEquals("10:2026-12-25", reminders[0].dedupeKey)

        // Already notified for 10:2026-12-25 -> skipped
        assertTrue(
            ReminderDecisionUtils.evaluateDueReminders(
                pendingDues = items,
                today = today,
                remindersEnabled = true,
                notifiedDueKeys = setOf("10:2026-12-25")
            ).isEmpty()
        )

        // Snoozed to 2026-12-28 -> fires cleanly on 2026-12-28!
        val snoozed = items[0].copy(reminderDate = LocalDate.of(2026, 12, 28))
        val snoozedReminders = ReminderDecisionUtils.evaluateDueReminders(
            pendingDues = listOf(snoozed),
            today = LocalDate.of(2026, 12, 28),
            remindersEnabled = true,
            notifiedDueKeys = setOf("10:2026-12-25")
        )
        assertEquals(1, snoozedReminders.size)
        assertEquals("10:2026-12-28", snoozedReminders[0].dedupeKey)
    }

    @Test
    fun computeDelayMillisUntilNextHour_targetsSameEveningOrNextEvening() {
        val afternoon = LocalDateTime.of(2026, 12, 21, 14, 0)
        assertEquals(
            6L * 60 * 60 * 1000,
            ReminderDecisionUtils.computeDelayMillisUntilNextHour(afternoon, 20)
        )

        val night = LocalDateTime.of(2026, 12, 21, 21, 0)
        assertEquals(
            23L * 60 * 60 * 1000,
            ReminderDecisionUtils.computeDelayMillisUntilNextHour(night, 20)
        )
    }
}
