package com.dompetku.domain

import com.dompetku.data.entity.BudgetEntity
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.RecurringFrequency
import com.dompetku.data.entity.SavingsGoalEntity
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.data.entity.WalletEntity
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

object FinanceCalculator {

    fun calculateWalletBalance(
        wallet: WalletEntity,
        transactions: List<TransactionEntity>
    ): Long {
        var balance = wallet.initialBalance
        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    if (tx.walletId == wallet.id) balance += tx.amount
                }
                TransactionType.EXPENSE -> {
                    if (tx.walletId == wallet.id) balance -= tx.amount
                }
                TransactionType.TRANSFER -> {
                    if (tx.walletId == wallet.id) balance -= tx.amount
                    if (tx.destinationWalletId == wallet.id) balance += tx.amount
                }
            }
        }
        return balance
    }

    fun calculateTotalBalance(
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>
    ): Long {
        return wallets.sumOf { calculateWalletBalance(it, transactions) }
    }

    fun calculateTotalIncome(transactions: List<TransactionEntity>): Long {
        return transactions
            .asSequence()
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
    }

    fun calculateTotalExpense(transactions: List<TransactionEntity>): Long {
        return transactions
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
    }

    fun calculateBudgetSummary(
        budget: BudgetEntity,
        category: CategoryEntity?,
        transactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BudgetSummary {
        val startOfMonth = YearMonth.of(budget.year, budget.month)
            .atDay(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        val endOfMonth = YearMonth.of(budget.year, budget.month)
            .atEndOfMonth()
            .atTime(23, 59, 59, 999_000_000)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

        val spent = transactions
            .asSequence()
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.categoryId == budget.categoryId &&
                    it.transactionDate in startOfMonth..endOfMonth
            }
            .sumOf { it.amount }

        val remaining = budget.amount - spent
        val percentage = if (budget.amount <= 0L) {
            if (spent > 0L) 100 else 0
        } else {
            ((spent * 100L) / budget.amount).toInt()
        }

        val alertLevel = when {
            spent > budget.amount -> BudgetAlertLevel.EXCEEDED
            spent == budget.amount && budget.amount > 0L -> BudgetAlertLevel.REACHED
            percentage >= 80 -> BudgetAlertLevel.WARNING
            else -> BudgetAlertLevel.NORMAL
        }

        return BudgetSummary(
            budget = budget,
            category = category,
            spent = spent,
            remaining = remaining,
            percentage = percentage,
            alertLevel = alertLevel
        )
    }

    fun calculateSavingsGoalSummary(goal: SavingsGoalEntity): SavingsGoalSummary {
        val remaining = (goal.targetAmount - goal.savedAmount).coerceAtLeast(0L)
        val percentage = if (goal.targetAmount <= 0L) {
            100
        } else {
            ((goal.savedAmount * 100L) / goal.targetAmount).toInt().coerceIn(0, 100)
        }
        return SavingsGoalSummary(
            goal = goal,
            remaining = remaining,
            percentage = percentage
        )
    }

    fun advanceRecurringDate(
        currentMillis: Long,
        frequency: RecurringFrequency,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val zdt = Instant.ofEpochMilli(currentMillis).atZone(zoneId)
        val next = when (frequency) {
            RecurringFrequency.DAILY -> zdt.plusDays(1)
            RecurringFrequency.WEEKLY -> zdt.plusWeeks(1)
            RecurringFrequency.MONTHLY -> zdt.plusMonths(1)
            RecurringFrequency.YEARLY -> zdt.plusYears(1)
        }
        return next.toInstant().toEpochMilli()
    }
}
