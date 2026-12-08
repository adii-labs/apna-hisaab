package com.merakharch.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_sms")
data class PendingSmsEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // INCOME or EXPENSE
    val amount: Double,
    val sender: String,
    val detectedBankKey: String = "", // e.g., SBI, UBI, BOB, HDFC, PNB, ICICI, GRAMIN, UPI
    val snippet: String,
    val receivedAt: Long = System.currentTimeMillis()
)
