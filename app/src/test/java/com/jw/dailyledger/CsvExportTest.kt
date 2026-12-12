package com.jw.dailyledger

import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.data.SaleEntry
import com.jw.dailyledger.export.CsvExport
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.LocalDate

class CsvExportTest {
    @Test
    fun csvContainsBomChineseHeaderAndExactPrecision() {
        val date = LocalDate.of(2026, 12, 11)
        val file = CsvExport.build(
            entries = listOf(
                SaleEntry(
                    id = 1,
                    businessDate = date,
                    totalMinor = 1234,
                    profitMinor = -10,
                    createdAt = Instant.parse("2026-12-11T20:15:30Z"),
                ),
            ),
            currency = LedgerCurrency.CNY,
            firstDate = date,
            lastDate = date,
        )

        assertArrayEquals(
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()),
            file.bytes.copyOfRange(0, 3),
        )
        val content = file.bytes.copyOfRange(3, file.bytes.size)
            .toString(StandardCharsets.UTF_8)
        assertTrue(content.startsWith("业务日期,总金额,利润,币种,系统创建时间\r\n"))
        assertTrue(content.contains("2026-12-11,12.34,-0.10,CNY,2026-12-11T20:15:30Z\r\n"))
        assertTrue(file.fileName.endsWith("20261211.csv"))
    }
}
