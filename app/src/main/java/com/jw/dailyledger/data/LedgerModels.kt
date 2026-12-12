package com.jw.dailyledger.data

import java.time.Instant
import java.time.LocalDate

enum class LedgerCurrency(
    val code: String,
    val displayName: String,
    val symbol: String,
) {
    CNY("CNY", "人民币", "¥"),
    USD("USD", "美元", "$"),
    EUR("EUR", "欧元", "€"),
    BRL("BRL", "巴西雷亚尔", "R$"),
}

data class SaleEntry(
    val id: Long,
    val businessDate: LocalDate,
    val totalMinor: Long,
    val profitMinor: Long,
    val createdAt: Instant,
) {
    val hasFractionalAmount: Boolean
        get() = totalMinor % 100L != 0L || profitMinor % 100L != 0L
}

data class DailyLedger(
    val businessDate: LocalDate,
    val entries: List<SaleEntry>,
) {
    val totalMinor: Long = entries.sumOf { it.totalMinor }
    val profitMinor: Long = entries.sumOf { it.profitMinor }
}

data class AppSettings(
    val currency: LedgerCurrency? = null,
    val showDecimals: Boolean = false,
)

object LedgerWindow {
    const val DAYS = 15

    fun firstDay(today: LocalDate): LocalDate = today.minusDays((DAYS - 1).toLong())

    fun lastHistoryDay(today: LocalDate): LocalDate = today.minusDays(1)

    fun contains(date: LocalDate, today: LocalDate): Boolean =
        !date.isBefore(firstDay(today)) && !date.isAfter(today)

    fun containsHistory(date: LocalDate, today: LocalDate): Boolean =
        !date.isBefore(firstDay(today)) && !date.isAfter(lastHistoryDay(today))
}
