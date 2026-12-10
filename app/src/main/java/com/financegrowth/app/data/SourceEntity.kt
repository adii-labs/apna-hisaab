package com.financegrowth.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val openingBalance: Double = 0.0,
    val iconKey: String = "BANK",
    val colorHex: Long = 0xFF1A6BFF,
    val createdAt: Long = System.currentTimeMillis()
)
