package com.merakharch.app.util

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.merakharch.app.data.PaymentMode
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

data class RestoreResult(
    val success: Boolean,
    val transactions: List<TransactionEntity> = emptyList(),
    val monthlyBudget: Double = 0.0,
    val message: String = ""
)

object BackupManager {
    const val BACKUP_FILE_NAME = "mera_kharch_auto_backup.json"

    fun writeAutoBackup(
        context: Context,
        treeUriString: String,
        transactions: List<TransactionEntity>,
        monthlyBudget: Double
    ): Boolean {
        if (treeUriString.isBlank()) return false
        return try {
            val treeUri = Uri.parse(treeUriString)
            val dir = DocumentFile.fromTreeUri(context, treeUri) ?: return false
            if (!dir.canWrite()) return false

            val existing = dir.findFile(BACKUP_FILE_NAME)
            val targetFile = existing ?: dir.createFile("application/json", BACKUP_FILE_NAME) ?: return false

            val json = buildBackupJson(transactions, monthlyBudget)
            context.contentResolver.openOutputStream(targetFile.uri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun restoreFromTreeUri(context: Context, treeUri: Uri): RestoreResult {
        return try {
            val dir = DocumentFile.fromTreeUri(context, treeUri)
                ?: return RestoreResult(false, message = "फोल्डर नहीं खुल सका।")
            val file = dir.findFile(BACKUP_FILE_NAME)
                ?: return RestoreResult(false, message = "इस फोल्डर में बैकअप फाइल ($BACKUP_FILE_NAME) नहीं मिली।")
            restoreFromFileUri(context, file.uri)
        } catch (e: Exception) {
            RestoreResult(false, message = "रीस्टोर में समस्या: ${e.localizedMessage ?: "अज्ञात त्रुटि"}")
        }
    }

    fun restoreFromFileUri(context: Context, fileUri: Uri): RestoreResult {
        return try {
            val content = context.contentResolver.openInputStream(fileUri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            } ?: return RestoreResult(false, message = "फाइल पढ़ी नहीं जा सकी।")

            val root = JSONObject(content)
            val budget = root.optDouble("monthlyBudget", 0.0)
            val arr = root.optJSONArray("transactions") ?: JSONArray()
            val list = mutableListOf<TransactionEntity>()

            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    TransactionEntity(
                        id = 0L, // Let Room assign clean IDs on restore
                        type = obj.optString("type", TxType.EXPENSE),
                        amount = obj.optDouble("amount", 0.0),
                        title = obj.optString("title", ""),
                        category = obj.optString("category", "अन्य"),
                        paymentMode = obj.optString("paymentMode", PaymentMode.BANK_UPI),
                        dateMillis = obj.optLong("dateMillis", System.currentTimeMillis()),
                        note = obj.optString("note", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            RestoreResult(
                success = true,
                transactions = list,
                monthlyBudget = budget,
                message = "${list.size} एंट्री सफलतापूर्वक रीस्टोर हो गईं।"
            )
        } catch (e: Exception) {
            RestoreResult(false, message = "गलत या खराब बैकअप फाइल।")
        }
    }

    private fun buildBackupJson(
        transactions: List<TransactionEntity>,
        monthlyBudget: Double
    ): String {
        val arr = JSONArray()
        for (tx in transactions) {
            val obj = JSONObject().apply {
                put("type", tx.type)
                put("amount", tx.amount)
                put("title", tx.title)
                put("category", tx.category)
                put("paymentMode", tx.paymentMode)
                put("dateMillis", tx.dateMillis)
                put("note", tx.note)
                put("createdAt", tx.createdAt)
            }
            arr.put(obj)
        }
        val root = JSONObject().apply {
            put("app", "MeraKharch")
            put("version", 1)
            put("backedUpAt", System.currentTimeMillis())
            put("monthlyBudget", monthlyBudget)
            put("transactions", arr)
        }
        return root.toString(2)
    }
}
