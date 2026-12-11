package com.dompetku.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dompetku.data.dao.AppSettingsDao
import com.dompetku.data.dao.BudgetDao
import com.dompetku.data.dao.CategoryDao
import com.dompetku.data.dao.RecurringTransactionDao
import com.dompetku.data.dao.SavingsGoalDao
import com.dompetku.data.dao.TransactionDao
import com.dompetku.data.dao.WalletDao
import com.dompetku.data.entity.AppSettingsEntity
import com.dompetku.data.entity.BudgetEntity
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.RecurringTransactionEntity
import com.dompetku.data.entity.SavingsGoalEntity
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.WalletEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

@Database(
    entities = [
        WalletEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        RecurringTransactionEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class DompetKuDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun recurringTransactionDao(): RecurringTransactionDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        const val DATABASE_NAME = "dompetku.db"

        /**
         * Example migration template for future schema upgrades (e.g., 1 -> 2)
         * to ensure user data is preserved safely without destructive fallback.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for future non-destructive schema changes.
            }
        }

        @Volatile
        private var INSTANCE: DompetKuDatabase? = null

        fun getInstance(context: Context): DompetKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): DompetKuDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                DompetKuDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialData(getInstance(context))
                        }
                    }
                })
                .build()
        }

        suspend fun seedInitialData(database: DompetKuDatabase) {
            val categoryDao = database.categoryDao()
            if (categoryDao.getAll().isEmpty()) {
                categoryDao.insertAll(DefaultCategories.list)
            }
            val walletDao = database.walletDao()
            if (walletDao.getAll().isEmpty()) {
                val now = System.currentTimeMillis()
                walletDao.insert(
                    WalletEntity(
                        id = UUID.randomUUID().toString(),
                        name = "Dompet Utama",
                        initialBalance = 0L,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }
}
