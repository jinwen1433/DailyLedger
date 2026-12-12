package com.jw.dailyledger.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {
    @Query(
        """
        SELECT * FROM sale_entries
        WHERE businessDateEpochDay = :epochDay
        ORDER BY createdAtEpochMilli DESC, id DESC
        """,
    )
    fun observeByDate(epochDay: Long): Flow<List<SaleEntity>>

    @Query(
        """
        SELECT * FROM sale_entries
        WHERE businessDateEpochDay BETWEEN :firstEpochDay AND :lastEpochDay
        ORDER BY businessDateEpochDay ASC, createdAtEpochMilli ASC, id ASC
        """,
    )
    suspend fun getRange(firstEpochDay: Long, lastEpochDay: Long): List<SaleEntity>

    @Insert
    suspend fun insert(entity: SaleEntity): Long

    @Query(
        """
        UPDATE sale_entries
        SET totalMinor = :totalMinor, profitMinor = :profitMinor
        WHERE id = :id
        """,
    )
    suspend fun updateAmounts(id: Long, totalMinor: Long, profitMinor: Long)

    @Query("DELETE FROM sale_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sale_entries WHERE businessDateEpochDay = :epochDay")
    suspend fun deleteByDate(epochDay: Long): Int

    @Query("DELETE FROM sale_entries WHERE businessDateEpochDay < :firstEpochDay")
    suspend fun deleteBefore(firstEpochDay: Long): Int
}
