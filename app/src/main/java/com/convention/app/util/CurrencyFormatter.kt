package com.convention.app.util

import com.convention.app.data.AppCurrency
import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {

    /**
     * Formats a whole-unit amount, e.g.
     * `12500 DA` -> `"12,500 DA"`, `12500 EUR` -> `"€12,500"`, `-500 USD` -> `"-$500"`.
     */
    fun format(amount: Long, currency: AppCurrency): String {
        val grouped = NumberFormat.getNumberInstance(Locale.US).format(kotlin.math.abs(amount))
        val sign = if (amount < 0) "-" else ""
        return when (currency) {
            AppCurrency.DA -> "$sign$grouped DA"
            AppCurrency.EUR -> "${sign}€$grouped"
            AppCurrency.USD -> "${sign}$$grouped"
        }
    }
}
