package com.jw.dailyledger

import com.jw.dailyledger.data.LedgerCurrency
import com.jw.dailyledger.domain.Money
import com.jw.dailyledger.domain.MoneyError
import com.jw.dailyledger.domain.MoneyParseResult
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class MoneyTest {
    @Test
    fun decimalInputAndCommaAreStoredAsMinorUnits() {
        assertEquals(
            MoneyParseResult.Success(1234),
            Money.parse("12.34", allowNegative = false, allowDecimals = true),
        )
        assertEquals(
            MoneyParseResult.Success(1234),
            Money.parse("12,34", allowNegative = false, allowDecimals = true),
        )
    }

    @Test
    fun integerInputIsScaledToMinorUnits() {
        assertEquals(
            MoneyParseResult.Success(500),
            Money.parse("5", allowNegative = false, allowDecimals = false),
        )
    }

    @Test
    fun profitCanBeNegativeAndGreaterThanTotal() {
        assertEquals(
            MoneyParseResult.Success(-250),
            Money.parse("-2.50", allowNegative = true, allowDecimals = true),
        )
        assertEquals(
            MoneyParseResult.Success(1500),
            Money.parse("15.00", allowNegative = true, allowDecimals = true),
        )
    }

    @Test
    fun invalidValuesReturnSpecificErrors() {
        assertEquals(
            MoneyParseResult.Failure(MoneyError.REQUIRED),
            Money.parse("", allowNegative = false, allowDecimals = true),
        )
        assertEquals(
            MoneyParseResult.Failure(MoneyError.NEGATIVE_NOT_ALLOWED),
            Money.parse("-1", allowNegative = false, allowDecimals = false),
        )
        assertEquals(
            MoneyParseResult.Failure(MoneyError.DECIMALS_NOT_ALLOWED),
            Money.parse("1.2", allowNegative = false, allowDecimals = false),
        )
        assertEquals(
            MoneyParseResult.Failure(MoneyError.TOO_MANY_DECIMALS),
            Money.parse("1.234", allowNegative = false, allowDecimals = true),
        )
    }

    @Test
    fun integerDisplayRoundsTheExactValue() {
        assertEquals(
            "¥11",
            Money.formatDisplay(1050, LedgerCurrency.CNY, showDecimals = false, Locale.US),
        )
        assertEquals(
            "¥10.50",
            Money.formatDisplay(1050, LedgerCurrency.CNY, showDecimals = true, Locale.US),
        )
        assertEquals(
            "-R$1.25",
            Money.formatDisplay(-125, LedgerCurrency.BRL, showDecimals = true, Locale.US),
        )
    }

    @Test
    fun sanitizerRespectsPrecisionAndSignSettings() {
        assertEquals(
            "12.34",
            Money.sanitizeInput("1a2,345", allowNegative = false, allowDecimals = true),
        )
        assertEquals(
            "12",
            Money.sanitizeInput("12.34", allowNegative = false, allowDecimals = false),
        )
        assertEquals(
            "-12.3",
            Money.sanitizeInput("-12.3x", allowNegative = true, allowDecimals = true),
        )
    }
}
