package com.jw.dailyledger.domain

import com.jw.dailyledger.data.LedgerCurrency
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class MoneyError {
    REQUIRED,
    INVALID,
    NEGATIVE_NOT_ALLOWED,
    DECIMALS_NOT_ALLOWED,
    TOO_MANY_DECIMALS,
    TOO_LARGE,
}

sealed interface MoneyParseResult {
    data class Success(val minor: Long) : MoneyParseResult
    data class Failure(val error: MoneyError) : MoneyParseResult
}

object Money {
    fun parse(
        raw: String,
        allowNegative: Boolean,
        allowDecimals: Boolean,
    ): MoneyParseResult {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == "-" || normalized == ".") {
            return MoneyParseResult.Failure(MoneyError.REQUIRED)
        }
        if (!allowDecimals && normalized.contains('.')) {
            return MoneyParseResult.Failure(MoneyError.DECIMALS_NOT_ALLOWED)
        }
        if (normalized.count { it == '.' } > 1 || normalized.count { it == '-' } > 1) {
            return MoneyParseResult.Failure(MoneyError.INVALID)
        }

        val decimal = normalized.toBigDecimalOrNull()
            ?: return MoneyParseResult.Failure(MoneyError.INVALID)
        if (decimal.scale() > 2) {
            return MoneyParseResult.Failure(MoneyError.TOO_MANY_DECIMALS)
        }
        if (!allowNegative && decimal.signum() < 0) {
            return MoneyParseResult.Failure(MoneyError.NEGATIVE_NOT_ALLOWED)
        }

        return try {
            MoneyParseResult.Success(
                decimal.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact(),
            )
        } catch (_: ArithmeticException) {
            MoneyParseResult.Failure(MoneyError.TOO_LARGE)
        }
    }

    fun sanitizeInput(
        raw: String,
        allowNegative: Boolean,
        allowDecimals: Boolean,
    ): String {
        val normalized = raw.replace(',', '.')
        val negative = allowNegative && normalized.startsWith('-')
        val body = if (normalized.startsWith('-')) normalized.drop(1) else normalized
        val builder = StringBuilder()
        var decimalSeen = false
        var fractionDigits = 0

        for (character in body) {
            when {
                character.isDigit() -> {
                    if (decimalSeen) {
                        if (fractionDigits < 2) {
                            builder.append(character)
                            fractionDigits++
                        }
                    } else {
                        builder.append(character)
                    }
                }

                character == '.' && allowDecimals && !decimalSeen -> {
                    decimalSeen = true
                    builder.append('.')
                }

                character == '.' && !allowDecimals -> break
            }
        }

        if (builder.isEmpty() || builder.toString() == ".") {
            return if (negative) "-" else ""
        }
        return if (negative) "-$builder" else builder.toString()
    }

    fun formatDisplay(
        minor: Long,
        currency: LedgerCurrency,
        showDecimals: Boolean,
        locale: Locale = Locale.getDefault(),
    ): String {
        val rounded = BigDecimal(minor)
            .movePointLeft(2)
            .setScale(if (showDecimals) 2 else 0, RoundingMode.HALF_UP)
        val symbols = DecimalFormatSymbols(locale)
        val formatter = DecimalFormat(
            if (showDecimals) "#,##0.00" else "#,##0",
            symbols,
        )
        val sign = if (rounded.signum() < 0) "-" else ""
        return "$sign${currency.symbol}${formatter.format(rounded.abs())}"
    }

    fun formatInput(minor: Long, showDecimals: Boolean): String {
        val decimal = BigDecimal(minor)
            .movePointLeft(2)
            .setScale(if (showDecimals) 2 else 0, RoundingMode.HALF_UP)
        return decimal.toPlainString()
    }

    fun roundDraftToInteger(raw: String, allowNegative: Boolean): String {
        val parsed = parse(raw, allowNegative = allowNegative, allowDecimals = true)
        if (parsed !is MoneyParseResult.Success) return ""
        val whole = BigDecimal(parsed.minor)
            .movePointLeft(2)
            .setScale(0, RoundingMode.HALF_UP)
        return whole.toPlainString()
    }

    fun toCsvDecimal(minor: Long): String =
        BigDecimal(minor).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY).toPlainString()
}
