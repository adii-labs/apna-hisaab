package com.merakharch.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_sms")
data class PendingSmsEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // TxType.INCOME or TxType.EXPENSE
    val amount: Double,
    val sender: String,
    val snippet: String,
    val receivedAt: Long = System.currentTimeMillis()
)
