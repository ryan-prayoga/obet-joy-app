package com.obetjoy.pos.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatter {

    /** "13 Agustus 2026, 14:30" — untuk nota & history. */
    fun formatDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale("in", "ID"))
        return sdf.format(Date(epochMillis))
    }

    /** "20260813" — dipakai InvoiceGenerator. */
    fun formatYyyyMmDd(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        return sdf.format(Date(epochMillis))
    }

    fun startOfDay(epochMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(epochMillis: Long = System.currentTimeMillis()): Long =
        startOfDay(epochMillis) + 24L * 60 * 60 * 1000
}
