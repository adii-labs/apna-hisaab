package com.financegrowth.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Sources
    @Query("SELECT * FROM sources ORDER BY createdAt ASC")
    fun observeSources(): Flow<List<SourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: SourceEntity): Long

    @Update
    suspend fun updateSource(source: SourceEntity)

    @Delete
    suspend fun deleteSource(source: SourceEntity)

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, createdAt DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(item: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(item: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(item: TransactionEntity)

    // Udhaar (Len-Den)
    @Query("SELECT * FROM udhaar_records ORDER BY isSettled ASC, dateMillis DESC, createdAt DESC")
    fun observeUdhaar(): Flow<List<UdhaarEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUdhaar(record: UdhaarEntity): Long

    @Update
    suspend fun updateUdhaar(record: UdhaarEntity)

    @Delete
    suspend fun deleteUdhaar(record: UdhaarEntity)
}
