package com.lifesorted.app.di

import android.content.Context
import com.lifesorted.app.appfunctions.LifeSortedAppFunctionsHandler
import com.lifesorted.app.data.local.LifeSortedDatabase
import com.lifesorted.app.data.preferences.ModulePreferences
import com.lifesorted.app.data.preferences.ReminderPreferences
import com.lifesorted.app.data.preferences.ThemePreferences
import com.lifesorted.app.data.repository.DataCleanupRepository
import com.lifesorted.app.data.repository.DuesRepositoryImpl
import com.lifesorted.app.data.repository.MilkRepositoryImpl
import com.lifesorted.app.data.repository.RecurringBillsRepositoryImpl
import com.lifesorted.app.domain.bills.repository.RecurringBillsRepository
import com.lifesorted.app.domain.dues.repository.DuesRepository
import com.lifesorted.app.domain.milk.repository.MilkRepository

class AppContainer(context: Context) {
    private val database: LifeSortedDatabase = LifeSortedDatabase.getInstance(context)

    val themePreferences: ThemePreferences = ThemePreferences(context)
    val reminderPreferences: ReminderPreferences = ReminderPreferences(context)
    val modulePreferences: ModulePreferences = ModulePreferences(context)

    val milkRepositoryImpl: MilkRepositoryImpl = MilkRepositoryImpl(database, modulePreferences)
    val milkRepository: MilkRepository = milkRepositoryImpl

    val duesRepository: DuesRepository = DuesRepositoryImpl(database)
    val recurringBillsRepository: RecurringBillsRepository = RecurringBillsRepositoryImpl(database)
    val dataCleanupRepository: DataCleanupRepository = DataCleanupRepository(database, milkRepositoryImpl)

    val appFunctionsHandler: LifeSortedAppFunctionsHandler = LifeSortedAppFunctionsHandler(
        milkRepository = milkRepository,
        billsRepository = recurringBillsRepository,
        duesRepository = duesRepository
    )
}
