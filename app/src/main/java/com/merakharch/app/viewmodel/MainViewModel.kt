package com.merakharch.app.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.merakharch.app.data.AppDatabase
import com.merakharch.app.data.PaymentMode
import com.merakharch.app.data.PendingSmsEntity
import com.merakharch.app.data.SettingsStore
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BalanceSummary(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val totalBalance: Double = 0.0,
    val cashBalance: Double = 0.0,
    val bankBalance: Double = 0.0,
    val currentMonthExpense: Double = 0.0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).transactionDao()
    private val settingsStore = SettingsStore(application)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val transactions: StateFlow<List<TransactionEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSmsList: StateFlow<List<PendingSmsEntity>> = dao.observePendingSms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val summary: StateFlow<BalanceSummary> = transactions.map { list ->
        var totalInc = 0.0
        var totalExp = 0.0
        var cashBal = 0.0
        var bankBal = 0.0
        var monthExp = 0.0

        for (tx in list) {
            val isInc = tx.type == TxType.INCOME
            if (isInc) {
                totalInc += tx.amount
                if (tx.paymentMode == PaymentMode.CASH) cashBal += tx.amount else bankBal += tx.amount
            } else {
                totalExp += tx.amount
                if (tx.paymentMode == PaymentMode.CASH) cashBal -= tx.amount else bankBal -= tx.amount
                if (Formatters.isInCurrentMonth(tx.dateMillis)) {
                    monthExp += tx.amount
                }
            }
        }

        BalanceSummary(
            totalIncome = totalInc,
            totalExpense = totalExp,
            totalBalance = totalInc - totalExp,
            cashBalance = cashBal,
            bankBalance = bankBal,
            currentMonthExpense = monthExp
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BalanceSummary())

    fun saveTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (tx.id == 0L) {
                dao.insert(tx)
            } else {
                dao.update(tx)
            }
            performAutoBackupQuietly()
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(tx)
            performAutoBackupQuietly()
            _messages.tryEmit("एंट्री हटा दी गई।")
        }
    }

    fun confirmPendingSms(sms: PendingSmsEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val isInc = sms.type == TxType.INCOME
            val tx = TransactionEntity(
                type = sms.type,
                amount = sms.amount,
                title = if (isInc) "बैंक/UPI से प्राप्त (${sms.sender})" else "बैंक/UPI खर्च (${sms.sender})",
                category = if (isInc) "पैसा मिला" else "अन्य",
                paymentMode = PaymentMode.BANK_UPI,
                dateMillis = sms.receivedAt,
                note = sms.snippet
            )
            dao.insert(tx)
            dao.deletePendingSms(sms)
            performAutoBackupQuietly()
            _messages.tryEmit("SMS एंट्री हिसाब में जुड़ गई।")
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
            performAutoBackupQuietly()
            _messages.tryEmit(if (amount > 0) "मासिक बजट सेट हो गया।" else "मासिक बजट हटा दिया गया।")
        }
    }

    fun setAppLock(enabled: Boolean, pin: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setAppLock(enabled, pin)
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

    fun onBackupFolderSelected(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                ctx.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) {
                // Ignore if system already persisted or provider doesn't support persistable
            }
            settingsStore.setBackupTreeUri(uri.toString())
            val ok = performAutoBackupQuietly()
            if (ok) {
                _messages.tryEmit("ऑटो-बैकअप फोल्डर सेट हो गया और बैकअप सेव हो गया!")
            } else {
                _messages.tryEmit("फोल्डर सेलेक्ट हुआ, लेकिन बैकअप लिखने की अनुमति नहीं मिली।")
            }
        }
    }

    fun triggerManualBackup() {
        viewModelScope.launch(Dispatchers.IO) {
            val uriStr = settingsStore.getSettingsOnce().backupTreeUri
            if (uriStr.isBlank()) {
                _messages.tryEmit("कृपया पहले बैकअप फोल्डर चुनें।")
                return@launch
            }
            val ok = performAutoBackupQuietly()
            _messages.tryEmit(if (ok) "बैकअप सफलतापूर्वक सेव हो गया!" else "बैकअप फेल हुआ, फोल्डर दोबारा चुनें।")
        }
    }

    fun restoreFromFile(fileUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val result = BackupManager.restoreFromFileUri(ctx, fileUri)
            applyRestoreResult(result.success, result.transactions, result.monthlyBudget, result.message)
        }
    }

    fun restoreFromFolder(treeUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val result = BackupManager.restoreFromTreeUri(ctx, treeUri)
            applyRestoreResult(result.success, result.transactions, result.monthlyBudget, result.message)
        }
    }

    private suspend fun applyRestoreResult(
        success: Boolean,
        items: List<TransactionEntity>,
        budget: Double,
        message: String
    ) {
        if (success) {
            dao.deleteAll()
            dao.insertAll(items)
            if (budget > 0.0) {
                settingsStore.setMonthlyBudget(budget)
            }
        }
        _messages.tryEmit(message)
    }

    private suspend fun performAutoBackupQuietly(): Boolean {
        val ctx = getApplication<Application>()
        val currentSettings = settingsStore.getSettingsOnce()
        if (currentSettings.backupTreeUri.isBlank()) return false
        val allTx = dao.getAllOnce()
        val ok = BackupManager.writeAutoBackup(
            context = ctx,
            treeUriString = currentSettings.backupTreeUri,
            transactions = allTx,
            monthlyBudget = currentSettings.monthlyBudget
        )
        if (ok) {
            settingsStore.setLastBackupTime(System.currentTimeMillis())
        }
        return ok
    }
}
