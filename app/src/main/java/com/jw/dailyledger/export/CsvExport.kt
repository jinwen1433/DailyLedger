package com.jw.dailyledger.export

import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.data.SaleEntry
import com.jw.dailyledger.domain.Money
import java.nio.charset.StandardCharsets
import java.time.LocalDate

data class CsvExportFile(
    val fileName: String,
    val bytes: ByteArray,
)

object CsvExport {
    fun build(
        entries: List<SaleEntry>,
        currency: LedgerCurrency,
        firstDate: LocalDate,
        lastDate: LocalDate,
    ): CsvExportFile {
        val content = buildString {
            append("业务日期,总金额,利润,币种,系统创建时间\r\n")
            entries.forEach { entry ->
                append(escape(entry.businessDate.toString()))
                append(',')
                append(Money.toCsvDecimal(entry.totalMinor))
                append(',')
                append(Money.toCsvDecimal(entry.profitMinor))
                append(',')
                append(entry.currencyCode(currency))
                append(',')
                append(escape(entry.createdAt.toString()))
                append("\r\n")
            }
        }
        val fileName = if (firstDate == lastDate) {
            "daily_ledger_${firstDate.toString().replace("-", "")}.csv"
        } else {
            "daily_ledger_${firstDate.toString().replace("-", "")}_${
                lastDate.toString().replace("-", "")
            }.csv"
        }
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        return CsvExportFile(
            fileName = fileName,
            bytes = bom + content.toByteArray(StandardCharsets.UTF_8),
        )
    }

    private fun SaleEntry.currencyCode(currency: LedgerCurrency): String = currency.code

    private fun escape(value: String): String {
        if (value.none { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
            return value
        }
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
