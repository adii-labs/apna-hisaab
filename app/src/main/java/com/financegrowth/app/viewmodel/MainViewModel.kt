package com.financegrowth.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.financegrowth.app.data.AppDatabase
import com.financegrowth.app.data.AppLang
import com.financegrowth.app.data.SettingsStore
import com.financegrowth.app.data.SourceEntity
import com.financegrowth.app.data.ThemeMode
import com.financegrowth.app.data.TransactionEntity
import com.financegrowth.app.data.TxType
import com.financegrowth.app.data.UdhaarEntity
import com.financegrowth.app.data.UdhaarType
import com.financegrowth.app.data.UserSettings
import com.financegrowth.app.util.DueStatus
import com.financegrowth.app.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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

data class UdhaarSummary(
    val totalToReceive: Double = 0.0,
    val totalToPay: Double = 0.0,
    val urgentDueCount: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).appDao()
    private val settingsStore = SettingsStore(application)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val sources: StateFlow<List<SourceEntity>> = dao.observeSources()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = dao.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val udhaarList: StateFlow<List<UdhaarEntity>> = dao.observeUdhaar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings?> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sourcesWithBalance: StateFlow<List<SourceWithBalance>> =
        combine(sources, transactions) { srcList, txList ->
            srcList.map { src ->
                var bal = src.openingBalance
                for (tx in txList) {
                    when (tx.type) {
                        TxType.INCOME, TxType.UDHAAR_IN -> if (tx.sourceId == src.id) bal += tx.amount
                        TxType.EXPENSE, TxType.UDHAAR_OUT -> if (tx.sourceId == src.id) bal -= tx.amount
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

            // Only real INCOME and EXPENSE count towards Income/Expense/Budget (Transfers & Udhaar excluded)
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

    val udhaarSummary: StateFlow<UdhaarSummary> = udhaarList.map { list ->
        var toReceive = 0.0
        var toPay = 0.0
        var urgent = 0
        for (u in list) {
            if (!u.isSettled) {
                if (u.type == UdhaarType.GIVEN) toReceive += u.remainingAmount
                else toPay += u.remainingAmount
                val st = Formatters.evaluateDueStatus(u.dateMillis, u.dueDateMillis)
                if (st == DueStatus.OVERDUE || st == DueStatus.DUE_TODAY || st == DueStatus.DUE_TOMORROW) {
                    urgent++
                }
            }
        }
        UdhaarSummary(totalToReceive = toReceive, totalToPay = toPay, urgentDueCount = urgent)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UdhaarSummary())

    private fun isHindiNow(): Boolean = (settings.value?.appLang ?: AppLang.EN) == AppLang.HI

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
        }
    }

    fun deleteSource(source: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteSource(source)
            _messages.tryEmit(if (isHindiNow()) "'${source.name}' हटा दिया गया।" else "'${source.name}' deleted.")
        }
    }

    fun saveTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (tx.id == 0L) dao.insertTransaction(tx) else dao.updateTransaction(tx)
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteTransaction(tx)
            _messages.tryEmit(if (isHindiNow()) "एंट्री हटा दी गई।" else "Transaction deleted.")
        }
    }

    /**
     * Adds an Udhaar record AND adjusts the chosen Source balance via a non-income/non-expense UDHAAR movement.
     */
    fun addUdhaar(record: UdhaarEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertUdhaar(record)
            val hi = isHindiNow()
            val isGiven = record.type == UdhaarType.GIVEN
            val txType = if (isGiven) TxType.UDHAAR_OUT else TxType.UDHAAR_IN
            val txTitle = if (isGiven) {
                if (hi) "उधार दिया: ${record.personName}" else "Udhaar Given: ${record.personName}"
            } else {
                if (hi) "उधार लिया: ${record.personName}" else "Udhaar Taken: ${record.personName}"
            }
            dao.insertTransaction(
                TransactionEntity(
                    type = txType,
                    amount = record.amount,
                    title = txTitle,
                    category = "Udhaar",
                    sourceId = record.sourceId,
                    sourceName = record.sourceName,
                    dateMillis = record.dateMillis,
                    note = record.note
                )
            )
            _messages.tryEmit(if (hi) "उधार रिकॉर्ड जुड़ गया!" else "Udhaar recorded!")
        }
    }

    /**
     * Settles full or partial Udhaar and updates the chosen Source balance accordingly.
     */
    fun settleUdhaar(record: UdhaarEntity, payAmount: Double, viaSource: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val applied = payAmount.coerceIn(0.0, record.remainingAmount)
            if (applied <= 0.0) return@launch

            val newSettled = record.settledAmount + applied
            val fullySettled = newSettled >= record.amount - 0.01

            dao.updateUdhaar(
                record.copy(
                    settledAmount = if (fullySettled) record.amount else newSettled,
                    isSettled = fullySettled,
                    settledDateMillis = if (fullySettled) System.currentTimeMillis() else record.settledDateMillis,
                    settledSourceName = viaSource.name
                )
            )

            val hi = isHindiNow()
            val isGiven = record.type == UdhaarType.GIVEN
            // If we GAVE udhaar, settling means we RECEIVED money back (UDHAAR_IN).
            // If we TOOK udhaar, settling means we PAID money back (UDHAAR_OUT).
            val txType = if (isGiven) TxType.UDHAAR_IN else TxType.UDHAAR_OUT
            val txTitle = if (isGiven) {
                if (hi) "उधार वापस मिला: ${record.personName}" else "Udhaar Received: ${record.personName}"
            } else {
                if (hi) "उधार चुकाया: ${record.personName}" else "Udhaar Paid: ${record.personName}"
            }
            dao.insertTransaction(
                TransactionEntity(
                    type = txType,
                    amount = applied,
                    title = txTitle,
                    category = "Udhaar",
                    sourceId = viaSource.id,
                    sourceName = viaSource.name,
                    dateMillis = System.currentTimeMillis(),
                    note = record.note
                )
            )

            _messages.tryEmit(
                if (fullySettled) {
                    if (hi) "उधार पूरा हुआ और इतिहास में सेव हो गया!" else "Udhaar settled & moved to history!"
                } else {
                    if (hi) "${Formatters.formatRupee(applied)} दर्ज हो गया।" else "${Formatters.formatRupee(applied)} recorded."
                }
            )
        }
    }

    fun deleteUdhaar(record: UdhaarEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteUdhaar(record)
            _messages.tryEmit(if (isHindiNow()) "उधार रिकॉर्ड हटा दिया गया।" else "Udhaar deleted.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch(Dispatchers.IO) { settingsStore.setThemeMode(mode) }
    }

    fun setLanguage(lang: AppLang) {
        viewModelScope.launch(Dispatchers.IO) { settingsStore.setLanguage(lang) }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.setMonthlyBudget(amount)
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
            if (!enabled) settingsStore.setBiometricEnabled(false)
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
        viewModelScope.launch(Dispatchers.IO) { settingsStore.setBiometricEnabled(enabled) }
    }
}
