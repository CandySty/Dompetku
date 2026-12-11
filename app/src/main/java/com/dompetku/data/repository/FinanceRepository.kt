package com.dompetku.data.repository

import androidx.room.withTransaction
import com.dompetku.data.database.DefaultCategories
import com.dompetku.data.database.DompetKuDatabase
import com.dompetku.data.entity.BudgetEntity
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.RecurringTransactionEntity
import com.dompetku.data.entity.SavingsGoalEntity
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.data.entity.WalletEntity
import com.dompetku.domain.FinanceCalculator
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class FinanceRepository(private val database: DompetKuDatabase) {
    private val walletDao = database.walletDao()
    private val transactionDao = database.transactionDao()
    private val categoryDao = database.categoryDao()
    private val budgetDao = database.budgetDao()
    private val savingsGoalDao = database.savingsGoalDao()
    private val recurringDao = database.recurringTransactionDao()

    val walletsFlow: Flow<List<WalletEntity>> = walletDao.observeAll()
    val transactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val categoriesFlow: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val budgetsFlow: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAll()
    val recurringFlow: Flow<List<RecurringTransactionEntity>> = recurringDao.observeAll()

    suspend fun ensureSeeded() {
        DompetKuDatabase.seedInitialData(database)
    }

    // --- Wallets ---
    suspend fun addWallet(name: String, initialBalance: Long): WalletEntity {
        val now = System.currentTimeMillis()
        val wallet = WalletEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            initialBalance = initialBalance,
            createdAt = now,
            updatedAt = now
        )
        walletDao.insert(wallet)
        return wallet
    }

    suspend fun updateWallet(wallet: WalletEntity) {
        walletDao.update(wallet.copy(name = wallet.name.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun getWalletTransactionCount(walletId: String): Int {
        return transactionDao.countByWallet(walletId)
    }

    /**
     * Safely deletes a wallet and its associated transactions/recurring rules inside a DB transaction.
     * Prevents deleting if it's the last wallet in the app.
     */
    suspend fun deleteWalletSafely(walletId: String, forceDeleteTransactions: Boolean): Result<Unit> {
        return database.withTransaction {
            val allWallets = walletDao.getAll()
            if (allWallets.size <= 1) {
                return@withTransaction Result.failure(
                    IllegalStateException("Minimal harus ada satu dompet aktif.")
                )
            }
            val txCount = transactionDao.countByWallet(walletId)
            if (txCount > 0 && !forceDeleteTransactions) {
                return@withTransaction Result.failure(
                    IllegalStateException("Dompet masih memiliki $txCount transaksi.")
                )
            }
            if (txCount > 0) {
                transactionDao.deleteByWallet(walletId)
            }
            recurringDao.deleteByWallet(walletId)
            walletDao.deleteById(walletId)
            Result.success(Unit)
        }
    }

    // --- Transactions ---
    suspend fun saveTransaction(
        existingId: String?,
        walletId: String,
        destinationWalletId: String?,
        type: TransactionType,
        categoryId: String?,
        amount: Long,
        description: String,
        transactionDate: Long
    ): Result<TransactionEntity> {
        if (amount <= 0L) {
            return Result.failure(IllegalArgumentException("Nominal harus lebih dari 0"))
        }
        if (type == TransactionType.TRANSFER) {
            if (destinationWalletId.isNullOrBlank() || destinationWalletId == walletId) {
                return Result.failure(IllegalArgumentException("Dompet tujuan transfer harus berbeda"))
            }
        }
        val now = System.currentTimeMillis()
        val entity = database.withTransaction {
            val existing = if (existingId != null) transactionDao.getById(existingId) else null
            val tx = TransactionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                walletId = walletId,
                destinationWalletId = if (type == TransactionType.TRANSFER) destinationWalletId else null,
                type = type,
                categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                amount = amount,
                description = description.trim(),
                transactionDate = transactionDate,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            if (existing == null) {
                transactionDao.insert(tx)
            } else {
                transactionDao.update(tx)
            }
            tx
        }
        return Result.success(entity)
    }

    suspend fun deleteTransaction(transactionId: String) {
        database.withTransaction {
            transactionDao.deleteById(transactionId)
        }
    }

    suspend fun getPagedTransactions(limit: Int, offset: Int): List<TransactionEntity> {
        return transactionDao.getPaged(limit, offset)
    }

    // --- Budgets ---
    suspend fun saveBudget(
        existingId: String?,
        categoryId: String,
        amount: Long,
        month: Int,
        year: Int
    ): Result<Unit> {
        if (amount <= 0L) {
            return Result.failure(IllegalArgumentException("Nominal anggaran harus lebih dari 0"))
        }
        database.withTransaction {
            val duplicate = budgetDao.getByCategoryAndPeriod(categoryId, month, year)
            val idToUse = existingId ?: duplicate?.id ?: UUID.randomUUID().toString()
            val entity = BudgetEntity(
                id = idToUse,
                categoryId = categoryId,
                amount = amount,
                month = month,
                year = year,
                createdAt = duplicate?.createdAt ?: System.currentTimeMillis()
            )
            budgetDao.insert(entity)
        }
        return Result.success(Unit)
    }

    suspend fun deleteBudget(budgetId: String) {
        budgetDao.deleteById(budgetId)
    }

    // --- Savings Goals ---
    suspend fun saveSavingsGoal(
        existingId: String?,
        name: String,
        targetAmount: Long,
        targetDate: Long
    ): Result<Unit> {
        if (name.isBlank() || targetAmount <= 0L) {
            return Result.failure(IllegalArgumentException("Nama dan nominal target wajib diisi"))
        }
        database.withTransaction {
            val existing = if (existingId != null) savingsGoalDao.getById(existingId) else null
            val goal = SavingsGoalEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                targetAmount = targetAmount,
                savedAmount = existing?.savedAmount ?: 0L,
                targetDate = targetDate,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            savingsGoalDao.insert(goal)
        }
        return Result.success(Unit)
    }

    /**
     * Adds a contribution to a savings goal and optionally records an expense from the chosen wallet
     * atomically inside a database transaction so wallet balances remain consistent.
     */
    suspend fun contributeToSavingsGoal(
        goalId: String,
        amount: Long,
        sourceWalletId: String?
    ): Result<Unit> {
        if (amount <= 0L) {
            return Result.failure(IllegalArgumentException("Nominal kontribusi harus lebih dari 0"))
        }
        return database.withTransaction {
            val goal = savingsGoalDao.getById(goalId)
                ?: return@withTransaction Result.failure(IllegalStateException("Target tabungan tidak ditemukan"))
            val updatedGoal = goal.copy(savedAmount = goal.savedAmount + amount)
            savingsGoalDao.update(updatedGoal)

            if (!sourceWalletId.isNullOrBlank()) {
                val now = System.currentTimeMillis()
                val tx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    walletId = sourceWalletId,
                    destinationWalletId = null,
                    type = TransactionType.EXPENSE,
                    categoryId = "cat_exp_other",
                    amount = amount,
                    description = "Tabungan: ${goal.name}",
                    transactionDate = now,
                    createdAt = now,
                    updatedAt = now
                )
                transactionDao.insert(tx)
            }
            Result.success(Unit)
        }
    }

    suspend fun deleteSavingsGoal(goalId: String) {
        savingsGoalDao.deleteById(goalId)
    }

    // --- Recurring Transactions ---
    suspend fun saveRecurringTransaction(item: RecurringTransactionEntity) {
        recurringDao.insert(item)
    }

    suspend fun toggleRecurringActive(id: String, isActive: Boolean) {
        database.withTransaction {
            val existing = recurringDao.getById(id) ?: return@withTransaction
            recurringDao.update(existing.copy(isActive = isActive))
        }
    }

    suspend fun deleteRecurringTransaction(id: String) {
        recurringDao.deleteById(id)
    }

    /**
     * Processes all due recurring transactions atomically and advances nextExecutionDate
     * so no period is ever recorded twice.
     */
    suspend fun processDueRecurringTransactions(nowMillis: Long = System.currentTimeMillis()): Int {
        return database.withTransaction {
            val dueList = recurringDao.getDueRecurring(nowMillis)
            var createdCount = 0
            for (rule in dueList) {
                var execDate = rule.nextExecutionDate
                var safetyCounter = 0
                while (execDate <= nowMillis && safetyCounter < 24) {
                    val tx = TransactionEntity(
                        id = UUID.randomUUID().toString(),
                        walletId = rule.walletId,
                        destinationWalletId = null,
                        type = rule.type,
                        categoryId = rule.categoryId,
                        amount = rule.amount,
                        description = if (rule.description.isBlank()) "Transaksi Rutin" else "${rule.description} (Rutin)",
                        transactionDate = execDate,
                        createdAt = nowMillis,
                        updatedAt = nowMillis
                    )
                    transactionDao.insert(tx)
                    execDate = FinanceCalculator.advanceRecurringDate(execDate, rule.frequency)
                    createdCount++
                    safetyCounter++
                }
                recurringDao.update(rule.copy(nextExecutionDate = execDate))
            }
            createdCount
        }
    }

    // --- Export / Backup Helpers ---
    suspend fun getAllDataSnapshot(): DatabaseSnapshot {
        return DatabaseSnapshot(
            wallets = walletDao.getAll(),
            categories = categoryDao.getAll().ifEmpty { DefaultCategories.list },
            transactions = transactionDao.getAll(),
            budgets = budgetDao.getAll(),
            savingsGoals = savingsGoalDao.getAll(),
            recurringTransactions = recurringDao.getAll()
        )
    }

    suspend fun restoreSnapshot(snapshot: DatabaseSnapshot) {
        database.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            savingsGoalDao.deleteAll()
            recurringDao.deleteAll()
            walletDao.deleteAll()
            categoryDao.deleteAll()

            categoryDao.insertAll(snapshot.categories.ifEmpty { DefaultCategories.list })
            walletDao.insertAll(snapshot.wallets)
            transactionDao.insertAll(snapshot.transactions)
            budgetDao.insertAll(snapshot.budgets)
            savingsGoalDao.insertAll(snapshot.savingsGoals)
            recurringDao.insertAll(snapshot.recurringTransactions)
        }
    }
}

data class DatabaseSnapshot(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val recurringTransactions: List<RecurringTransactionEntity>
)
