package com.dompetku.ui.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dompetku.data.entity.CategoryType
import com.dompetku.data.entity.RecurringFrequency
import com.dompetku.data.entity.RecurringTransactionEntity
import com.dompetku.data.entity.SavingsGoalEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.domain.BudgetAlertLevel
import com.dompetku.domain.BudgetSummary
import com.dompetku.domain.Formatters
import com.dompetku.ui.DompetKuUiState
import com.dompetku.ui.components.EmptyStateCard
import com.dompetku.ui.components.parseRupiahInput
import com.dompetku.ui.theme.ExpenseRed
import com.dompetku.ui.theme.IncomeGreen
import com.dompetku.ui.theme.WarningAmber
import com.dompetku.ui.transactions.DropdownSelector
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun BudgetsAndSavingsScreen(
    state: DompetKuUiState,
    onSaveBudget: (String?, String, Long, Int, Int) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onSaveSavingsGoal: (String?, String, Long, Long) -> Unit,
    onContributeSavings: (String, Long, String?) -> Unit,
    onDeleteSavingsGoal: (String) -> Unit,
    onSaveRecurring: (String?, String, String, TransactionType, Long, String, RecurringFrequency, Long, Boolean) -> Unit,
    onToggleRecurring: (String, Boolean) -> Unit,
    onDeleteRecurring: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetSummary?>(null) }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    var showRecurringDialog by remember { mutableStateOf(false) }
    var editingRecurring by remember { mutableStateOf<RecurringTransactionEntity?>(null) }

    val currency = state.settings.currencyFormat

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> { editingBudget = null; showBudgetDialog = true }
                        1 -> { editingGoal = null; showGoalDialog = true }
                        else -> { editingRecurring = null; showRecurringDialog = true }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Text(
                text = "Perencanaan Keuangan",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Anggaran") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Tabungan") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Rutin") })
            }

            when (selectedTab) {
                0 -> BudgetsTab(
                    state = state,
                    onAdd = { editingBudget = null; showBudgetDialog = true },
                    onEdit = { editingBudget = it; showBudgetDialog = true },
                    onDelete = onDeleteBudget
                )
                1 -> SavingsTab(
                    state = state,
                    onAdd = { editingGoal = null; showGoalDialog = true },
                    onEdit = { editingGoal = it; showGoalDialog = true },
                    onContribute = { contributingGoal = it },
                    onDelete = onDeleteSavingsGoal
                )
                else -> RecurringTab(
                    state = state,
                    onAdd = { editingRecurring = null; showRecurringDialog = true },
                    onEdit = { editingRecurring = it; showRecurringDialog = true },
                    onToggle = onToggleRecurring,
                    onDelete = onDeleteRecurring
                )
            }
        }
    }

    if (showBudgetDialog) {
        BudgetFormDialog(
            state = state,
            initial = editingBudget,
            onDismiss = { showBudgetDialog = false },
            onSave = { catId, amount, month, year ->
                onSaveBudget(editingBudget?.budget?.id, catId, amount, month, year)
                showBudgetDialog = false
            }
        )
    }

    if (showGoalDialog) {
        SavingsGoalDialog(
            initial = editingGoal,
            onDismiss = { showGoalDialog = false },
            onSave = { name, target, targetDate ->
                onSaveSavingsGoal(editingGoal?.id, name, target, targetDate)
                showGoalDialog = false
            }
        )
    }

    contributingGoal?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            state = state,
            onDismiss = { contributingGoal = null },
            onContribute = { amount, walletId ->
                onContributeSavings(goal.id, amount, walletId)
                contributingGoal = null
            }
        )
    }

    if (showRecurringDialog && state.wallets.isNotEmpty()) {
        RecurringFormDialog(
            state = state,
            initial = editingRecurring,
            onDismiss = { showRecurringDialog = false },
            onSave = { walletId, catId, type, amount, desc, freq, nextDate, active ->
                onSaveRecurring(editingRecurring?.id, walletId, catId, type, amount, desc, freq, nextDate, active)
                showRecurringDialog = false
            }
        )
    }
}

