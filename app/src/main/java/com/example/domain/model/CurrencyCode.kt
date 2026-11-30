package com.example.domain.model

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val displayName: String,
    val inrPerUnit: Double,
    val microThreshold: Double
) {
    INR(
        code = "INR",
        symbol = "₹",
        displayName = "Indian Rupee",
        inrPerUnit = 1.0,
        microThreshold = 200.0
    ),
    USD(
        code = "USD",
        symbol = "$",
        displayName = "US Dollar",
        inrPerUnit = 84.0,
        microThreshold = 5.0
    ),
    EUR(
        code = "EUR",
        symbol = "€",
        displayName = "Euro",
        inrPerUnit = 90.0,
        microThreshold = 5.0
    );

    fun convertFrom(amount: Double, sourceCurrencyCode: String): Double {
        if (sourceCurrencyCode == code) return amount
        val source = fromCode(sourceCurrencyCode)
        val inInr = amount * source.inrPerUnit
        return inInr / inrPerUnit
    }

    fun format(amount: Double, showDecimalsIfWhole: Boolean = false): String {
        val absVal = kotlin.math.abs(amount)
        val isWhole = kotlin.math.abs(absVal - absVal.roundToInt()) < 0.005
        val locale = when (this) {
            INR -> Locale.Builder().setLanguage("en").setRegion("IN").build()
            USD -> Locale.US
            EUR -> Locale.GERMANY
        }
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (!isWhole || showDecimalsIfWhole) 2 else 0
            maximumFractionDigits = if (!isWhole || showDecimalsIfWhole) 2 else 0
        }
        val prefix = if (amount < -0.005) "-$symbol" else symbol
        return "$prefix${formatter.format(absVal)}"
    }

    fun formatCompact(amount: Double): String {
        val absVal = kotlin.math.abs(amount)
        return when {
            absVal >= 100_000 -> "${symbol}${String.format(Locale.US, "%.1fL", absVal / 100_000.0)}"
            absVal >= 10_000 -> "${symbol}${String.format(Locale.US, "%.1fk", absVal / 1_000.0)}"
            else -> format(amount, showDecimalsIfWhole = false)
        }
    }

    companion object {
        fun fromCode(code: String?): CurrencyCode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INR
        }
    }
}
