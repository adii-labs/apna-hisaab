package com.financegrowth.app.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.financegrowth.app.data.ThemeMode
import com.financegrowth.app.data.TransactionEntity
import com.financegrowth.app.data.TxType
import com.financegrowth.app.data.UserSettings
import com.financegrowth.app.util.LocalStrings
import com.financegrowth.app.viewmodel.MainViewModel
import com.financegrowth.app.viewmodel.SourceWithBalance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: MainViewModel,
    settings: UserSettings,
    onLockNow: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current

    val sources by viewModel.sources.collectAsState()
    val sourcesWithBalance by viewModel.sourcesWithBalance.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val udhaarList by viewModel.udhaarList.collectAsState()
    val summary by viewModel.summary.collectAsState()
    val udhaarSummary by viewModel.udhaarSummary.collectAsState()
    val recentExpenseTitles by viewModel.recentExpenseTitles.collectAsState()
    val recentIncomeTitles by viewModel.recentIncomeTitles.collectAsState()

    // 0 = Home, 1 = Udhaar, 2 = History, 3 = Settings
    var currentTab by remember { mutableIntStateOf(0) }
    var pendingHistorySourceId by remember { mutableStateOf<Long?>(null) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    var showSourceDialog by remember { mutableStateOf(false) }
    var editingSourceWithBal by remember { mutableStateOf<SourceWithBalance?>(null) }

    var showTxSheet by remember { mutableStateOf(false) }
    var txSheetInitialType by remember { mutableStateOf(TxType.EXPENSE) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    var showBudgetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler {
        when {
            showTxSheet -> {
                showTxSheet = false
                editingTx = null
            }
            showSourceDialog -> {
                showSourceDialog = false
                editingSourceWithBal = null
            }
            showBudgetDialog -> {
                showBudgetDialog = false
            }
            currentTab != 0 -> {
                currentTab = 0
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime < 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTime = now
                    Toast.makeText(context, s.pressBackAgainToExit, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val topTitle = when (currentTab) {
        1 -> s.udhaarTitle
        2 -> s.tabHistory
        3 -> s.tabSettings
        else -> s.appTitle
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topTitle,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            val next = if (settings.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                            viewModel.setThemeMode(next)
                        }
                    ) {
                        Icon(
                            imageVector = if (settings.themeMode == ThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = s.themeLabel
                        )
                    }
                    if (settings.appLockEnabled && settings.appPasscode.isNotBlank()) {
                        IconButton(onClick = onLockNow) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = s.appLock)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = s.tabHome) },
                    label = { Text(s.tabHome, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.Handshake, contentDescription = s.tabUdhaar) },
                    label = { Text(s.tabUdhaar, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = s.tabHistory) },
                    label = { Text(s.tabHistory, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = s.tabSettings) },
                    label = { Text(s.tabSettings, maxLines = 1) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                0 -> HomeScreen(
                    summary = summary,
                    udhaarSummary = udhaarSummary,
                    sourcesWithBalance = sourcesWithBalance,
                    transactions = transactions,
                    monthlyBudget = settings.monthlyBudget,
                    hideBalance = settings.hideBalance,
                    onToggleHideBalance = { viewModel.setHideBalance(!settings.hideBalance) },
                    onAddSource = {
                        editingSourceWithBal = null
                        showSourceDialog = true
                    },
                    onEditSource = { swb ->
                        editingSourceWithBal = swb
                        showSourceDialog = true
                    },
                    onOpenSourceHistory = { srcId ->
                        pendingHistorySourceId = srcId
                        currentTab = 2
                    },
                    onQuickAction = { type ->
                        if (sources.isEmpty()) {
                            Toast.makeText(context, s.addSourceFirstToast, Toast.LENGTH_SHORT).show()
                            editingSourceWithBal = null
                            showSourceDialog = true
                        } else if (type == TxType.TRANSFER && sources.size < 2) {
                            Toast.makeText(context, s.needTwoSourcesToast, Toast.LENGTH_SHORT).show()
                        } else {
                            editingTx = null
                            txSheetInitialType = type
                            showTxSheet = true
                        }
                    },
                    onEditTransaction = { tx ->
                        editingTx = tx
                        txSheetInitialType = tx.type
                        showTxSheet = true
                    },
                    onDeleteTransactions = { list, updateBal ->
                        viewModel.deleteTransactions(list, updateBal)
                    },
                    onOpenUdhaar = { currentTab = 1 },
                    onOpenHistory = { currentTab = 2 },
                    onEditBudget = { showBudgetDialog = true }
                )

                1 -> UdhaarScreen(
                    udhaarList = udhaarList,
                    udhaarSummary = udhaarSummary,
                    sourcesWithBalance = sourcesWithBalance,
                    onAddUdhaar = { rec, adjustBal -> viewModel.addUdhaar(rec, adjustBal) },
                    onUpdateUdhaar = { viewModel.updateUdhaar(it) },
                    onSettleUdhaar = { rec, amt, src -> viewModel.settleUdhaar(rec, amt, src) },
                    onDeleteUdhaarRecords = { recs, updateBal -> viewModel.deleteUdhaarRecords(recs, updateBal) },
                    onNeedSourceToast = {
                        Toast.makeText(context, s.addSourceFirstToast, Toast.LENGTH_SHORT).show()
                        editingSourceWithBal = null
                        showSourceDialog = true
                    }
                )

                2 -> HistoryScreen(
                    transactions = transactions,
                    sources = sources,
                    initialSourceFilterId = pendingHistorySourceId,
                    onConsumeInitialSource = { pendingHistorySourceId = null },
                    onEditTransaction = { tx ->
                        editingTx = tx
                        txSheetInitialType = tx.type
                        showTxSheet = true
                    },
                    onDeleteTransactions = { list, updateBal ->
                        viewModel.deleteTransactions(list, updateBal)
                    },
                    onOpenUdhaar = { currentTab = 1 }
                )

                3 -> SettingsScreen(
                    settings = settings,
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onSetLanguage = { viewModel.setLanguage(it) },
                    onOpenBudgetDialog = { showBudgetDialog = true },
                    onSetAppLock = { enabled, pin -> viewModel.setAppLock(enabled, pin) },
                    onSetBiometric = { viewModel.setBiometricEnabled(it) }
                )
            }
        }
    }

    if (showSourceDialog) {
        AddEditSourceDialog(
            existing = editingSourceWithBal?.source,
            existingCurrentBalance = editingSourceWithBal?.currentBalance,
            onDismiss = {
                showSourceDialog = false
                editingSourceWithBal = null
            },
            onSave = { src, desiredBal -> viewModel.saveSourceWithCurrentBalance(src, desiredBal) },
            onDelete = { viewModel.deleteSource(it) }
        )
    }

    if (showTxSheet) {
        AddEditTransactionSheet(
            sourcesWithBalance = sourcesWithBalance,
            recentExpenseTitles = recentExpenseTitles,
            recentIncomeTitles = recentIncomeTitles,
            initialType = txSheetInitialType,
            existing = editingTx,
            onDismiss = {
                showTxSheet = false
                editingTx = null
            },
            onSave = { viewModel.saveTransaction(it) },
            onDeleteWithOption = { tx, updateBal -> viewModel.deleteTransactions(listOf(tx), updateBal) }
        )
    }

    if (showBudgetDialog) {
        MonthlyBudgetDialog(
            currentBudget = settings.monthlyBudget,
            onDismiss = { showBudgetDialog = false },
            onSave = { viewModel.setMonthlyBudget(it) }
        )
    }
}
