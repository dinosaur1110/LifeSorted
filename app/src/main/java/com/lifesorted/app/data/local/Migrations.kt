package com.lifesorted.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit non-destructive Room migrations so user data is always preserved across updates.
 */
object Migrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `milk_config` ADD COLUMN `billingCycleDay` INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `milk_cycle_settlement` (
                    `cycleStartDate` TEXT NOT NULL,
                    `cycleEndDate` TEXT NOT NULL,
                    `settledOnDate` TEXT NOT NULL,
                    `settledAmount` REAL NOT NULL,
                    PRIMARY KEY(`cycleStartDate`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `personal_due` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `personName` TEXT NOT NULL,
                    `amount` REAL NOT NULL,
                    `direction` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdDate` TEXT NOT NULL,
                    `reminderDate` TEXT,
                    `isSettled` INTEGER NOT NULL,
                    `settledOnDate` TEXT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_expense` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `category` TEXT NOT NULL,
                    `amount` REAL NOT NULL,
                    `frequency` TEXT NOT NULL,
                    `startDate` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `pausedFromDate` TEXT,
                    `stoppedOnDate` TEXT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_expense_payment` (
                    `expenseId` INTEGER NOT NULL,
                    `dueDate` TEXT NOT NULL,
                    `paidOnDate` TEXT NOT NULL,
                    `paidAmount` REAL NOT NULL,
                    PRIMARY KEY(`expenseId`, `dueDate`)
                )
                """.trimIndent()
            )
        }
    }

    /**
     * Migrates v2 single-item Milk tables into v3 multi-item Daily Essential tables
     * (`daily_item`, `daily_item_rate`, `daily_item_override`, `daily_item_settlement`),
     * copying 100% of existing user data into item #1 with zero data loss.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `daily_item` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `unit` TEXT NOT NULL,
                    `startDate` TEXT NOT NULL,
                    `defaultQuantity` REAL NOT NULL,
                    `billingCycleDay` INTEGER NOT NULL,
                    `isSetupComplete` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `daily_item` (`id`, `name`, `unit`, `startDate`, `defaultQuantity`, `billingCycleDay`, `isSetupComplete`, `isArchived`)
                SELECT `id`, 'Milk', 'kg', `startDate`, `defaultQuantityKg`, `billingCycleDay`, `isSetupComplete`, 0
                FROM `milk_config`
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `daily_item_rate` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `itemId` INTEGER NOT NULL,
                    `effectiveFrom` TEXT NOT NULL,
                    `ratePerUnit` REAL NOT NULL,
                    `note` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_item_rate_itemId_effectiveFrom` ON `daily_item_rate` (`itemId`, `effectiveFrom`)"
            )
            db.execSQL(
                """
                INSERT INTO `daily_item_rate` (`id`, `itemId`, `effectiveFrom`, `ratePerUnit`, `note`)
                SELECT `id`, 1, `effectiveFrom`, `ratePerKg`, `note` FROM `rate_history`
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `daily_item_override` (
                    `itemId` INTEGER NOT NULL,
                    `date` TEXT NOT NULL,
                    `quantity` REAL NOT NULL,
                    PRIMARY KEY(`itemId`, `date`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `daily_item_override` (`itemId`, `date`, `quantity`)
                SELECT 1, `date`, `quantityKg` FROM `daily_milk_override`
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `daily_item_settlement` (
                    `itemId` INTEGER NOT NULL,
                    `cycleStartDate` TEXT NOT NULL,
                    `cycleEndDate` TEXT NOT NULL,
                    `settledOnDate` TEXT NOT NULL,
                    `settledAmount` REAL NOT NULL,
                    PRIMARY KEY(`itemId`, `cycleStartDate`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `daily_item_settlement` (`itemId`, `cycleStartDate`, `cycleEndDate`, `settledOnDate`, `settledAmount`)
                SELECT 1, `cycleStartDate`, `cycleEndDate`, `settledOnDate`, `settledAmount` FROM `milk_cycle_settlement`
                """.trimIndent()
            )

            db.execSQL("DROP TABLE IF EXISTS `milk_config`")
            db.execSQL("DROP TABLE IF EXISTS `rate_history`")
            db.execSQL("DROP TABLE IF EXISTS `daily_milk_override`")
            db.execSQL("DROP TABLE IF EXISTS `milk_cycle_settlement`")
        }
    }

    /**
     * Upgrades v3 multi-item Daily tables to v4 supporting Class / Session Pack mode
     * (alternate-day weekday schedules, N-class pack rules, and Skip [Paid] vs Instructor Off [Free])
     * with 100% zero data loss for existing Daily items.
     */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `daily_item` ADD COLUMN `trackingMode` TEXT NOT NULL DEFAULT 'QUANTITY'"
            )
            db.execSQL(
                "ALTER TABLE `daily_item` ADD COLUMN `scheduledDaysMask` INTEGER NOT NULL DEFAULT 127"
            )
            db.execSQL(
                "ALTER TABLE `daily_item` ADD COLUMN `packSessionCount` INTEGER NOT NULL DEFAULT 12"
            )
            db.execSQL(
                "ALTER TABLE `daily_item_override` ADD COLUMN `overrideStatus` TEXT NOT NULL DEFAULT ''"
            )
        }
    }
}
