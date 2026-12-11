package com.dompetku.domain

import com.dompetku.data.entity.BudgetEntity
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.CategoryType
import com.dompetku.data.entity.RecurringFrequency
import com.dompetku.data.entity.SavingsGoalEntity
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.data.entity.WalletEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FinanceCalculatorTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun `wallet balance includes income, expense, and transfer accurately`() {
        val w1 = WalletEntity("w1", "Utama", 1_000_000L, 0L, 0L)
        val w2 = WalletEntity("w2", "Bank", 500_000L, 0L, 0L)
        val txs = listOf(
            TransactionEntity("t1", "w1", null, TransactionType.INCOME, "c1", 2_000_000L, "Gaji", 100L, 0L, 0L),
            TransactionEntity("t2", "w1", null, TransactionType.EXPENSE, "c2", 350_000L, "Makan", 200L, 0L, 0L),
            TransactionEntity("t3", "w1", "w2", TransactionType.TRANSFER, null, 400_000L, "Tabung", 300L, 0L, 0L)
        )

        val bal1 = FinanceCalculator.calculateWalletBalance(w1, txs)
        val bal2 = FinanceCalculator.calculateWalletBalance(w2, txs)

        assertEquals(2_250_000L, bal1)
        assertEquals(900_000L, bal2)
        assertEquals(3_150_000L, FinanceCalculator.calculateTotalBalance(listOf(w1, w2), txs))
        assertEquals(2_000_000L, FinanceCalculator.calculateTotalIncome(txs))
        assertEquals(350_000L, FinanceCalculator.calculateTotalExpense(txs))
    }

    @Test
    fun `budget alert levels trigger at warning, reached, and exceeded`() {
        val cat = CategoryEntity("c_food", "Makanan", CategoryType.EXPENSE, "restaurant", 0xFFF59E0B)
        val budget = BudgetEntity("b1", "c_food", 1_000_000L, 12, 2026, 0L)
        val dateInDec2026 = LocalDate.of(2026, 12, 10).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val warningTx = listOf(
            TransactionEntity("t1", "w1", null, TransactionType.EXPENSE, "c_food", 850_000L, "Makan", dateInDec2026, 0L, 0L)
        )
        val warningSummary = FinanceCalculator.calculateBudgetSummary(budget, cat, warningTx, zone)
        assertEquals(BudgetAlertLevel.WARNING, warningSummary.alertLevel)
        assertEquals(85, warningSummary.percentage)
        assertEquals(150_000L, warningSummary.remaining)

        val reachedTx = warningTx + TransactionEntity("t2", "w1", null, TransactionType.EXPENSE, "c_food", 150_000L, "Makan", dateInDec2026, 0L, 0L)
        val reachedSummary = FinanceCalculator.calculateBudgetSummary(budget, cat, reachedTx, zone)
        assertEquals(BudgetAlertLevel.REACHED, reachedSummary.alertLevel)
        assertEquals(0L, reachedSummary.remaining)

        val exceededTx = reachedTx + TransactionEntity("t3", "w1", null, TransactionType.EXPENSE, "c_food", 50_000L, "Kopi", dateInDec2026, 0L, 0L)
        val exceededSummary = FinanceCalculator.calculateBudgetSummary(budget, cat, exceededTx, zone)
        assertEquals(BudgetAlertLevel.EXCEEDED, exceededSummary.alertLevel)
        assertEquals(-50_000L, exceededSummary.remaining)
    }

    @Test
    fun `savings goal progress calculates remaining and percentage`() {
        val goal = SavingsGoalEntity("g1", "Laptop", 5_000_000L, 2_000_000L, 0L, 0L)
        val summary = FinanceCalculator.calculateSavingsGoalSummary(goal)
        assertEquals(40, summary.percentage)
        assertEquals(3_000_000L, summary.remaining)
    }

    @Test
    fun `recurring date advances accurately without overlap`() {
        val start = LocalDate.of(2026, 1, 15).atStartOfDay(zone).toInstant().toEpochMilli()
        val nextMonth = FinanceCalculator.advanceRecurringDate(start, RecurringFrequency.MONTHLY, zone)
        val expected = LocalDate.of(2026, 2, 15).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(expected, nextMonth)
    }
}
