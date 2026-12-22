package com.lifesorted.app

import android.app.Application
import com.lifesorted.app.core.notifications.BillingReminderScheduler
import com.lifesorted.app.core.notifications.NotificationHelper
import com.lifesorted.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LifeSortedApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannelsCreated(this)
        appScope.launch {
            val enabled = container.reminderPreferences.isRemindersEnabled()
            BillingReminderScheduler.syncSchedule(this@LifeSortedApp, enabled)
        }
    }
}
