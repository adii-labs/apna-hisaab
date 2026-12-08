package com.merakharch.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val openingBalance: Double = 0.0,
    val iconKey: String = "BANK", // SBI, UBI, BOB, HDFC, PNB, ICICI, GRAMIN, AXIS, KOTAK, CASH, UPI, BANK
    val colorHex: Long = 0xFF0F766E,
    val createdAt: Long = System.currentTimeMillis()
)
