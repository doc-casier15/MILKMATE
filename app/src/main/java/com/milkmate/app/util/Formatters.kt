package com.milkmate.app.util

import java.text.DecimalFormat

/** Currency and quantity formatting. Currency is fixed to INR as required. */
object Formatters {

    private val plainFormat = DecimalFormat("#,##0")
    private val decimalFormat = DecimalFormat("#,##0.00")

    const val CURRENCY_SYMBOL = "₹"

    /** "₹540" for whole amounts, "₹540.50" otherwise. */
    fun money(amount: Double): String {
        val rounded = Math.round(amount * 100.0) / 100.0
        val body = if (rounded == Math.floor(rounded)) {
            plainFormat.format(rounded)
        } else {
            decimalFormat.format(rounded)
        }
        return "$CURRENCY_SYMBOL$body"
    }

    fun moneyNoSymbol(amount: Double): String {
        val rounded = Math.round(amount * 100.0) / 100.0
        return if (rounded == Math.floor(rounded)) plainFormat.format(rounded) else decimalFormat.format(rounded)
    }

    /** Bags can be fractional; show "2" for whole and "1.5" otherwise. */
    fun bags(value: Double): String {
        return if (value == Math.floor(value)) plainFormat.format(value) else decimalFormat.format(value)
    }

    /** Compact money for charts / dense UI: ₹1.2k. */
    fun compactMoney(amount: Double): String {
        return when {
            amount >= 10_00_000 -> "$CURRENCY_SYMBOL${decimalFormat.format(amount / 1_00_000)}L"
            amount >= 1_000 -> "$CURRENCY_SYMBOL${plainFormat.format(amount / 1000)}k".replace(",", "")
            else -> money(amount)
        }
    }
}
