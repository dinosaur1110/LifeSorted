package com.lifesorted.app.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lifesorted.app.LifeSortedApp
import com.lifesorted.app.core.util.BillingCycleUtils
import com.lifesorted.app.core.util.ReminderDecisionUtils
import com.lifesorted.app.domain.milk.util.MilkCalculator
import java.time.LocalDate

/**
 * Offline periodic background worker evaluating reminders across all active Daily Essential
 * items, Personal Dues, and Recurring/One-Time Household Bills.
 */
class BillingReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? LifeSortedApp)?.container ?: return Result.success()
        val reminderPrefs = container.reminderPreferences
        val remindersEnabled = reminderPrefs.isRemindersEnabled()
        if (!remindersEnabled) return Result.success()

        val modules = container.modulePreferences.getSnapshot()
        val today = LocalDate.now()
        val notifiedKeys = reminderPrefs.getNotifiedDueKeys()
        val newlyPostedKeys = mutableListOf<String>()

        // 1. All active Daily Essential items cycle-end reminders
        if (modules.isDailyEnabled) {
            val milkRepo = container.milkRepository
            val legacyLastKey = reminderPrefs.getLastNotifiedCycleKey()
            for (item in milkRepo.getActiveItemsSnapshot()) {
                if (item.isSessionPack) {
                    val packs = com.lifesorted.app.domain.milk.util.SessionPackCalculator.calculateAllPacks(
                        config = item,
                        rates = milkRepo.getRatesForItemSnapshot(item.id),
                        allOverrides = milkRepo.getAllOverridesForItemSnapshot(item.id),
                        settlements = milkRepo.getAllSettlementsSnapshot().filter { it.itemId == item.id },
                        asOfDate = today
                    )
                    val completedToday = packs.firstOrNull {
                        it.isComplete && !it.isSettled && it.completedOnDate == today
                    }
                    if (completedToday != null) {
                        val key = "pack:${item.id}:${completedToday.packNumber}"
                        if (key !in notifiedKeys) {
                            val msg = com.lifesorted.app.core.util.ReminderMessage(
                                notificationId = 1500 + (item.id % 400).toInt(),
                                title = "${item.name} Pack #${completedToday.packNumber} completed",
                                body = "All ${completedToday.packSize} classes are done (${com.lifesorted.app.core.util.Formatters.formatRupees(completedToday.packFee)} due). Tap to review or share summary.",
                                dedupeKey = key
                            )
                            if (NotificationHelper.postBillingReminder(applicationContext, msg)) {
                                newlyPostedKeys.add(key)
                            }
                        }
                    }
                    continue
                }
                val currentCycle = BillingCycleUtils.currentCycle(today, item.billingCycleDay)
                val rates = milkRepo.getRatesForItemSnapshot(item.id)
                val overrides = milkRepo.getOverridesInRangeSnapshot(
                    itemId = item.id,
                    startDate = currentCycle.startDate,
                    endDate = currentCycle.endDate
                )
                val settlement = milkRepo.getSettlementSnapshot(item.id, currentCycle.startDate)

                val summary = MilkCalculator.calculateCycle(
                    cycle = currentCycle,
                    config = item,
                    rates = rates,
                    overrides = overrides,
                    asOfDate = today,
                    settlement = settlement
                )

                val expectedKey = if (item.id == 1L) {
                    currentCycle.startDate.toString()
                } else {
                    "daily:${item.id}:${currentCycle.startDate}"
                }
                val alreadyNotified = if (expectedKey in notifiedKeys || legacyLastKey == expectedKey) {
                    expectedKey
                } else {
                    null
                }

                val reminder = ReminderDecisionUtils.evaluateCycleEndReminder(
                    summary = summary,
                    today = today,
                    isSetupComplete = item.isSetupComplete,
                    remindersEnabled = remindersEnabled,
                    lastNotifiedCycleKey = alreadyNotified,
                    itemName = item.name,
                    unitLabel = item.unit,
                    itemId = item.id
                )
                if (reminder != null &&
                    NotificationHelper.postBillingReminder(applicationContext, reminder)
                ) {
                    newlyPostedKeys.add(reminder.dedupeKey)
                }
            }
        }

        // 2. Personal Dues scheduled reminder-date notifications
        if (modules.isDuesEnabled) {
            val pendingDues = container.duesRepository.getPendingDuesSnapshot()
            val dueReminders = ReminderDecisionUtils.evaluateDueReminders(
                pendingDues = pendingDues,
                today = today,
                remindersEnabled = remindersEnabled,
                notifiedDueKeys = notifiedKeys
            )
            for (reminder in dueReminders) {
                if (NotificationHelper.postBillingReminder(applicationContext, reminder)) {
                    newlyPostedKeys.add(reminder.dedupeKey)
                }
            }
        }

        // 3. Household Bills & Scheduled One-Time Expenses due tomorrow or today
        if (modules.isBillsEnabled) {
            val billsRepo = container.recurringBillsRepository
            val billReminders = ReminderDecisionUtils.evaluateRecurringBillReminders(
                expenses = billsRepo.getAllExpensesSnapshot(),
                payments = billsRepo.getAllPaymentsSnapshot(),
                today = today,
                remindersEnabled = remindersEnabled,
                notifiedKeys = notifiedKeys
            )
            for (reminder in billReminders) {
                if (NotificationHelper.postBillingReminder(applicationContext, reminder)) {
                    newlyPostedKeys.add(reminder.dedupeKey)
                }
            }
        }

        reminderPrefs.addNotifiedDueKeys(newlyPostedKeys)
        return Result.success()
    }
}
