package com.merakharch.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object TxType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
}

object PaymentMode {
    const val CASH = "CASH"
    const val BANK_UPI = "BANK_UPI"
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // TxType.INCOME or TxType.EXPENSE
    val amount: Double,
    val title: String, // Kis kaam me kharch / Kisne paise bheje
    val category: String,
    val paymentMode: String = PaymentMode.BANK_UPI, // CASH or BANK_UPI
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
