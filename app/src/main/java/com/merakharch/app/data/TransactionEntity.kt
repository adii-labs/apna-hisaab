package com.merakharch.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object TxType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
    const val TRANSFER = "TRANSFER"
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // INCOME, EXPENSE, or TRANSFER
    val amount: Double,
    val title: String,
    val category: String,
    val sourceId: Long, // Primary source (or From-source for TRANSFER)
    val sourceName: String, // Snapshot so history remains clear even if source is edited/deleted
    val toSourceId: Long? = null, // Only for TRANSFER
    val toSourceName: String = "", // Only for TRANSFER
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
