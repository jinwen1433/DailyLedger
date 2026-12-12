package com.jw.dailyledger.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

interface LedgerStore {
    fun observeDay(date: LocalDate): Flow<DailyLedger>

    suspend fun addRecord(
        businessDate: LocalDate,
        totalMinor: Long,
        profitMinor: Long,
    ): Long

    suspend fun updateRecord(id: Long, totalMinor: Long, profitMinor: Long)

    suspend fun deleteRecord(id: Long)

    suspend fun clearDay(date: LocalDate): Int

    suspend fun snapshot(firstDate: LocalDate, lastDate: LocalDate): List<SaleEntry>

    suspend fun purgeExpired(today: LocalDate): Int
}

class RoomLedgerStore(
    private val dao: SaleDao,
    private val clock: Clock,
) : LedgerStore {
    override fun observeDay(date: LocalDate): Flow<DailyLedger> =
        dao.observeByDate(date.toEpochDay()).map { entities ->
            DailyLedger(
                businessDate = date,
                entries = entities.map(SaleEntity::toModel),
            )
        }

    override suspend fun addRecord(
        businessDate: LocalDate,
        totalMinor: Long,
        profitMinor: Long,
    ): Long = dao.insert(
        SaleEntity(
            businessDateEpochDay = businessDate.toEpochDay(),
            totalMinor = totalMinor,
            profitMinor = profitMinor,
            createdAtEpochMilli = Instant.now(clock).toEpochMilli(),
        ),
    )

    override suspend fun updateRecord(id: Long, totalMinor: Long, profitMinor: Long) {
        dao.updateAmounts(id, totalMinor, profitMinor)
    }

    override suspend fun deleteRecord(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clearDay(date: LocalDate): Int =
        dao.deleteByDate(date.toEpochDay())

    override suspend fun snapshot(firstDate: LocalDate, lastDate: LocalDate): List<SaleEntry> =
        dao.getRange(firstDate.toEpochDay(), lastDate.toEpochDay()).map(SaleEntity::toModel)

    override suspend fun purgeExpired(today: LocalDate): Int =
        dao.deleteBefore(LedgerWindow.firstDay(today).toEpochDay())
}
