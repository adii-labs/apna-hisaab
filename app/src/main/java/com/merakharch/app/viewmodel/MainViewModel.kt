package com.merakharch.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.merakharch.app.data.AppDatabase
import com.merakharch.app.data.PendingSmsEntity
import com.merakharch.app.data.SettingsStore
import com.merakharch.app.data.SourceEntity
import com.merakharch.app.data.ThemeMode
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.data.UserSettings
import com.merakharch.app.util.BackupManager
import com.merakharch.app.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SourceWithBalance(
    val source: SourceEntity,
    val currentBalance: Double
)

data class BalanceSummary(
    val totalBalance: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val currentMonthExpense: Double = 0.0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).transactionDao()
    private val settingsStore = SettingsStore(application)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val sources: StateFlow<List<SourceEntity>> = dao.observeSources()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSmsList: StateFlow<List<PendingSmsEntity>> = dao.observePendingSms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val sourcesWithBalance: StateFlow<List<SourceWithBalance>> =
        combine(sources, transactions) { srcList, txList ->
            srcList.map { src ->
                var bal = src.openingBalance
                for (tx in txList) {
                    when (tx.type) {
                        TxType.INCOME -> if (tx.sourceId == src.id) bal += tx.amount
                        TxType.EXPENSE -> if (tx.sourceId == src.id) bal -= tx.amount
                        TxType.TRANSFER -> {
                            if (tx.sourceId == src.id) bal -= tx.amount
                            if (tx.toSourceId == src.id) bal += tx.amount
                        }
                    }
                }
                SourceWithBalance(source = src, currentBalance = bal)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summary: StateFlow<BalanceSummary> =
        combine(sourcesWithBalance, transactions) { swb, txList ->
            val totalBal = swb.sumOf { it.currentBalance }
            var totalInc = 0.0
            var totalExp = 0.0
            var monthExp = 0.0

            // Transfers are intentionally excluded from income and expense totals
            for (tx in txList) {
                if (tx.type == TxType.INCOME) {
                    totalInc += tx.amount
                } else if (tx.type == TxType.EXPENSE) {
                    totalExp += tx.amount
                    if (Formatters.isInCurrentMonth(tx.dateMillis)) {
                        monthExp += tx.amount
                    }
                }
            }

            BalanceSummary(
                totalBalance = totalBal,
                totalIncome = totalInc,
                totalExpense = totalExp,
                currentMonthExpense = monthExp
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BalanceSummary())

    fun saveSource(source: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (source.id == 0L) {
                dao.insertSource(source)
                _messages.tryEmit("'${source.name}' सोर्स जुड़ गया!")
            } else {
                dao.updateSource(source)
                _messages.tryEmit("'${source.name}' अपडेट हो गया।")
            }
            performFixedAutoBackup()
        }
    }

    fun deleteSource(source: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteSource(source)
            performFixedAutoBackup()
            _messages.tryEmit("'${source.name}' हटा दिया गया (पुरानी एंट्री सुरक्षित हैं)।")
        }
    }

    fun saveTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (tx.id == 0L) {
                dao.insert(tx)
            } else {
                dao.update(tx)
            }
            performFixedAutoBackup()
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(tx)
            performFixedAutoBackup()
            _messages.tryEmit("एंट्री हटा दी गई।")
        }
    }

    fun findBestMatchingSource(sms: PendingSmsEntity, srcList: List<SourceEntity>): SourceEntity? {
        if (srcList.isEmpty()) return null
        if (sms.detectedBankKey.isNotBlank() && sms.detectedBankKey != "BANK") {
            val exactKey = srcList.firstOrNull { it.iconKey.equals(sms.detectedBankKey, ignoreCase = true) }
            if (exactKey != null) return exactKey
        }
        val senderLower = sms.sender.lowercase()
        val byName = srcList.firstOrNull { src ->
            val token = src.name.lowercase().split(" ").firstOrNull().orEmpty()
            token.length >= 3 && (senderLower.contains(token) || sms.snippet.lowercase().contains(token))
        }
        if (byName != null) return byName
        return srcList.firstOrNull { it.iconKey != "CASH" } ?: srcList.first()
    }

    fun confirmPendingSms(sms: PendingSmsEntity, targetSource: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val isInc = sms.type == TxType.INCOME
            val tx = TransactionEntity(
                type = sms.type,
                amount = sms.amount,
                title = if (isInc) "${targetSource.name} में पैसा आया" else "${targetSource.name} से खर्च",
                category = if (isInc) "पैसा मिला" else "अन्य",
                sourceId = targetSource.id,
                sourceName = targetSource.name,
                dateMillis = sms.receivedAt,
                note = sms.snippet
            )
            dao.insert(tx)
            dao.deletePendingSms(sms)
            performFixedAutoBackup()
            _messages.tryEmit("'${targetSource.name}' में SMS एंट्री जुड़ गई।")
        }
    }

    fun dismissPendingSms(sms: PendingSmsEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deletePendingSms(sms)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setThemeMode(mode)
        }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setMonthlyBudget(amount)
            performFixedAutoBackup()
            _messages.tryEmit(if (amount > 0) "मासिक बजट सेट हो गया।" else "मासिक बजट हटा दिया गया।")
        }
    }

    fun setAppLock(enabled: Boolean, passcode: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setAppLock(enabled, passcode)
            if (!enabled) {
                settingsStore.setBiometricEnabled(false)
            }
            _messages.tryEmit(if (enabled) "ऐप लॉक चालू हो गया।" else "ऐप लॉक बंद कर दिया गया।")
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setBiometricEnabled(enabled)
        }
    }

    fun setSmsAutoRead(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setSmsAutoReadEnabled(enabled)
            _messages.tryEmit(if (enabled) "SMS ऑटो-रीड चालू हो गया।" else "SMS ऑटो-रीड बंद कर दिया गया।")
        }
    }

    fun exportSeparateBackup(targetUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val ok = BackupManager.exportToUri(
                context = ctx,
                targetUri = targetUri,
                sources = dao.getSourcesOnce(),
                transactions = dao.getAllOnce(),
                monthlyBudget = settingsStore.getSettingsOnce().monthlyBudget
            )
            _messages.tryEmit(if (ok) "अलग बैकअप फाइल सेव हो गई!" else "बैकअप सेव करने में समस्या आई।")
        }
    }

    fun restoreFromFileReplace(fileUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val result = BackupManager.restoreFromFileUri(ctx, fileUri)
            if (result.success) {
                dao.deleteAll()
                dao.deleteAllSources()
                if (result.sources.isNotEmpty()) {
                    dao.insertSources(result.sources)
                }
                if (result.transactions.isNotEmpty()) {
                    dao.insertAll(result.transactions)
                }
                settingsStore.setMonthlyBudget(result.monthlyBudget)
                performFixedAutoBackup()
            }
            _messages.tryEmit(result.message)
        }
    }

    private suspend fun performFixedAutoBackup() {
        val ctx = getApplication<Application>()
        val ok = BackupManager.writeFixedAutoBackup(
            context = ctx,
            sources = dao.getSourcesOnce(),
            transactions = dao.getAllOnce(),
            monthlyBudget = settingsStore.getSettingsOnce().monthlyBudget
        )
        if (ok) {
            settingsStore.setLastBackupTime(System.currentTimeMillis())
        }
    }
}
