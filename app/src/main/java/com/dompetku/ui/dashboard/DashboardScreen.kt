package com.dompetku.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dompetku.domain.BudgetAlertLevel
import com.dompetku.domain.Formatters
import com.dompetku.domain.TransactionDetail
import com.dompetku.ui.DompetKuUiState
import com.dompetku.ui.components.BalanceGradientCard
import com.dompetku.ui.components.EmptyStateCard
import com.dompetku.ui.components.QuickActionButton
import com.dompetku.ui.components.TransactionItemCard
import com.dompetku.ui.theme.ExpenseRed
import com.dompetku.ui.theme.IncomeGreen
import com.dompetku.ui.theme.WarningAmber

@Composable
fun DashboardScreen(
    state: DompetKuUiState,
    onAddTransaction: () -> Unit,
    onTransfer: () -> Unit,
    onManageWallets: () -> Unit,
    onViewReports: () -> Unit,
    onManageBudgets: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onEditTransaction: (TransactionDetail) -> Unit
) {
    val currency = state.settings.currencyFormat
    val dateFormat = state.settings.dateFormat

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DompetKu",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Kelola keuangan pribadimu dengan rapi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            BalanceGradientCard(
                totalBalance = state.totalBalance,
                activePeriod = state.activeMonthYearLabel,
                income = state.currentMonthIncome,
                expense = state.currentMonthExpense,
                currencyFormat = currency
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickActionButton("Tambah", Icons.Rounded.Add, onAddTransaction, Modifier.weight(1f))
                    QuickActionButton("Transfer", Icons.Rounded.SwapHoriz, onTransfer, Modifier.weight(1f))
                    QuickActionButton("Dompet", Icons.Rounded.AccountBalanceWallet, onManageWallets, Modifier.weight(1f))
                    QuickActionButton("Anggaran", Icons.Rounded.PieChart, onManageBudgets, Modifier.weight(1f))
                    QuickActionButton("Laporan", Icons.Rounded.Assessment, onViewReports, Modifier.weight(1f))
                }
            }
        }

        // Wallets Section
        item {
            SectionHeader(
                title = "Daftar Dompet",
                actionText = "Kelola",
                onAction = onManageWallets
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.wallets, key = { it.wallet.id }) { item ->
                    Card(
                        modifier = Modifier
                            .width(172.dp)
                            .clickable(onClick = onManageWallets),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = item.wallet.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = Formatters.formatRupiah(item.currentBalance, currency),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${item.transactionCount} transaksi",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Budget Summary
        if (state.currentMonthBudgets.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Ringkasan Anggaran",
                    actionText = "Detail",
                    onAction = onManageBudgets
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.currentMonthBudgets.take(3).forEach { b ->
                        val barColor = when (b.alertLevel) {
                            BudgetAlertLevel.NORMAL -> IncomeGreen
                            BudgetAlertLevel.WARNING -> WarningAmber
                            BudgetAlertLevel.REACHED, BudgetAlertLevel.EXCEEDED -> ExpenseRed
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = b.category?.name ?: "Kategori",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${b.percentage}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = barColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (b.percentage / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${Formatters.formatRupiah(b.spent, currency)} / ${Formatters.formatRupiah(b.budget.amount, currency)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Savings Goals Summary
        if (state.savingsGoals.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Target Tabungan",
                    actionText = "Lihat",
                    onAction = onManageBudgets
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.savingsGoals.take(2).forEach { g ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(g.goal.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${g.percentage}%", color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (g.percentage / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Terkumpul ${Formatters.formatRupiah(g.goal.savedAmount, currency)} dari ${Formatters.formatRupiah(g.goal.targetAmount, currency)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(
                title = "Transaksi Terbaru",
                actionText = if (state.transactions.isNotEmpty()) "Semua" else null,
                onAction = onViewAllTransactions
            )
        }

        if (state.transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Belum ada transaksi",
                    subtitle = "Catat pemasukan, pengeluaran, atau transfer pertamamu.",
                    actionLabel = "Tambah Transaksi",
                    onAction = onAddTransaction
                )
            }
        } else {
            items(state.transactions.take(5), key = { it.transaction.id }) { detail ->
                TransactionItemCard(
                    detail = detail,
                    currencyFormat = currency,
                    dateFormat = dateFormat,
                    onClick = { onEditTransaction(detail) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionText != null) {
            TextButton(onClick = onAction) {
                Text(actionText)
            }
        }
    }
}
