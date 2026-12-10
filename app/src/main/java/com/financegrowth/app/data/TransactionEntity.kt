package com.financegrowth.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object TxType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
    const val TRANSFER = "TRANSFER"
    const val UDHAAR_IN = "UDHAAR_IN"   // Money received via Udhaar (borrowed or got back) - NOT income
    const val UDHAAR_OUT = "UDHAAR_OUT" // Money paid via Udhaar (lent or repaid) - NOT expense
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String,
    val amount: Double,
    val title: String,
    val category: String,
    val sourceId: Long,
    val sourceName: String,
    val toSourceId: Long? = null,
    val toSourceName: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
