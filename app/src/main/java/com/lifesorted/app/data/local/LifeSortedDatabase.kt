package com.lifesorted.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.lifesorted.app.data.local.bills.dao.RecurringExpenseDao
import com.lifesorted.app.data.local.bills.entity.RecurringExpenseEntity
import com.lifesorted.app.data.local.bills.entity.RecurringExpensePaymentEntity
import com.lifesorted.app.data.local.dues.dao.PersonalDueDao
import com.lifesorted.app.data.local.dues.entity.PersonalDueEntity
import com.lifesorted.app.data.local.milk.dao.DailyEssentialDao
import com.lifesorted.app.data.local.milk.entity.DailyItemEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemOverrideEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemRateEntity
import com.lifesorted.app.data.local.milk.entity.DailyItemSettlementEntity

@Database(
    entities = [
        DailyItemEntity::class,
        DailyItemRateEntity::class,
        DailyItemOverrideEntity::class,
        DailyItemSettlementEntity::class,
        PersonalDueEntity::class,
        RecurringExpenseEntity::class,
        RecurringExpensePaymentEntity::class
    ],
    version = 4,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class LifeSortedDatabase : RoomDatabase() {
    abstract fun dailyEssentialDao(): DailyEssentialDao
    abstract fun personalDueDao(): PersonalDueDao
    abstract fun recurringExpenseDao(): RecurringExpenseDao

    companion object {
        private const val DATABASE_NAME = "lifesorted.db"

        @Volatile
        private var instance: LifeSortedDatabase? = null

        fun getInstance(context: Context): LifeSortedDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeSortedDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(
                        Migrations.MIGRATION_1_2,
                        Migrations.MIGRATION_2_3,
                        Migrations.MIGRATION_3_4
                    )
                    .build()
                    .also { instance = it }
            }
    }
}
