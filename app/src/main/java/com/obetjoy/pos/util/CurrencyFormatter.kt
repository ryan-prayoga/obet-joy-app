package com.obetjoy.pos.util

import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Semua uang pakai Long, dalam Rupiah penuh (Section 37). Contoh: Rp55.000 = 55000L.
 * Jangan pakai Float/Double untuk uang.
 */
object CurrencyFormatter {

    private val idSymbols = DecimalFormatSymbols(Locale("in", "ID")).apply {
        groupingSeparator = '.'
    }

    /** "Rp55.000" */
    fun format(amount: Long): String {
        val grouped = groupThousands(amount)
        return "Rp$grouped"
    }

    /** "55.000" tanpa prefix, untuk dipakai di dalam nota. */
    fun formatPlain(amount: Long): String = groupThousands(amount)

    private fun groupThousands(amount: Long): String {
        val negative = amount < 0
        val digits = kotlin.math.abs(amount).toString()
        val sb = StringBuilder()
        for ((index, ch) in digits.reversed().withIndex()) {
            if (index != 0 && index % 3 == 0) sb.append(idSymbols.groupingSeparator)
            sb.append(ch)
        }
        return (if (negative) "-" else "") + sb.reverse().toString()
    }
}
