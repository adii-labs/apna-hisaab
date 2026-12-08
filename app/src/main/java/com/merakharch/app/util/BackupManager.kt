package com.merakharch.app.util

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.merakharch.app.data.SourceEntity
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader

data class RestoreResult(
    val success: Boolean,
    val sources: List<SourceEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val monthlyBudget: Double = 0.0,
    val message: String = ""
)

object BackupManager {
    const val AUTO_BACKUP_FILE = "mera_kharch_auto_backup.json"
    private const val SUBFOLDER = "MeraKharch"

    /**
     * Automatically writes backup to the fixed folder: Documents/MeraKharch/mera_kharch_auto_backup.json
     * No folder picker needed. Survives app uninstall.
     */
    fun writeFixedAutoBackup(
        context: Context,
        sources: List<SourceEntity>,
        transactions: List<TransactionEntity>,
        monthlyBudget: Double
    ): Boolean {
        val json = buildBackupJson(sources, transactions, monthlyBudget)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val collection = MediaStore.Files.getContentUri("external")
                val relPath = "${Environment.DIRECTORY_DOCUMENTS}/$SUBFOLDER/"

                // Find existing auto backup owned by this app
                var existingUri: Uri? = null
                val projection = arrayOf(MediaStore.MediaColumns._ID)
                val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
                val args = arrayOf(AUTO_BACKUP_FILE, relPath)

                resolver.query(collection, projection, selection, args, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(0)
                        existingUri = ContentUris.withAppendedId(collection, id)
                    }
                }

                val targetUri = existingUri ?: run {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, AUTO_BACKUP_FILE)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    }
                    resolver.insert(collection, values)
                } ?: return false

                resolver.openOutputStream(targetUri, "wt")?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: return false
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    SUBFOLDER
                ).apply { mkdirs() }
                val file = File(dir, AUTO_BACKUP_FILE)
                FileOutputStream(file, false).use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Manual "Export separate backup" button handler
     */
    fun exportToUri(
        context: Context,
        targetUri: Uri,
        sources: List<SourceEntity>,
        transactions: List<TransactionEntity>,
        monthlyBudget: Double
    ): Boolean {
        return try {
            val json = buildBackupJson(sources, transactions, monthlyBudget)
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Manual "Import / Replace backup" button handler (supports both v2 and v1 backup files)
     */
    fun restoreFromFileUri(context: Context, fileUri: Uri): RestoreResult {
        return try {
            val content = context.contentResolver.openInputStream(fileUri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            } ?: return RestoreResult(false, message = "फाइल पढ़ी नहीं जा सकी।")

            val root = JSONObject(content)
            val budget = root.optDouble("monthlyBudget", 0.0)

            val sourcesList = mutableListOf<SourceEntity>()
            val srcArr = root.optJSONArray("sources")
            if (srcArr != null) {
                for (i in 0 until srcArr.length()) {
                    val o = srcArr.getJSONObject(i)
                    sourcesList.add(
                        SourceEntity(
                            id = o.optLong("id", (i + 1).toLong()),
                            name = o.optString("name", "बैंक"),
                            openingBalance = o.optDouble("openingBalance", 0.0),
                            iconKey = o.optString("iconKey", "BANK"),
                            colorHex = o.optLong("colorHex", 0xFF0F766E),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val txList = mutableListOf<TransactionEntity>()
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArr.length()) {
                val o = txArr.getJSONObject(i)
                val toIdRaw = if (o.has("toSourceId") && !o.isNull("toSourceId")) o.optLong("toSourceId") else null
                txList.add(
                    TransactionEntity(
                        id = 0L,
                        type = o.optString("type", TxType.EXPENSE),
                        amount = o.optDouble("amount", 0.0),
                        title = o.optString("title", ""),
                        category = o.optString("category", "अन्य"),
                        sourceId = o.optLong("sourceId", sourcesList.firstOrNull()?.id ?: 0L),
                        sourceName = o.optString("sourceName", o.optString("paymentMode", "सोर्स")),
                        toSourceId = toIdRaw,
                        toSourceName = o.optString("toSourceName", ""),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                        note = o.optString("note", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            RestoreResult(
                success = true,
                sources = sourcesList,
                transactions = txList,
                monthlyBudget = budget,
                message = "${sourcesList.size} सोर्स और ${txList.size} एंट्री सफलतापूर्वक रीस्टोर हो गईं।"
            )
        } catch (_: Exception) {
            RestoreResult(false, message = "गलत या खराब बैकअप फाइल।")
        }
    }

    private fun buildBackupJson(
        sources: List<SourceEntity>,
        transactions: List<TransactionEntity>,
        monthlyBudget: Double
    ): String {
        val srcArr = JSONArray()
        for (s in sources) {
            srcArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("openingBalance", s.openingBalance)
                    put("iconKey", s.iconKey)
                    put("colorHex", s.colorHex)
                    put("createdAt", s.createdAt)
                }
            )
        }

        val txArr = JSONArray()
        for (tx in transactions) {
            txArr.put(
                JSONObject().apply {
                    put("type", tx.type)
                    put("amount", tx.amount)
                    put("title", tx.title)
                    put("category", tx.category)
                    put("sourceId", tx.sourceId)
                    put("sourceName", tx.sourceName)
                    if (tx.toSourceId != null) put("toSourceId", tx.toSourceId)
                    put("toSourceName", tx.toSourceName)
                    put("dateMillis", tx.dateMillis)
                    put("note", tx.note)
                    put("createdAt", tx.createdAt)
                }
            )
        }

        return JSONObject().apply {
            put("app", "MeraKharch")
            put("version", 2)
            put("backedUpAt", System.currentTimeMillis())
            put("monthlyBudget", monthlyBudget)
            put("sources", srcArr)
            put("transactions", txArr)
        }.toString(2)
    }
}
