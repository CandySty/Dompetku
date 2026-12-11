package com.dompetku.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dompetku.data.entity.CategoryEntity
import com.dompetku.data.entity.RecurringFrequency
import com.dompetku.data.entity.RecurringTransactionEntity
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.data.entity.WalletEntity
import com.dompetku.data.preferences.CurrencyFormatOption
import com.dompetku.data.preferences.DateFormatOption
import com.dompetku.data.preferences.UserPreferences
import com.dompetku.data.preferences.UserSettingsState
import com.dompetku.data.repository.FinanceRepository
import com.dompetku.domain.BudgetSummary
import com.dompetku.domain.CategoryExpenseSummary
import com.dompetku.domain.FinanceCalculator
import com.dompetku.domain.Formatters
import com.dompetku.domain.SavingsGoalSummary
import com.dompetku.domain.TransactionDetail
import com.dompetku.domain.WalletWithBalance
import com.dompetku.domain.export.BackupManager
import com.dompetku.domain.export.ExcelReportData
import com.dompetku.domain.export.PdfExporter
import com.dompetku.domain.export.PdfReportData
import com.dompetku.domain.export.XlsxExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

data class DompetKuUiState(
    val wallets: List<WalletWithBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionDetail> = emptyList(),
    val rawTransactions: List<TransactionEntity> = emptyList(),
    val currentMonthBudgets: List<BudgetSummary> = emptyList(),
    val allBudgets: List<BudgetSummary> = emptyList(),
    val savingsGoals: List<SavingsGoalSummary> = emptyList(),
    val recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
    val totalBalance: Long = 0L,
    val currentMonthIncome: Long = 0L,
    val currentMonthExpense: Long = 0L,
    val activeMonthYearLabel: String = "",
    val settings: UserSettingsState = UserSettingsState(),
    val isLoading: Boolean = true
)

private data class CoreDbTuple(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<com.dompetku.data.entity.BudgetEntity>,
    val savingsGoals: List<com.dompetku.data.entity.SavingsGoalEntity>
)

