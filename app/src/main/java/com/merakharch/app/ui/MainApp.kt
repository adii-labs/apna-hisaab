package com.merakharch.app.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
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
import com.merakharch.app.data.ThemeMode
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: MainViewModel,
    onRequestLockNow: () -> Unit
) {
    val context = LocalContext.current
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val pendingSms by viewModel.pendingSmsList.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var sheetVisible by remember { mutableStateOf(false) }
    var sheetInitialType by remember { mutableStateOf(TxType.EXPENSE) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    // Show user messages as Toasts
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    // Smooth Back Button Handling:
    // 1) Close open sheet -> 2) Return to Home tab -> 3) Double-back press to exit
    BackHandler {
        when {
            sheetVisible -> {
                sheetVisible = false
                editingTx = null
            }
            selectedTab != 0 -> {
                selectedTab = 0
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime < 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTime = now
                    Toast.makeText(context, "बंद करने के लिए फिर से बैक दबाएं", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val tabTitle = when (selectedTab) {
        0 -> "मेरा खर्च"
        1 -> "हिसाब और रिपोर्ट"
        else -> "सेटिंग्स"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tabTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(
                        onClick = {
                            val next = when (settings.themeMode) {
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.SYSTEM
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                            }
                            viewModel.setThemeMode(next)
                        }
                    ) {
                        Icon(
                            imageVector = if (settings.themeMode == ThemeMode.DARK) Icons.Default.LightMode
                            else Icons.Default.DarkMode,
                            contentDescription = "थीम बदलें"
                        )
                    }
                    if (settings.appLockEnabled) {
                        IconButton(onClick = onRequestLockNow) {
                            Icon(Icons.Default.Lock, contentDescription = "ऐप लॉक करें")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "होम") },
                    label = { Text("होम") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "हिसाब") },
                    label = { Text("हिसाब") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "सेटिंग्स") },
                    label = { Text("सेटिंग्स") }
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
                    monthlyBudget = settings.monthlyBudget,
                    recentTransactions = transactions,
                    pendingSmsList = pendingSms,
                    onAddClick = { type ->
                        editingTx = null
                        sheetInitialType = type
                        sheetVisible = true
                    },
                    onTransactionClick = { tx ->
                        editingTx = tx
                        sheetInitialType = tx.type
                        sheetVisible = true
                    },
                    onConfirmSms = { viewModel.confirmPendingSms(it) },
                    onDismissSms = { viewModel.dismissPendingSms(it) },
                    onSeeAllClick = { selectedTab = 1 }
                )
                1 -> HistoryScreen(
                    transactions = transactions,
                    onTransactionClick = { tx ->
                        editingTx = tx
                        sheetInitialType = tx.type
                        sheetVisible = true
                    }
                )
                2 -> SettingsScreen(
                    settings = settings,
                    onThemeChange = { viewModel.setThemeMode(it) },
                    onBudgetSave = { viewModel.setMonthlyBudget(it) },
                    onAppLockChange = { enabled, pin -> viewModel.setAppLock(enabled, pin) },
                    onBiometricChange = { viewModel.setBiometricEnabled(it) },
                    onSmsAutoReadChange = { viewModel.setSmsAutoRead(it) },
                    onBackupFolderPicked = { viewModel.onBackupFolderSelected(it) },
                    onManualBackup = { viewModel.triggerManualBackup() },
                    onRestoreFilePicked = { viewModel.restoreFromFile(it) }
                )
            }
        }
    }

    if (sheetVisible) {
        AddEditTransactionSheet(
            initialType = sheetInitialType,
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
