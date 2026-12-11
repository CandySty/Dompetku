package com.dompetku.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dompetku.data.entity.TransactionType
import com.dompetku.domain.TransactionDetail
import com.dompetku.ui.DompetKuUiState
import com.dompetku.ui.MainViewModel
import com.dompetku.ui.budgets.BudgetsAndSavingsScreen
import com.dompetku.ui.dashboard.DashboardScreen
import com.dompetku.ui.reports.ReportsScreen
import com.dompetku.ui.settings.SettingsScreen
import com.dompetku.ui.transactions.TransactionsScreen
import com.dompetku.ui.wallets.WalletsScreen

sealed class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Dashboard : BottomNavDestination("beranda", "Beranda", Icons.Rounded.Home)
    data object Transactions : BottomNavDestination("transaksi", "Transaksi", Icons.Rounded.ReceiptLong)
    data object Budgets : BottomNavDestination("anggaran", "Anggaran", Icons.Rounded.PieChart)
    data object Reports : BottomNavDestination("laporan", "Laporan", Icons.Rounded.Assessment)
    data object Settings : BottomNavDestination("pengaturan", "Pengaturan", Icons.Rounded.Settings)
}

private const val ROUTE_WALLETS = "dompet"

@Composable
fun DompetKuAppShell(
    viewModel: MainViewModel,
    state: DompetKuUiState
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var pendingTxType by remember { mutableStateOf<TransactionType?>(null) }
    var pendingEditTx by remember { mutableStateOf<TransactionDetail?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val bottomItems = listOf(
        BottomNavDestination.Dashboard,
        BottomNavDestination.Transactions,
        BottomNavDestination.Budgets,
        BottomNavDestination.Reports,
        BottomNavDestination.Settings
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomItems.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = { navigateTopLevel(item.route) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavDestination.Dashboard.route) {
                DashboardScreen(
                    state = state,
                    onAddTransaction = {
                        pendingEditTx = null
                        pendingTxType = TransactionType.EXPENSE
                        navigateTopLevel(BottomNavDestination.Transactions.route)
                    },
                    onTransfer = {
                        pendingEditTx = null
                        pendingTxType = TransactionType.TRANSFER
                        navigateTopLevel(BottomNavDestination.Transactions.route)
                    },
                    onManageWallets = { navController.navigate(ROUTE_WALLETS) },
                    onViewReports = { navigateTopLevel(BottomNavDestination.Reports.route) },
                    onManageBudgets = { navigateTopLevel(BottomNavDestination.Budgets.route) },
                    onViewAllTransactions = {
                        pendingEditTx = null
                        pendingTxType = null
                        navigateTopLevel(BottomNavDestination.Transactions.route)
                    },
                    onEditTransaction = { detail ->
                        pendingTxType = null
                        pendingEditTx = detail
                        navigateTopLevel(BottomNavDestination.Transactions.route)
                    }
                )
            }

            composable(BottomNavDestination.Transactions.route) {
                TransactionsScreen(
                    state = state,
                    initialDialogType = pendingTxType,
                    initialEditingTx = pendingEditTx,
                    onClearInitialRequest = {
                        pendingTxType = null
                        pendingEditTx = null
                    },
                    onSaveTransaction = viewModel::saveTransaction,
                    onDeleteTransaction = viewModel::deleteTransaction
                )
            }

            composable(BottomNavDestination.Budgets.route) {
                BudgetsAndSavingsScreen(
                    state = state,
                    onSaveBudget = viewModel::saveBudget,
                    onDeleteBudget = viewModel::deleteBudget,
                    onSaveSavingsGoal = viewModel::saveSavingsGoal,
                    onContributeSavings = viewModel::contributeToSavingsGoal,
                    onDeleteSavingsGoal = viewModel::deleteSavingsGoal,
                    onSaveRecurring = viewModel::saveRecurringTransaction,
                    onToggleRecurring = viewModel::toggleRecurringActive,
                    onDeleteRecurring = viewModel::deleteRecurringTransaction
                )
            }

            composable(BottomNavDestination.Reports.route) {
                ReportsScreen(
                    state = state,
                    computeCategoryBreakdown = viewModel::computeCategoryBreakdown,
                    onExportExcel = { uri, period, list ->
                        viewModel.exportExcel(context, uri, period, list)
                    },
                    onExportPdf = { uri, period, list ->
                        viewModel.exportPdf(context, uri, period, list)
                    },
                    onPrintPdf = { period, list ->
                        viewModel.printPdf(context, period, list)
                    }
                )
            }

            composable(BottomNavDestination.Settings.route) {
                SettingsScreen(
                    state = state,
                    onSetDarkMode = viewModel::setDarkMode,
                    onSetDateFormat = viewModel::setDateFormat,
                    onSetCurrencyFormat = viewModel::setCurrencyFormat,
                    onSetPin = viewModel::setPin,
                    onBackup = { uri -> viewModel.backupDatabase(context, uri) },
                    onRestore = { uri -> viewModel.restoreDatabase(context, uri) },
                    onManageWallets = { navController.navigate(ROUTE_WALLETS) }
                )
            }

            composable(ROUTE_WALLETS) {
                WalletsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onAddWallet = viewModel::addWallet,
                    onUpdateWallet = viewModel::updateWallet,
                    onDeleteWallet = viewModel::deleteWallet
                )
            }
        }
    }
}