@Composable
private fun BudgetsTab(
    state: DompetKuUiState,
    onAdd: () -> Unit,
    onEdit: (BudgetSummary) -> Unit,
    onDelete: (String) -> Unit
) {
    val currency = state.settings.currencyFormat
    if (state.allBudgets.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
            EmptyStateCard(
                title = "Belum ada anggaran",
                subtitle = "Buat batas pengeluaran per kategori agar keuangan tetap terkendali.",
                actionLabel = "Buat Anggaran",
                onAction = onAdd
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(state.allBudgets, key = { it.budget.id }) { b ->
            val (statusColor, statusLabel) = when (b.alertLevel) {
                BudgetAlertLevel.NORMAL -> IncomeGreen to "Aman"
                BudgetAlertLevel.WARNING -> WarningAmber to "Mendekati Batas"
                BudgetAlertLevel.REACHED -> ExpenseRed to "Mencapai Batas"
                BudgetAlertLevel.EXCEEDED -> ExpenseRed to "Melebihi Batas!"
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = b.category?.name ?: "Kategori",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${Formatters.formatMonthYear(b.budget.month, b.budget.year)} • $statusLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor
                            )
                        }
                        Row {
                            IconButton(onClick = { onEdit(b) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { onDelete(b.budget.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = ExpenseRed)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (b.percentage / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = statusColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Terpakai: ${Formatters.formatRupiah(b.spent, currency)} (${b.percentage}%)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Sisa: ${Formatters.formatRupiah(b.remaining, currency)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (b.remaining < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Batas: ${Formatters.formatRupiah(b.budget.amount, currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SavingsTab(
    state: DompetKuUiState,
    onAdd: () -> Unit,
    onEdit: (SavingsGoalEntity) -> Unit,
    onContribute: (SavingsGoalEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    val currency = state.settings.currencyFormat
    if (state.savingsGoals.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
            EmptyStateCard(
                title = "Belum ada target tabungan",
                subtitle = "Buat target tabungan seperti dana darurat atau pembelian laptop.",
                actionLabel = "Buat Target",
                onAction = onAdd
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(state.savingsGoals, key = { it.goal.id }) { item ->
            val goal = item.goal
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = "Target tanggal: ${Formatters.formatDate(goal.targetDate, state.settings.dateFormat)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onEdit(goal) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { onDelete(goal.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = ExpenseRed)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Terkumpul: ${Formatters.formatRupiah(goal.savedAmount, currency)}", style = MaterialTheme.typography.bodyMedium)
                        Text("${item.percentage}%", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        text = "Sisa target: ${Formatters.formatRupiah(item.remaining, currency)} dari ${Formatters.formatRupiah(goal.targetAmount, currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onContribute(goal) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Savings, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Tambah Kontribusi")
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun RecurringTab(
    state: DompetKuUiState,
    onAdd: () -> Unit,
    onEdit: (RecurringTransactionEntity) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    val currency = state.settings.currencyFormat
    if (state.recurringTransactions.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
            EmptyStateCard(
                title = "Belum ada transaksi rutin",
                subtitle = "Jadwalkan tagihan internet, langganan, atau gaji bulanan secara otomatis.",
                actionLabel = "Tambah Transaksi Rutin",
                onAction = onAdd
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(state.recurringTransactions, key = { it.id }) { item ->
            val catName = state.categories.find { it.id == item.categoryId }?.name ?: "Kategori"
            val walletName = state.wallets.find { it.wallet.id == item.walletId }?.wallet?.name ?: "Dompet"
            val freqLabel = when (item.frequency) {
                RecurringFrequency.DAILY -> "Harian"
                RecurringFrequency.WEEKLY -> "Mingguan"
                RecurringFrequency.MONTHLY -> "Bulanan"
                RecurringFrequency.YEARLY -> "Tahunan"
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.description.ifBlank { catName },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "$freqLabel • $walletName • $catName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Berikutnya: ${Formatters.formatDate(item.nextExecutionDate, state.settings.dateFormat)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatRupiah(item.amount, currency),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (item.type == TransactionType.INCOME) IncomeGreen else ExpenseRed
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Switch(
                            checked = item.isActive,
                            onCheckedChange = { onToggle(item.id, it) }
                        )
                        Row {
                            IconButton(onClick = { onEdit(item) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { onDelete(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = ExpenseRed)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun BudgetFormDialog(
    state: DompetKuUiState,
    initial: BudgetSummary?,
    onDismiss: () -> Unit,
    onSave: (String, Long, Int, Int) -> Unit
) {
    val expenseCategories = state.categories.filter { it.type == CategoryType.EXPENSE }
    var selectedCatId by remember { mutableStateOf(initial?.budget?.categoryId ?: expenseCategories.firstOrNull()?.id.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.budget?.amount?.toString() ?: "") }
    val nowYm = YearMonth.now()
    val month = initial?.budget?.month ?: nowYm.monthValue
    val year = initial?.budget?.year ?: nowYm.year

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Buat Anggaran" else "Edit Anggaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DropdownSelector(
                    label = "Kategori Pengeluaran",
                    selectedName = expenseCategories.find { it.id == selectedCatId }?.name ?: "Pilih Kategori",
                    items = expenseCategories.map { it.id to it.name },
                    onSelect = { selectedCatId = it }
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all(Char::isDigit)) amountText = it },
                    label = { Text("Batas Anggaran (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Periode: ${Formatters.formatMonthYear(month, year)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            val amount = parseRupiahInput(amountText) ?: 0L
            Button(
                onClick = { onSave(selectedCatId, amount, month, year) },
                enabled = selectedCatId.isNotBlank() && amount > 0L
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun SavingsGoalDialog(
    initial: SavingsGoalEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Long, Long) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var targetText by remember { mutableStateOf(initial?.targetAmount?.toString() ?: "") }
    var monthsAhead by remember { mutableStateOf("6") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Buat Target Tabungan" else "Edit Target Tabungan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Target") },
                    placeholder = { Text("Misal: Beli Laptop") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { if (it.all(Char::isDigit)) targetText = it },
                    label = { Text("Nominal Target (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial == null) {
                    OutlinedTextField(
                        value = monthsAhead,
                        onValueChange = { if (it.all(Char::isDigit)) monthsAhead = it },
                        label = { Text("Target Tercapai (bulan lagi)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val target = parseRupiahInput(targetText) ?: 0L
            val months = (monthsAhead.toLongOrNull() ?: 6L).coerceIn(1L, 120L)
            val dateMillis = initial?.targetDate ?: LocalDate.now().plusMonths(months)
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            Button(
                onClick = { onSave(name, target, dateMillis) },
                enabled = name.isNotBlank() && target > 0L
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun ContributeGoalDialog(
    goal: SavingsGoalEntity,
    state: DompetKuUiState,
    onDismiss: () -> Unit,
    onContribute: (Long, String?) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    val walletOptions = listOf("" to "Tanpa potong saldo dompet") + state.wallets.map { it.wallet.id to "Potong dari ${it.wallet.name}" }
    var selectedWalletId by remember { mutableStateOf(state.wallets.firstOrNull()?.wallet?.id ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kontribusi: ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all(Char::isDigit)) amountText = it },
                    label = { Text("Nominal Kontribusi (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Sumber Dana",
                    selectedName = walletOptions.find { it.first == selectedWalletId }?.second ?: walletOptions.first().second,
                    items = walletOptions,
                    onSelect = { selectedWalletId = it }
                )
            }
        },
        confirmButton = {
            val amount = parseRupiahInput(amountText) ?: 0L
            Button(
                onClick = { onContribute(amount, selectedWalletId.ifBlank { null }) },
                enabled = amount > 0L
            ) { Text("Tambah") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun RecurringFormDialog(
    state: DompetKuUiState,
    initial: RecurringTransactionEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, TransactionType, Long, String, RecurringFrequency, Long, Boolean) -> Unit
) {
    var type by remember { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var walletId by remember { mutableStateOf(initial?.walletId ?: state.wallets.first().wallet.id) }
    val cats = state.categories.filter {
        it.type == if (type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
    }
    var categoryId by remember(type) { mutableStateOf(initial?.categoryId ?: cats.firstOrNull()?.id.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var frequency by remember { mutableStateOf(initial?.frequency ?: RecurringFrequency.MONTHLY) }

    val freqItems = listOf(
        RecurringFrequency.DAILY.name to "Harian",
        RecurringFrequency.WEEKLY.name to "Mingguan",
        RecurringFrequency.MONTHLY.name to "Bulanan",
        RecurringFrequency.YEARLY.name to "Tahunan"
    )
    val typeItems = listOf(
        TransactionType.EXPENSE.name to "Pengeluaran",
        TransactionType.INCOME.name to "Pemasukan"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Transaksi Rutin" else "Edit Transaksi Rutin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelector(
                    label = "Jenis",
                    selectedName = typeItems.find { it.first == type.name }?.second ?: "Pengeluaran",
                    items = typeItems,
                    onSelect = { type = TransactionType.valueOf(it) }
                )
                DropdownSelector(
                    label = "Dompet",
                    selectedName = state.wallets.find { it.wallet.id == walletId }?.wallet?.name ?: "Dompet",
                    items = state.wallets.map { it.wallet.id to it.wallet.name },
                    onSelect = { walletId = it }
                )
                DropdownSelector(
                    label = "Kategori",
                    selectedName = cats.find { it.id == categoryId }?.name ?: "Kategori",
                    items = cats.map { it.id to it.name },
                    onSelect = { categoryId = it }
                )
                DropdownSelector(
                    label = "Frekuensi",
                    selectedName = freqItems.find { it.first == frequency.name }?.second ?: "Bulanan",
                    items = freqItems,
                    onSelect = { frequency = RecurringFrequency.valueOf(it) }
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all(Char::isDigit)) amountText = it },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Keterangan") },
                    placeholder = { Text("Misal: Tagihan Internet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amount = parseRupiahInput(amountText) ?: 0L
            Button(
                onClick = {
                    val nextDate = initial?.nextExecutionDate ?: System.currentTimeMillis()
                    onSave(walletId, categoryId, type, amount, description, frequency, nextDate, initial?.isActive ?: true)
                },
                enabled = amount > 0L && categoryId.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
