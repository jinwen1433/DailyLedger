package com.jw.dailyledger.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "sale_entries",
    indices = [Index(value = ["businessDateEpochDay"])],
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val businessDateEpochDay: Long,
    val totalMinor: Long,
    val profitMinor: Long,
    val createdAtEpochMilli: Long,
) {
    fun toModel(): SaleEntry = SaleEntry(
        id = id,
        businessDate = LocalDate.ofEpochDay(businessDateEpochDay),
        totalMinor = totalMinor,
        profitMinor = profitMinor,
        createdAt = Instant.ofEpochMilli(createdAtEpochMilli),
    )
}
