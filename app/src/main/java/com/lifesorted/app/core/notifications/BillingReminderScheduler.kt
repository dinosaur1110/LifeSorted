package com.lifesorted.app.core.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.lifesorted.app.core.util.ReminderDecisionUtils
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object BillingReminderScheduler {

    private const val PERIODIC_WORK_NAME = "lifesorted_daily_billing_reminder"
    private const val IMMEDIATE_WORK_NAME = "lifesorted_immediate_reminder_check"

    fun syncSchedule(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }

        val initialDelayMillis = ReminderDecisionUtils.computeDelayMillisUntilNextHour(
            now = LocalDateTime.now(),
            targetHour = ReminderDecisionUtils.DEFAULT_REMINDER_HOUR
        )

        val request = PeriodicWorkRequestBuilder<BillingReminderWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /** Runs an immediate check when a due entry's reminder date is set to today. */
    fun triggerImmediateCheck(context: Context) {
        val workManager = WorkManager.getInstance(context)
        val oneShot = OneTimeWorkRequestBuilder<BillingReminderWorker>().build()
        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneShot
        )
    }
}
