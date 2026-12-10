package com.financegrowth.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object UdhaarType {
    const val TAKEN = "TAKEN" // उधार लिया (देना है / To Pay)
    const val GIVEN = "GIVEN" // उधार दिया (लेना है / To Receive)
}

@Entity(tableName = "udhaar_records")
data class UdhaarEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // UdhaarType.TAKEN or UdhaarType.GIVEN
    val personName: String,
    val amount: Double,
    val settledAmount: Double = 0.0,
    val sourceId: Long,
    val sourceName: String,
    val dateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long? = null,
    val note: String = "",
    val isSettled: Boolean = false,
    val settledDateMillis: Long? = null,
    val settledSourceName: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val remainingAmount: Double
        get() = (amount - settledAmount).coerceAtLeast(0.0)
}
