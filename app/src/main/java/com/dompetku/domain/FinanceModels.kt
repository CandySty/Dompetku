package com.dompetku.domain

import com.dompetku.data.entity.BudgetEntity
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.SavingsGoalEntity
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.WalletEntity

data class WalletWithBalance(
    val wallet: WalletEntity,
    val currentBalance: Long,
    val transactionCount: Int
)

enum class BudgetAlertLevel {
    NORMAL,
    WARNING,   // >= 80% and < 100%
    REACHED,   // == 100%
    EXCEEDED   // > 100%
}

data class BudgetSummary(
    val budget: BudgetEntity,
    val category: CategoryEntity?,
    val spent: Long,
    val remaining: Long,
    val percentage: Int,
    val alertLevel: BudgetAlertLevel
)

data class SavingsGoalSummary(
    val goal: SavingsGoalEntity,
    val remaining: Long,
    val percentage: Int
)

data class CategoryExpenseSummary(
    val category: CategoryEntity?,
    val categoryName: String,
    val totalAmount: Long,
    val percentage: Int,
    val color: Long
)

data class TransactionDetail(
    val transaction: TransactionEntity,
    val walletName: String,
    val destinationWalletName: String?,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: Long
)
