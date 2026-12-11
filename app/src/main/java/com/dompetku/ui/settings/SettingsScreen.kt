package com.dompetku.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.dompetku.BuildConfig
import com.dompetku.data.preferences.CurrencyFormatOption
import com.dompetku.data.preferences.DateFormatOption
import com.dompetku.ui.DompetKuUiState
import java.time.LocalDate

@Composable
fun SettingsScreen(
    state: DompetKuUiState,
    onSetDarkMode: (Boolean) -> Unit,
    onSetDateFormat: (DateFormatOption) -> Unit,
    onSetCurrencyFormat: (CurrencyFormatOption) -> Unit,
    onSetPin: (String?) -> Unit,
    onBackup: (Uri) -> Unit,
    onRestore: (Uri) -> Unit,
    onManageWallets: () -> Unit
) {
    var showDateDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onBackup(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Pengaturan", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.padding(6.dp))
                            Column {
                                Text("Dark Mode", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (state.settings.isDarkMode) "Aktif (Navy Gelap)" else "Nonaktif (Light Mode)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = state.settings.isDarkMode,
                            onCheckedChange = onSetDarkMode
                        )
                    }

                    SettingsClickableRow(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "Kelola Dompet",
                        subtitle = "${state.wallets.size} dompet aktif",
                        onClick = onManageWallets
                    )

                    SettingsClickableRow(
                        icon = Icons.Rounded.Info,
                        title = "Format Mata Uang",
                        subtitle = state.settings.currencyFormat.label,
                        onClick = { showCurrencyDialog = true }
                    )

                    SettingsClickableRow(
                        icon = Icons.Rounded.Info,
                        title = "Format Tanggal",
                        subtitle = state.settings.dateFormat.label,
                        onClick = { showDateDialog = true }
                    )

                    SettingsClickableRow(
                        icon = Icons.Rounded.Lock,
                        title = "PIN Aplikasi",
                        subtitle = if (state.settings.isPinEnabled) "Aktif (ketuk untuk ubah/nonaktifkan)" else "Nonaktif",
                        onClick = { showPinDialog = true }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Cadangkan & Pulihkan Data", style = MaterialTheme.typography.titleMedium)
                    SettingsClickableRow(
                        icon = Icons.Rounded.Backup,
                        title = "Backup Database",
                        subtitle = "Simpan seluruh data keuangan ke file JSON",
                        onClick = { backupLauncher.launch("DompetKu_Backup_${LocalDate.now()}.json") }
                    )
                    SettingsClickableRow(
                        icon = Icons.Rounded.Restore,
                        title = "Restore Database",
                        subtitle = "Pulihkan data dari file backup JSON",
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tentang DompetKu", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Versi ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • Offline-First",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showDateDialog) {
        AlertDialog(
            onDismissRequest = { showDateDialog = false },
            title = { Text("Pilih Format Tanggal") },
            text = {
                Column {
                    DateFormatOption.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetDateFormat(opt)
                                    showDateDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = state.settings.dateFormat == opt, onClick = {
                                onSetDateFormat(opt)
                                showDateDialog = false
                            })
                            Text(opt.label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDateDialog = false }) { Text("Tutup") } }
        )
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Pilih Format Rupiah") },
            text = {
                Column {
                    CurrencyFormatOption.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetCurrencyFormat(opt)
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = state.settings.currencyFormat == opt, onClick = {
                                onSetCurrencyFormat(opt)
                                showCurrencyDialog = false
                            })
                            Text(opt.label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCurrencyDialog = false }) { Text("Tutup") } }
        )
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Atur PIN Aplikasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Masukkan 4-6 digit PIN untuk mengunci aplikasi saat dibuka.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("PIN Baru (4-6 digit)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetPin(newPin)
                        showPinDialog = false
                    },
                    enabled = newPin.length >= 4
                ) { Text("Simpan PIN") }
            },
            dismissButton = {
                Row {
                    if (state.settings.isPinEnabled) {
                        TextButton(onClick = {
                            onSetPin(null)
                            showPinDialog = false
                        }) { Text("Nonaktifkan PIN") }
                    }
                    TextButton(onClick = { showPinDialog = false }) { Text("Batal") }
                }
            }
        )
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore Database?") },
            text = {
                Text("Proses restore akan mengganti data saat ini dengan data dari file backup secara aman. Lanjutkan?")
            },
            confirmButton = {
                Button(onClick = {
                    onRestore(uri)
                    pendingRestoreUri = null
                }) { Text("Pulihkan") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.padding(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
