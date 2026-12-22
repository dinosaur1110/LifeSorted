package com.lifesorted.app.data.repository

import androidx.room.withTransaction
import com.lifesorted.app.data.local.LifeSortedDatabase
import com.lifesorted.app.domain.settings.DataCleanupSelection
import com.lifesorted.app.domain.settings.DataCountsSummary
import java.time.LocalDate

class DataCleanupRepository(
    private val database: LifeSortedDatabase,
    private val milkRepositoryImpl: MilkRepositoryImpl
) {
    private val billsDao = database.recurringExpenseDao()
    private val duesDao = database.personalDueDao()
    private val dailyDao = database.dailyEssentialDao()

    suspend fun getCountsSnapshot(): DataCountsSummary {
        return DataCountsSummary(
            oneTimeExpensesCount = billsDao.countOneTimeExpenses(),
            recurringBillsCount = billsDao.countRecurringExpenses(),
            pendingDuesCount = duesDao.countPending(),
            settledDuesCount = duesDao.countSettled(),
            dailyItemsCount = dailyDao.countAllItems(),
            dailyLogsAndSettlementsCount = dailyDao.countAllOverrides() + dailyDao.countAllSettlements()
        )
    }

    suspend fun cleanData(
        selection: DataCleanupSelection,
        today: LocalDate = LocalDate.now()
    ): String {
        require(selection.hasAnySelected) { "Select at least one category to clean." }

        database.withTransaction {
            if (selection.clearOneTimeExpenses && selection.clearRecurringBills) {
                billsDao.deleteAllPayments()
                billsDao.deleteAllExpenses()
            } else if (selection.clearOneTimeExpenses) {
                billsDao.deletePaymentsForOneTimeExpenses()
                billsDao.deleteAllOneTimeExpenses()
            } else if (selection.clearRecurringBills) {
                billsDao.deletePaymentsForRecurringExpenses()
                billsDao.deleteAllRecurringExpenses()
            }

            if (selection.clearAllDues) {
                duesDao.deleteAllDues()
            } else if (selection.clearSettledDuesOnly) {
                duesDao.deleteSettledDues()
            }

            if (selection.resetAllDailyTrackers) {
                dailyDao.deleteAllOverrides()
                dailyDao.deleteAllSettlements()
                dailyDao.deleteAllRates()
                dailyDao.deleteAllItems()
            } else if (selection.clearDailyLogsOnly) {
                dailyDao.deleteAllOverrides()
                dailyDao.deleteAllSettlements()
            }
        }

        if (selection.resetAllDailyTrackers) {
            milkRepositoryImpl.ensureSeeded(today)
        }

        return if (selection.isFullReset) {
            "All app data cleared for a fresh start."
        } else {
            "Cleaned: ${selection.selectedDescriptions().joinToString(", ")}."
        }
    }
}
