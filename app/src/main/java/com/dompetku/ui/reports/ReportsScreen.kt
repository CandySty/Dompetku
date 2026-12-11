package com.dompetku.ui.reports

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dompetku.domain.CategoryExpenseSummary
import com.dompetku.domain.FinanceCalculator
import com.dompetku.domain.Formatters
import com.dompetku.domain.TransactionDetail
import com.dompetku.ui.DompetKuUiState
import com.dompetku.ui.components.TransactionItemCard
import com.dompetku.ui.theme.ExpenseRed
import com.dompetku.ui.theme.IncomeGreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class ReportPeriod(val label: String) {
    TODAY("Hari Ini"),
    THIS_WEEK("Minggu Ini"),
    THIS_MONTH("Bulan Ini"),
    THIS_YEAR("Tahun Ini"),
    ALL("Semua"),
    CUSTOM("Khusus")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: DompetKuUiState,
    computeCategoryBreakdown: (List<TransactionDetail>) -> List<CategoryExpenseSummary>,
    onExportExcel: (Uri, String, List<TransactionDetail>) -> Unit,
    onExportPdf: (Uri, String, List<TransactionDetail>) -> Unit,
    onPrintPdf: (String, List<TransactionDetail>) -> Unit
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.THIS_MONTH) }
    var customStartMillis by remember { mutableLongStateOf(System.currentTimeMillis() - 7 * 86_400_000L) }
    var customEndMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    val zoneId = ZoneId.systemDefault()
    val today = LocalDate.now(zoneId)

    val (periodTitle, filteredTransactions) = remember(
        state.transactions,
        selectedPeriod,
        customStartMillis,
        customEndMillis
    ) {
        val (start, end, title) = when (selectedPeriod) {
            ReportPeriod.TODAY -> Triple(
                today.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                today.atTime(23, 59, 59).atZone(zoneId).toInstant().toEpochMilli(),
                "Hari Ini (${Formatters.formatDate(System.currentTimeMillis())})"
            )
            ReportPeriod.THIS_WEEK -> Triple(
                today.minusDays(6).atStartOfDay(zoneId).toInstant().toEpochMilli(),
                today.atTime(23, 59, 59).atZone(zoneId).toInstant().toEpochMilli(),
                "Minggu Ini"
            )
            ReportPeriod.THIS_MONTH -> Triple(
                today.withDayOfMonth(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
                today.atTime(23, 59, 59).atZone(zoneId).toInstant().toEpochMilli(),
                Formatters.formatMonthYear(today.monthValue, today.year)
            )
            ReportPeriod.THIS_YEAR -> Triple(
                today.withDayOfYear(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
                today.atTime(23, 59, 59).atZone(zoneId).toInstant().toEpochMilli(),
                "Tahun ${today.year}"
            )
            ReportPeriod.ALL -> Triple(Long.MIN_VALUE, Long.MAX_VALUE, "Seluruh Periode")
            ReportPeriod.CUSTOM -> Triple(
                customStartMillis,
                customEndMillis,
                "${Formatters.formatDate(customStartMillis)} - ${Formatters.formatDate(customEndMillis)}"
            )
        }
        val list = state.transactions.filter { it.transaction.transactionDate in start..end }
        title to list
    }

    val rawFiltered = remember(filteredTransactions) { filteredTransactions.map { it.transaction } }
    val totalIncome = remember(rawFiltered) { FinanceCalculator.calculateTotalIncome(rawFiltered) }
    val totalExpense = remember(rawFiltered) { FinanceCalculator.calculateTotalExpense(rawFiltered) }
    val netDiff = totalIncome - totalExpense
    val categoryBreakdown = remember(filteredTransactions) { computeCategoryBreakdown(filteredTransactions) }

    val excelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) onExportExcel(uri, periodTitle, filteredTransactions)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportPdf(uri, periodTitle, filteredTransactions)
    }

    val currency = state.settings.currencyFormat

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Laporan Keuangan", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = selectedPeriod == p,
                        onClick = {
                            if (p == ReportPeriod.CUSTOM) {
                                showDateRangeDialog = true
                            }
                            selectedPeriod = p
                        },
                        label = { Text(p.label) }
                    )
                }
            }
        }

        // Export Actions Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Ekspor & Cetak ($periodTitle)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val safeName = "Laporan_DompetKu_${periodTitle.replace(" ", "_").replace("/", "-")}.xlsx"
                                excelLauncher.launch(safeName)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Excel")
                        }
                        OutlinedButton(
                            onClick = {
                                val safeName = "Laporan_DompetKu_${periodTitle.replace(" ", "_").replace("/", "-")}.pdf"
                                pdfLauncher.launch(safeName)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = { onPrintPdf(periodTitle, filteredTransactions) }
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = "Cetak PDF")
                        }
                    }
                }
            }
        }

        // Income vs Expense Summary & Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Ringkasan & Grafik", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    IncomeExpenseBarChart(income = totalIncome, expense = totalExpense)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Pemasukan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatRupiah(totalIncome, currency), color = IncomeGreen, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Pengeluaran", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatRupiah(totalExpense, currency), color = ExpenseRed, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Selisih: ${Formatters.formatRupiah(netDiff, currency)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (netDiff >= 0) IncomeGreen else ExpenseRed
                    )
                }
            }
        }

        // Category Breakdown
        if (categoryBreakdown.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Pengeluaran per Kategori", style = MaterialTheme.typography.titleMedium)
                        categoryBreakdown.forEach { cat ->
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat.categoryName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${Formatters.formatRupiah(cat.totalAmount, currency)} (${cat.percentage}%)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (cat.percentage / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Color(cat.color),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wallet Summary
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ringkasan Dompet", style = MaterialTheme.typography.titleMedium)
                    state.wallets.forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(w.wallet.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                Formatters.formatRupiah(w.currentBalance, currency),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Riwayat Transaksi (${filteredTransactions.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(filteredTransactions.take(25), key = { it.transaction.id }) { detail ->
            TransactionItemCard(
                detail = detail,
                currencyFormat = currency,
                dateFormat = state.settings.dateFormat,
                onClick = {}
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showDateRangeDialog) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartMillis,
            initialSelectedEndDateMillis = customEndMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    rangeState.selectedStartDateMillis?.let { s ->
                        val startDay = Instant.ofEpochMilli(s).atZone(ZoneId.of("UTC")).toLocalDate()
                        customStartMillis = startDay.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    }
                    rangeState.selectedEndDateMillis?.let { e ->
                        val endDay = Instant.ofEpochMilli(e).atZone(ZoneId.of("UTC")).toLocalDate()
                        customEndMillis = endDay.atTime(23, 59, 59).atZone(zoneId).toInstant().toEpochMilli()
                    }
                    showDateRangeDialog = false
                }) { Text("Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) { Text("Batal") }
            }
        ) {
            DateRangePicker(state = rangeState)
        }
    }
}

@Composable
private fun IncomeExpenseBarChart(
    income: Long,
    expense: Long
) {
    val maxVal = maxOf(income, expense, 1L).toFloat()
    val incomeRatio = (income / maxVal).coerceIn(0.05f, 1f)
    val expenseRatio = (expense / maxVal).coerceIn(0.05f, 1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
    ) {
        val barHeight = 26.dp.toPx()
        val gap = 14.dp.toPx()

        // Income bar
        drawRoundRect(
            color = IncomeGreen,
            topLeft = Offset(0f, 8f),
            size = Size(size.width * incomeRatio, barHeight),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // Expense bar
        drawRoundRect(
            color = ExpenseRed,
            topLeft = Offset(0f, 8f + barHeight + gap),
            size = Size(size.width * expenseRatio, barHeight),
            cornerRadius = CornerRadius(12f, 12f)
        )
    }
}
