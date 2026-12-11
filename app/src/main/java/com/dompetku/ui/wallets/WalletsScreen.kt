package com.dompetku.ui.wallets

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dompetku.data.entity.WalletEntity
import com.dompetku.domain.Formatters
import com.dompetku.domain.WalletWithBalance
import com.dompetku.ui.DompetKuUiState
import com.dompetku.ui.components.parseRupiahInput
import com.dompetku.ui.theme.ExpenseRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    state: DompetKuUiState,
    onBack: () -> Unit,
    onAddWallet: (String, Long) -> Unit,
    onUpdateWallet: (WalletEntity, String, Long) -> Unit,
    onDeleteWallet: (String, Boolean) -> Unit
) {
    var showFormDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletWithBalance?>(null) }
    var deletingWallet by remember { mutableStateOf<WalletWithBalance?>(null) }

    val currency = state.settings.currencyFormat

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kelola Dompet") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingWallet = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Dompet")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Total Saldo Seluruh Dompet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatRupiah(state.totalBalance, currency),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            items(state.wallets, key = { it.wallet.id }) { item ->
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
                                text = item.wallet.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Saldo terkini: ${Formatters.formatRupiah(item.currentBalance, currency)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Saldo awal: ${Formatters.formatRupiah(item.wallet.initialBalance, currency)} • ${item.transactionCount} transaksi",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            editingWallet = item
                            showFormDialog = true
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Dompet")
                        }
                        IconButton(
                            onClick = { deletingWallet = item },
                            enabled = state.wallets.size > 1
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Hapus Dompet",
                                tint = if (state.wallets.size > 1) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showFormDialog) {
        WalletFormDialog(
            initial = editingWallet?.wallet,
            onDismiss = { showFormDialog = false },
            onSave = { name, initialBalance ->
                val existing = editingWallet?.wallet
                if (existing == null) {
                    onAddWallet(name, initialBalance)
                } else {
                    onUpdateWallet(existing, name, initialBalance)
                }
                showFormDialog = false
            }
        )
    }

    deletingWallet?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingWallet = null },
            title = { Text("Hapus Dompet?") },
            text = {
                val msg = if (target.transactionCount > 0) {
                    "Dompet '${target.wallet.name}' masih memiliki ${target.transactionCount} transaksi terkait. Menghapus dompet juga akan menghapus seluruh transaksi tersebut agar saldo tetap konsisten."
                } else {
                    "Yakin ingin menghapus dompet '${target.wallet.name}'?"
                }
                Text(msg)
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWallet(target.wallet.id, true)
                        deletingWallet = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(if (target.transactionCount > 0) "Hapus Beserta Transaksi" else "Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingWallet = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun WalletFormDialog(
    initial: WalletEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var balanceText by remember { mutableStateOf(initial?.initialBalance?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Dompet" else "Edit Dompet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Dompet") },
                    placeholder = { Text("Misal: Rekening Bank, E-Wallet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { input ->
                        if (input.all(Char::isDigit)) balanceText = input
                    },
                    label = { Text("Saldo Awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bal = parseRupiahInput(balanceText) ?: 0L
                    onSave(name, bal)
                },
                enabled = name.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
