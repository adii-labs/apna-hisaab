package com.merakharch.app.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.merakharch.app.data.SourceEntity
import com.merakharch.app.data.ThemeMode
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.data.UserSettings
import com.merakharch.app.ui.theme.BrandBlue
import com.merakharch.app.util.LocalStrings
import com.merakharch.app.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: MainViewModel,
    settings: UserSettings,
    onRequestLockNow: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val sourcesWithBalance by viewModel.sourcesWithBalance.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val pendingSms by viewModel.pendingSmsList.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var historySourceFilterId by remember { mutableStateOf<Long?>(null) }

    var showSourceDialog by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<SourceEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    var sheetVisible by remember { mutableStateOf(false) }
    var sheetInitialType by remember { mutableStateOf(TxType.EXPENSE) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler {
        when {
            showBudgetDialog -> showBudgetDialog = false
            showSourceDialog -> {
                showSourceDialog = false
                editingSource = null
            }
            sheetVisible -> {
                sheetVisible = false
                editingTx = null
            }
            selectedTab != 0 -> {
                selectedTab = 0
                historySourceFilterId = null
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

    val tabTitle = when (selectedTab) {
        0 -> s.appTitle
        1 -> s.tabHistory
        else -> s.tabSettings
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = tabTitle, fontWeight = FontWeight.ExtraBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(
                        onClick = {
                            val next = when (settings.themeMode) {
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.SYSTEM
                            }
                            viewModel.setThemeMode(next)
                        }
                    ) {
                        val icon = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> Icons.Default.PhoneAndroid
                            ThemeMode.LIGHT -> Icons.Default.LightMode
                            ThemeMode.DARK -> Icons.Default.DarkMode
                        }
                        Icon(imageVector = icon, contentDescription = s.themeLabel)
                    }
                    if (settings.appLockEnabled) {
                        IconButton(onClick = onRequestLockNow) {
                            Icon(Icons.Default.Lock, contentDescription = s.appLock)
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = BrandBlue,
                    selectedTextColor = BrandBlue,
                    indicatorColor = BrandBlue.copy(alpha = 0.14f)
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = s.tabHome) },
                    label = { Text(s.tabHome) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = s.tabHistory) },
                    label = { Text(s.tabHistory) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = s.tabSettings) },
                    label = { Text(s.tabSettings) },
                    colors = navColors
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    summary = summary,
                    sourcesWithBalance = sourcesWithBalance,
                    monthlyBudget = settings.monthlyBudget,
                    recentTransactions = transactions,
                    pendingSmsList = pendingSms,
                    findMatchingSource = { sms -> viewModel.findBestMatchingSource(sms, sources) },
                    onAddSourceClick = {
                        editingSource = null
                        showSourceDialog = true
                    },
                    onEditSourceClick = { src ->
                        editingSource = src
                        showSourceDialog = true
                    },
                    onSourceCardClick = { src ->
                        historySourceFilterId = src.id
                        selectedTab = 1
                    },
                    onAddTransactionClick = { type ->
                        if (sources.isEmpty()) {
                            Toast.makeText(context, s.addSourceFirstToast, Toast.LENGTH_SHORT).show()
                            editingSource = null
                            showSourceDialog = true
                        } else if (type == TxType.TRANSFER && sources.size < 2) {
                            Toast.makeText(context, s.needTwoSourcesToast, Toast.LENGTH_SHORT).show()
                        } else {
                            editingTx = null
                            sheetInitialType = type
                            sheetVisible = true
                        }
                    },
                    onBudgetBannerClick = { showBudgetDialog = true },
                    onTransactionClick = { tx ->
                        editingTx = tx
                        sheetInitialType = tx.type
                        sheetVisible = true
                    },
                    onConfirmSms = { sms, src -> viewModel.confirmPendingSms(sms, src) },
                    onDismissSms = { viewModel.dismissPendingSms(it) },
                    onSeeAllClick = {
                        historySourceFilterId = null
                        selectedTab = 1
                    }
                )
                1 -> HistoryScreen(
                    transactions = transactions,
                    sources = sources,
                    initialSourceFilterId = historySourceFilterId,
                    onClearInitialSourceFilter = { historySourceFilterId = null },
                    onTransactionClick = { tx ->
                        editingTx = tx
                        sheetInitialType = tx.type
                        sheetVisible = true
                    }
                )
                2 -> SettingsScreen(
                    settings = settings,
                    onThemeChange = { viewModel.setThemeMode(it) },
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onOpenBudgetDialog = { showBudgetDialog = true },
                    onAppLockChange = { enabled, pin -> viewModel.setAppLock(enabled, pin) },
                    onBiometricChange = { viewModel.setBiometricEnabled(it) },
                    onSmsAutoReadChange = { viewModel.setSmsAutoRead(it) },
                    onAutoBackupToggle = { viewModel.setAutoBackupEnabled(it) },
                    onExportSeparateBackup = { viewModel.exportSeparateBackup(it) },
                    onRestoreBackupReplace = { viewModel.restoreFromFileReplace(it) }
                )
            }
        }
    }

    if (showBudgetDialog) {
        MonthlyBudgetDialog(
            currentBudget = settings.monthlyBudget,
            onDismiss = { showBudgetDialog = false },
            onSave = { viewModel.setMonthlyBudget(it) }
        )
    }

    if (showSourceDialog) {
        AddEditSourceDialog(
            existing = editingSource,
            onDismiss = {
                showSourceDialog = false
                editingSource = null
            },
            onSave = { viewModel.saveSource(it) },
            onDelete = if (editingSource != null) {
                { viewModel.deleteSource(it) }
            } else null
        )
    }

    if (sheetVisible) {
        AddEditTransactionSheet(
            initialType = sheetInitialType,
            sources = sources,
            existing = editingTx,
            onDismiss = {
                sheetVisible = false
                editingTx = null
            },
            onSave = { viewModel.saveTransaction(it) },
            onDelete = if (editingTx != null) {
                { viewModel.deleteTransaction(it) }
            } else null
        )
    }
}
