package com.merakharch.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.merakharch.app.data.AppDatabase
import com.merakharch.app.data.AppLang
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

    // Null until DataStore loads so LockScreen and Language onboarding never race on cold start
    val settings: StateFlow<UserSettings?> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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

    private fun isHindiNow(): Boolean = (settings.value?.appLang ?: AppLang.HI) == AppLang.HI

    fun saveSource(source: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val hi = isHindiNow()
            if (source.id == 0L) {
                dao.insertSource(source)
                _messages.tryEmit(if (hi) "'${source.name}' जुड़ गया!" else "'${source.name}' added!")
            } else {
                dao.updateSource(source)
                _messages.tryEmit(if (hi) "'${source.name}' अपडेट हो गया।" else "'${source.name}' updated.")
            }
            performFixedAutoBackup()
        }
    }

    fun deleteSource(source: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteSource(source)
            performFixedAutoBackup()
            _messages.tryEmit(
                if (isHindiNow()) "'${source.name}' हटा दिया गया।" else "'${source.name}' deleted."
            )
        }
    }

    fun saveTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (tx.id == 0L) dao.insert(tx) else dao.update(tx)
            performFixedAutoBackup()
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(tx)
            performFixedAutoBackup()
            _messages.tryEmit(if (isHindiNow()) "एंट्री हटा दी गई।" else "Transaction deleted.")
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
            val hi = isHindiNow()
            val isInc = sms.type == TxType.INCOME
            val tx = TransactionEntity(
                type = sms.type,
                amount = sms.amount,
                title = if (isInc) {
                    if (hi) "${targetSource.name} में पैसा आया" else "Received in ${targetSource.name}"
                } else {
                    if (hi) "${targetSource.name} से खर्च" else "Spent from ${targetSource.name}"
                },
                category = if (isInc) "Received" else "Other",
                sourceId = targetSource.id,
                sourceName = targetSource.name,
                dateMillis = sms.receivedAt,
                note = sms.snippet
            )
            dao.insert(tx)
            dao.deletePendingSms(sms)
            performFixedAutoBackup()
            _messages.tryEmit(
                if (hi) "'${targetSource.name}' में SMS जुड़ गया।" else "SMS added to '${targetSource.name}'."
            )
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

    fun setLanguage(lang: AppLang) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setLanguage(lang)
        }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setMonthlyBudget(amount)
            performFixedAutoBackup()
            val hi = isHindiNow()
            _messages.tryEmit(
                if (amount > 0) {
                    if (hi) "मासिक बजट सेट हो गया।" else "Monthly budget updated."
                } else {
                    if (hi) "मासिक बजट हटा दिया गया।" else "Monthly budget cleared."
                }
            )
        }
    }

    fun setAppLock(enabled: Boolean, passcode: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setAppLock(enabled, passcode)
            if (!enabled) {
                settingsStore.setBiometricEnabled(false)
            }
            val hi = isHindiNow()
            _messages.tryEmit(
                if (enabled) {
                    if (hi) "ऐप PIN लॉक चालू हो गया।" else "App PIN Lock enabled."
                } else {
                    if (hi) "ऐप लॉक बंद कर दिया गया।" else "App Lock disabled."
                }
            )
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
            val hi = isHindiNow()
            _messages.tryEmit(
                if (enabled) {
                    if (hi) "SMS ऑटो-रीड चालू हो गया।" else "SMS Auto-Read enabled."
                } else {
                    if (hi) "SMS ऑटो-रीड बंद हो गया।" else "SMS Auto-Read disabled."
                }
            )
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setAutoBackupEnabled(enabled)
            if (enabled) performFixedAutoBackup()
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
            val hi = isHindiNow()
            _messages.tryEmit(
                if (ok) {
                    if (hi) "बैकअप फाइल सेव हो गई!" else "Backup saved successfully!"
                } else {
                    if (hi) "बैकअप सेव करने में समस्या आई।" else "Failed to save backup."
                }
            )
        }
    }

    fun restoreFromFileReplace(fileUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val result = BackupManager.restoreFromFileUri(ctx, fileUri)
            if (result.success) {
                dao.deleteAll()
                dao.deleteAllSources()
                if (result.sources.isNotEmpty()) dao.insertSources(result.sources)
                if (result.transactions.isNotEmpty()) dao.insertAll(result.transactions)
                settingsStore.setMonthlyBudget(result.monthlyBudget)
                performFixedAutoBackup()
            }
            val hi = isHindiNow()
            _messages.tryEmit(
                if (result.success) {
                    if (hi) "${result.sources.size} सोर्स और ${result.transactions.size} एंट्री रीस्टोर हो गईं!"
                    else "Restored ${result.sources.size} sources and ${result.transactions.size} entries!"
                } else {
                    if (hi) "गलत या खराब बैकअप फाइल।" else "Invalid backup file."
                }
            )
        }
    }

    private suspend fun performFixedAutoBackup() {
        val current = settingsStore.getSettingsOnce()
        if (!current.autoBackupEnabled) return
        val ctx = getApplication<Application>()
        val ok = BackupManager.writeFixedAutoBackup(
            context = ctx,
            sources = dao.getSourcesOnce(),
            transactions = dao.getAllOnce(),
            monthlyBudget = current.monthlyBudget
        )
        if (ok) {
            settingsStore.setLastBackupTime(System.currentTimeMillis())
        }
    }
}
