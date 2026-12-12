package com.jw.dailyledger

import com.jw.dailyledger.data.LedgerWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LedgerWindowTest {
    private val today = LocalDate.of(2026, 12, 11)

    @Test
    fun windowIncludesTodayAndFourteenPreviousDays() {
        assertEquals(LocalDate.of(2026, 11, 27), LedgerWindow.firstDay(today))
        assertTrue(LedgerWindow.contains(today, today))
        assertTrue(LedgerWindow.contains(LocalDate.of(2026, 11, 27), today))
        assertFalse(LedgerWindow.contains(LocalDate.of(2026, 11, 26), today))
        assertFalse(LedgerWindow.contains(LocalDate.of(2026, 12, 12), today))
    }

    @Test
    fun historyExcludesTodayButKeepsPreviousFourteenDays() {
        val yesterday = LocalDate.of(2026, 12, 10)
        assertTrue(LedgerWindow.containsHistory(yesterday, today))
        assertTrue(LedgerWindow.containsHistory(LocalDate.of(2026, 11, 27), today))
        assertFalse(LedgerWindow.containsHistory(today, today))
        assertFalse(LedgerWindow.containsHistory(LocalDate.of(2026, 11, 26), today))
    }
}
