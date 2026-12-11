package com.dompetku.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dompetku.data.entity.CategoryType
import com.dompetku.data.entity.TransactionEntity
import com.dompetku.data.entity.TransactionType
import com.dompetku.domain.Formatters
import com.dompetku.domain.TransactionDetail
import com.dompetku.ui.DompetKuUiState
import com.dompetku.ui.components.EmptyStateCard
import com.dompetku.ui.components.TransactionItemCard
import com.dompetku.ui.components.parseRupiahInput
import com.dompetku.ui.theme.ExpenseRed
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TxDateFilter(val label: String) {
    ALL("Semua Tanggal"),
    TODAY("Hari Ini"),
    THIS_WEEK("Minggu Ini"),
    THIS_MONTH("Bulan Ini")
}

@Composable
fun TransactionsScreen(
    state: DompetKuUiState,
    initialDialogType: TransactionType? = null,
    initialEditingTx: TransactionDetail? = null,
    onClearInitialRequest: () -> Unit = {},
    onSaveTransaction: (
        existingId: String?,
        walletId: String,
        destinationWalletId: String?,
        type: TransactionType,
        categoryId: String?,
        amount: Long,
        description: String,
        transactionDate: Long
    ) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedWalletFilter by remember { mutableStateOf<String?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var selectedDateFilter by remember { mutableStateOf(TxDateFilter.ALL) }
    var visibleLimit by remember { mutableIntStateOf(30) }

    var showTxDialog by remember(initialDialogType, initialEditingTx) {
        mutableStateOf(initialDialogType != null || initialEditingTx != null)
    }
    var dialogInitialType by remember(initialDialogType) {
        mutableStateOf(initialDialogType ?: TransactionType.EXPENSE)
    }
    var editingTx by remember(initialEditingTx) {
        mutableStateOf(initialEditingTx?.transaction)
    }

    val zoneId = ZoneId.systemDefault()
    val now = LocalDate.now(zoneId)
    val filtered = remember(
        state.transactions,
        searchQuery,
        selectedTypeFilter,
        selectedWalletFilter,
        selectedCategoryFilter,
        selectedDateFilter
    ) {
        val startMillis = when (selectedDateFilter) {
            TxDateFilter.ALL -> Long.MIN_VALUE
            TxDateFilter.TODAY -> now.atStartOfDay(zoneId).toInstant().toEpochMilli()
            TxDateFilter.THIS_WEEK -> now.minusDays(6).atStartOfDay(zoneId).toInstant().toEpochMilli()
            TxDateFilter.THIS_MONTH -> now.withDayOfMonth(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
        state.transactions.filter { d ->
            val tx = d.transaction
            val matchesQuery = searchQuery.isBlank() ||
                tx.description.contains(searchQuery, ignoreCase = true) ||
                d.categoryName.contains(searchQuery, ignoreCase = true) ||
                d.walletName.contains(searchQuery, ignoreCase = true)
            val matchesType = selectedTypeFilter == null || tx.type == selectedTypeFilter
            val matchesWallet = selectedWalletFilter == null ||
                tx.walletId == selectedWalletFilter ||
                tx.destinationWalletId == selectedWalletFilter
            val matchesCategory = selectedCategoryFilter == null || tx.categoryId == selectedCategoryFilter
            val matchesDate = tx.transactionDate >= startMillis
            matchesQuery && matchesType && matchesWallet && matchesCategory && matchesDate
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTx = null
                    dialogInitialType = TransactionType.EXPENSE
                    showTxDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Transaksi")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Riwayat Transaksi", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari catatan, kategori, dompet...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Bersihkan")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Filter chips row: Type & Date
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TxDateFilter.entries.forEach { df ->
                        FilterChip(
                            selected = selectedDateFilter == df,
                            onClick = { selectedDateFilter = df },
                            label = { Text(df.label) }
                        )
                    }
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.INCOME,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                        },
                        label = { Text("Pemasukan") }
                    )
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.EXPENSE,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                        },
                        label = { Text("Pengeluaran") }
                    )
                    FilterChip(
                        selected = selectedTypeFilter == TransactionType.TRANSFER,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == TransactionType.TRANSFER) null else TransactionType.TRANSFER
                        },
                        label = { Text("Transfer") }
                    )
                }

                // Wallet & Category filter chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.wallets.forEach { w ->
                        FilterChip(
                            selected = selectedWalletFilter == w.wallet.id,
                            onClick = {
                                selectedWalletFilter = if (selectedWalletFilter == w.wallet.id) null else w.wallet.id
                            },
                            label = { Text(w.wallet.name) }
                        )
                    }
                    state.categories.forEach { c ->
                        FilterChip(
                            selected = selectedCategoryFilter == c.id,
                            onClick = {
                                selectedCategoryFilter = if (selectedCategoryFilter == c.id) null else c.id
                            },
                            label = { Text(c.name) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "Tidak ada transaksi ditemukan",
                        subtitle = "Ubah filter pencarian atau tambahkan transaksi baru.",
                        actionLabel = "Tambah Transaksi",
                        onAction = {
                            editingTx = null
                            dialogInitialType = TransactionType.EXPENSE
                            showTxDialog = true
                        }
                    )
                }
            } else {
                val visibleList = filtered.take(visibleLimit)
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleList, key = { it.transaction.id }) { detail ->
                        TransactionItemCard(
                            detail = detail,
                            currencyFormat = state.settings.currencyFormat,
                            dateFormat = state.settings.dateFormat,
                            onClick = {
                                editingTx = detail.transaction
                                dialogInitialType = detail.transaction.type
                                showTxDialog = true
                            }
                        )
                    }
                    if (filtered.size > visibleLimit) {
                        item {
                            OutlinedButton(
                                onClick = { visibleLimit += 30 },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Muat lebih banyak (${filtered.size - visibleLimit} lagi)")
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showTxDialog && state.wallets.isNotEmpty()) {
        TransactionFormDialog(
            state = state,
            initial = editingTx,
            initialType = dialogInitialType,
            onDismiss = {
                showTxDialog = false
                editingTx = null
                onClearInitialRequest()
            },
            onSave = { walletId, destId, type, catId, amount, desc, dateMillis ->
                onSaveTransaction(editingTx?.id, walletId, destId, type, catId, amount, desc, dateMillis)
                showTxDialog = false
                editingTx = null
                onClearInitialRequest()
            },
            onDelete = { id ->
                onDeleteTransaction(id)
                showTxDialog = false
                editingTx = null
                onClearInitialRequest()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionFormDialog(
    state: DompetKuUiState,
    initial: TransactionEntity?,
    initialType: TransactionType,
    onDismiss: () -> Unit,
    onSave: (String, String?, TransactionType, String?, Long, String, Long) -> Unit,
    onDelete: (String) -> Unit
) {
    var txType by remember { mutableStateOf(initial?.type ?: initialType) }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var selectedDateMillis by remember { mutableLongStateOf(initial?.transactionDate ?: System.currentTimeMillis()) }

    val wallets = state.wallets.map { it.wallet }
    var selectedWalletId by remember { mutableStateOf(initial?.walletId ?: wallets.first().id) }
    var selectedDestWalletId by remember {
        mutableStateOf(
            initial?.destinationWalletId ?: wallets.firstOrNull { it.id != selectedWalletId }?.id
        )
    }

    val filteredCategories = remember(txType, state.categories) {
        val catType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        state.categories.filter { it.type == catType }
    }
    var selectedCategoryId by remember(txType) {
        mutableStateOf(
            if (initial != null && initial.type == txType && initial.categoryId != null) {
                initial.categoryId
            } else {
                filteredCategories.firstOrNull()?.id
            }
        )
    }

    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (initial == null) "Catat Transaksi" else "Edit Transaksi")
                if (initial != null) {
                    IconButton(onClick = { onDelete(initial.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = ExpenseRed)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val types = listOf(
                        TransactionType.EXPENSE to "Keluar",
                        TransactionType.INCOME to "Masuk",
                        TransactionType.TRANSFER to "Transfer"
                    )
                    types.forEachIndexed { idx, (type, label) ->
                        SegmentedButton(
                            selected = txType == type,
                            onClick = { txType = type },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = types.size)
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all(Char::isDigit)) amountText = it },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Wallet selector
                DropdownSelector(
                    label = if (txType == TransactionType.TRANSFER) "Dompet Asal" else "Dompet",
                    selectedName = wallets.find { it.id == selectedWalletId }?.name ?: "Pilih Dompet",
                    items = wallets.map { it.id to it.name },
                    onSelect = { id ->
                        selectedWalletId = id
                        if (selectedDestWalletId == id) {
                            selectedDestWalletId = wallets.firstOrNull { it.id != id }?.id
                        }
                    }
                )

                if (txType == TransactionType.TRANSFER) {
                    DropdownSelector(
                        label = "Dompet Tujuan",
                        selectedName = wallets.find { it.id == selectedDestWalletId }?.name ?: "Pilih Dompet Tujuan",
                        items = wallets.filter { it.id != selectedWalletId }.map { it.id to it.name },
                        onSelect = { selectedDestWalletId = it }
                    )
                } else {
                    DropdownSelector(
                        label = "Kategori",
                        selectedName = filteredCategories.find { it.id == selectedCategoryId }?.name ?: "Pilih Kategori",
                        items = filteredCategories.map { it.id to it.name },
                        onSelect = { selectedCategoryId = it }
                    )
                }

                OutlinedTextField(
                    value = Formatters.formatDate(selectedDateMillis, state.settings.dateFormat),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tanggal") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = "Pilih Tanggal")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsedAmount = parseRupiahInput(amountText) ?: 0L
            val isTransferValid = txType != TransactionType.TRANSFER ||
                (!selectedDestWalletId.isNullOrBlank() && selectedDestWalletId != selectedWalletId)
            Button(
                onClick = {
                    onSave(
                        selectedWalletId,
                        selectedDestWalletId,
                        txType,
                        selectedCategoryId,
                        parsedAmount,
                        description,
                        selectedDateMillis
                    )
                },
                enabled = parsedAmount > 0L && isTransferValid
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { utcMillis ->
                        val localDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneId.of("UTC")).toLocalDate()
                        selectedDateMillis = localDate.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    label: String,
    selectedName: String,
    items: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    }
                )
            }
        }
    }
}
