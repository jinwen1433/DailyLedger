package com.jw.dailyledger

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jw.dailyledger.data.LedgerDatabase
import com.jw.dailyledger.data.LedgerWindow
import com.jw.dailyledger.data.RoomLedgerStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class LedgerDaoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(
        context,
        LedgerDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val clock = Clock.fixed(
        Instant.parse("2026-12-11T20:00:00Z"),
        ZoneOffset.UTC,
    )
    private val store = RoomLedgerStore(database.saleDao(), clock)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun recordsAreAggregatedAndOldRecordsArePurgedAtExactBoundary() = runTest {
        val today = LocalDate.of(2026, 12, 11)
        val firstRetained = LedgerWindow.firstDay(today)
        val expired = firstRetained.minusDays(1)

        store.addRecord(expired, 999, 100)
        store.addRecord(today, 1234, 250)
        store.addRecord(today, 500, -50)

        val ledger = store.observeDay(today).first()
        assertEquals(2, ledger.entries.size)
        assertEquals(1734, ledger.totalMinor)
        assertEquals(200, ledger.profitMinor)
        assertEquals(1, store.purgeExpired(today))
        assertEquals(0, store.snapshot(expired, expired).size)
        assertEquals(2, store.snapshot(firstRetained, today).size)
    }

    @Test
    fun clearDayDeletesOnlySelectedDate() = runTest {
        val today = LocalDate.of(2026, 12, 11)
        val yesterday = today.minusDays(1)

        store.addRecord(today, 1000, 200)
        store.addRecord(today, 2000, 300)
        store.addRecord(yesterday, 500, 100)

        assertEquals(2, store.clearDay(today))
        assertEquals(0, store.snapshot(today, today).size)
        assertEquals(1, store.snapshot(yesterday, yesterday).size)
    }
}