class MainViewModel(
    private val repository: FinanceRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val coreDbFlow = combine(
        repository.walletsFlow,
        repository.categoriesFlow,
        repository.transactionsFlow,
        repository.budgetsFlow,
        repository.savingsGoalsFlow
    ) { wallets, categories, transactions, budgets, savingsGoals ->
        CoreDbTuple(wallets, categories, transactions, budgets, savingsGoals)
    }

    val uiState: StateFlow<DompetKuUiState> = combine(
        coreDbFlow,
        repository.recurringFlow,
        userPreferences.settingsFlow
    ) { core, recurring, settings ->
        val walletMap = core.wallets.associateBy { it.id }
        val categoryMap = core.categories.associateBy { it.id }

        val walletBalances = core.wallets.map { w ->
            val count = core.transactions.count { it.walletId == w.id || it.destinationWalletId == w.id }
            WalletWithBalance(
                wallet = w,
                currentBalance = FinanceCalculator.calculateWalletBalance(w, core.transactions),
                transactionCount = count
            )
        }

        val totalBalance = walletBalances.sumOf { it.currentBalance }

        val nowYm = YearMonth.now()
        val zoneId = ZoneId.systemDefault()
        val monthStart = nowYm.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthEnd = nowYm.atEndOfMonth().atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()
        val monthTx = core.transactions.filter { it.transactionDate in monthStart..monthEnd }

        val currentMonthIncome = FinanceCalculator.calculateTotalIncome(monthTx)
        val currentMonthExpense = FinanceCalculator.calculateTotalExpense(monthTx)

        val details = core.transactions.map { tx ->
            val cat = tx.categoryId?.let { categoryMap[it] }
            TransactionDetail(
                transaction = tx,
                walletName = walletMap[tx.walletId]?.name ?: "Dompet",
                destinationWalletName = tx.destinationWalletId?.let { walletMap[it]?.name },
                categoryName = cat?.name ?: if (tx.type == TransactionType.TRANSFER) "Transfer" else "Lainnya",
                categoryIcon = cat?.icon ?: if (tx.type == TransactionType.TRANSFER) "swap_horiz" else "more_horiz",
                categoryColor = cat?.color ?: 0xFF7C5CFF
            )
        }

        val allBudgetSummaries = core.budgets.map { b ->
            FinanceCalculator.calculateBudgetSummary(
                budget = b,
                category = categoryMap[b.categoryId],
                transactions = core.transactions,
                zoneId = zoneId
            )
        }
        val currentMonthBudgets = allBudgetSummaries.filter {
            it.budget.month == nowYm.monthValue && it.budget.year == nowYm.year
        }

        val goalSummaries = core.savingsGoals.map { FinanceCalculator.calculateSavingsGoalSummary(it) }

        DompetKuUiState(
            wallets = walletBalances,
            categories = core.categories,
            transactions = details,
            rawTransactions = core.transactions,
            currentMonthBudgets = currentMonthBudgets,
            allBudgets = allBudgetSummaries,
            savingsGoals = goalSummaries,
            recurringTransactions = recurring,
            totalBalance = totalBalance,
            currentMonthIncome = currentMonthIncome,
            currentMonthExpense = currentMonthExpense,
            activeMonthYearLabel = Formatters.formatMonthYear(nowYm.monthValue, nowYm.year),
            settings = settings,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DompetKuUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
            repository.processDueRecurringTransactions()
        }
    }

    private fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    // --- PIN Lock ---
    fun unlockWithPin(pin: String): Boolean {
        val ok = userPreferences.verifyPin(pin, uiState.value.settings.pinHash)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun setPin(pin: String?) {
        viewModelScope.launch {
            userPreferences.setPin(pin)
            if (pin.isNullOrBlank()) {
                _isUnlocked.value = true
                emitMessage("PIN aplikasi dinonaktifkan")
            } else {
                _isUnlocked.value = true
                emitMessage("PIN aplikasi berhasil disimpan")
            }
        }
    }

    // --- Wallets ---
    fun addWallet(name: String, initialBalance: Long) {
        if (name.isBlank()) {
            emitMessage("Nama dompet tidak boleh kosong")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.addWallet(name, initialBalance)
            emitMessage("Dompet '$name' ditambahkan")
        }
    }

    fun updateWallet(wallet: WalletEntity, newName: String, newInitialBalance: Long) {
        if (newName.isBlank()) {
            emitMessage("Nama dompet tidak boleh kosong")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateWallet(wallet.copy(name = newName, initialBalance = newInitialBalance))
            emitMessage("Dompet diperbarui")
        }
    }

    fun deleteWallet(walletId: String, forceDeleteTransactions: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.deleteWalletSafely(walletId, forceDeleteTransactions)
            result.onSuccess { emitMessage("Dompet dihapus") }
                .onFailure { emitMessage(it.message ?: "Gagal menghapus dompet") }
        }
    }

    // --- Transactions ---
    fun saveTransaction(
        existingId: String?,
        walletId: String,
        destinationWalletId: String?,
        type: TransactionType,
        categoryId: String?,
        amount: Long,
        description: String,
        transactionDate: Long
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.saveTransaction(
                existingId = existingId,
                walletId = walletId,
                destinationWalletId = destinationWalletId,
                type = type,
                categoryId = categoryId,
                amount = amount,
                description = description,
                transactionDate = transactionDate
            )
            res.onSuccess {
                emitMessage(if (existingId == null) "Transaksi disimpan" else "Transaksi diperbarui")
            }.onFailure {
                emitMessage(it.message ?: "Gagal menyimpan transaksi")
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTransaction(id)
            emitMessage("Transaksi dihapus")
        }
    }

    // --- Budgets ---
    fun saveBudget(existingId: String?, categoryId: String, amount: Long, month: Int, year: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.saveBudget(existingId, categoryId, amount, month, year)
            res.onSuccess { emitMessage("Anggaran disimpan") }
                .onFailure { emitMessage(it.message ?: "Gagal menyimpan anggaran") }
        }
    }

    fun deleteBudget(budgetId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBudget(budgetId)
            emitMessage("Anggaran dihapus")
        }
    }

    // --- Savings Goals ---
    fun saveSavingsGoal(existingId: String?, name: String, targetAmount: Long, targetDate: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.saveSavingsGoal(existingId, name, targetAmount, targetDate)
            res.onSuccess { emitMessage("Target tabungan disimpan") }
                .onFailure { emitMessage(it.message ?: "Gagal menyimpan target") }
        }
    }

    fun contributeToSavingsGoal(goalId: String, amount: Long, sourceWalletId: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.contributeToSavingsGoal(goalId, amount, sourceWalletId)
            res.onSuccess { emitMessage("Kontribusi tabungan ditambahkan") }
                .onFailure { emitMessage(it.message ?: "Gagal menambah kontribusi") }
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSavingsGoal(goalId)
            emitMessage("Target tabungan dihapus")
        }
    }

    // --- Recurring Transactions ---
    fun saveRecurringTransaction(
        existingId: String?,
        walletId: String,
        categoryId: String,
        type: TransactionType,
        amount: Long,
        description: String,
        frequency: RecurringFrequency,
        nextExecutionDate: Long,
        isActive: Boolean
    ) {
        if (amount <= 0L) {
            emitMessage("Nominal harus lebih dari 0")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val entity = RecurringTransactionEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                walletId = walletId,
                categoryId = categoryId,
                type = type,
                amount = amount,
                description = description.trim(),
                frequency = frequency,
                nextExecutionDate = nextExecutionDate,
                isActive = isActive
            )
            repository.saveRecurringTransaction(entity)
            repository.processDueRecurringTransactions()
            emitMessage("Transaksi rutin disimpan")
        }
    }

    fun toggleRecurringActive(id: String, isActive: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleRecurringActive(id, isActive)
        }
    }

    fun deleteRecurringTransaction(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteRecurringTransaction(id)
            emitMessage("Transaksi rutin dihapus")
        }
    }

    // --- Settings ---
    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setDarkMode(enabled) }
    }

    fun setDateFormat(option: DateFormatOption) {
        viewModelScope.launch { userPreferences.setDateFormat(option) }
    }

    fun setCurrencyFormat(option: CurrencyFormatOption) {
        viewModelScope.launch { userPreferences.setCurrencyFormat(option) }
    }

    // --- Reports, Excel, PDF, Backup & Restore ---
    fun computeCategoryBreakdown(filteredTransactions: List<TransactionDetail>): List<CategoryExpenseSummary> {
        val expenses = filteredTransactions.filter { it.transaction.type == TransactionType.EXPENSE }
        val totalExpense = expenses.sumOf { it.transaction.amount }
        if (totalExpense <= 0L) return emptyList()

        return expenses
            .groupBy { it.transaction.categoryId ?: "cat_exp_other" }
            .map { (_, items) ->
                val first = items.first()
                val sum = items.sumOf { it.transaction.amount }
                val pct = ((sum * 100L) / totalExpense).toInt()
                CategoryExpenseSummary(
                    category = uiState.value.categories.find { it.id == first.transaction.categoryId },
                    categoryName = first.categoryName,
                    totalAmount = sum,
                    percentage = pct,
                    color = first.categoryColor
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    fun exportExcel(
        context: Context,
        uri: Uri,
        periodTitle: String,
        filteredTransactions: List<TransactionDetail>
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val state = uiState.value
                val raw = filteredTransactions.map { it.transaction }
                val data = ExcelReportData(
                    periodTitle = periodTitle,
                    totalIncome = FinanceCalculator.calculateTotalIncome(raw),
                    totalExpense = FinanceCalculator.calculateTotalExpense(raw),
                    totalBalance = state.totalBalance,
                    wallets = state.wallets,
                    transactions = filteredTransactions,
                    budgets = state.allBudgets
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    XlsxExporter.writeXlsx(data, out)
                } ?: error("Tidak dapat membuka file tujuan")
            }.onSuccess {
                emitMessage("File Excel (.xlsx) berhasil disimpan")
            }.onFailure {
                emitMessage("Gagal export Excel: ${it.message}")
            }
        }
    }

    fun exportPdf(
        context: Context,
        uri: Uri,
        periodTitle: String,
        filteredTransactions: List<TransactionDetail>
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val state = uiState.value
                val raw = filteredTransactions.map { it.transaction }
                val data = PdfReportData(
                    periodTitle = periodTitle,
                    totalIncome = FinanceCalculator.calculateTotalIncome(raw),
                    totalExpense = FinanceCalculator.calculateTotalExpense(raw),
                    totalBalance = state.totalBalance,
                    categoryBreakdown = computeCategoryBreakdown(filteredTransactions),
                    transactions = filteredTransactions
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    PdfExporter.writePdf(data, out)
                } ?: error("Tidak dapat membuka file tujuan")
            }.onSuccess {
                emitMessage("File PDF berhasil disimpan")
            }.onFailure {
                emitMessage("Gagal export PDF: ${it.message}")
            }
        }
    }

    fun printPdf(
        context: Context,
        periodTitle: String,
        filteredTransactions: List<TransactionDetail>
    ) {
        val state = uiState.value
        val raw = filteredTransactions.map { it.transaction }
        val data = PdfReportData(
            periodTitle = periodTitle,
            totalIncome = FinanceCalculator.calculateTotalIncome(raw),
            totalExpense = FinanceCalculator.calculateTotalExpense(raw),
            totalBalance = state.totalBalance,
            categoryBreakdown = computeCategoryBreakdown(filteredTransactions),
            transactions = filteredTransactions
        )
        PdfExporter.printPdf(context, data, "Laporan_DompetKu_${LocalDate.now()}")
    }

    fun backupDatabase(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val snapshot = repository.getAllDataSnapshot()
                val json = BackupManager.toJson(snapshot)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Tidak dapat menulis file backup")
            }.onSuccess {
                emitMessage("Backup database berhasil disimpan")
            }.onFailure {
                emitMessage("Gagal backup: ${it.message}")
            }
        }
    }

    fun restoreDatabase(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Tidak dapat membaca file backup")
                val snapshot = BackupManager.fromJson(json)
                repository.restoreSnapshot(snapshot)
            }.onSuccess {
                withContext(Dispatchers.Main) {
                    emitMessage("Restore database berhasil")
                }
            }.onFailure {
                emitMessage("Gagal restore: ${it.message}")
            }
        }
    }

    class Factory(
        private val repository: FinanceRepository,
        private val userPreferences: UserPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, userPreferences) as T
        }
    }
}
