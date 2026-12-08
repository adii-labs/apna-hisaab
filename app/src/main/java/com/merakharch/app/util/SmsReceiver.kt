package com.merakharch.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.merakharch.app.data.AppDatabase
import com.merakharch.app.data.PendingSmsEntity
import com.merakharch.app.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages.firstOrNull()?.displayOriginatingAddress ?: "Bank/UPI"
        val fullBody = messages.joinToString(separator = "") { it.displayMessageBody ?: "" }
        if (fullBody.isBlank()) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsStore(context).getSettingsOnce()
                if (!settings.smsAutoReadEnabled) return@launch

                val parsed = SmsParser.parse(sender, fullBody) ?: return@launch
                val dao = AppDatabase.getInstance(context).transactionDao()
                dao.insertPendingSms(
                    PendingSmsEntity(
                        type = parsed.type,
                        amount = parsed.amount,
                        sender = sender,
                        detectedBankKey = parsed.detectedBankKey,
                        snippet = parsed.snippet,
                        receivedAt = System.currentTimeMillis()
                    )
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
