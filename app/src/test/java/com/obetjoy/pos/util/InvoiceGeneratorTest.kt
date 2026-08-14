package com.obetjoy.pos.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class InvoiceGeneratorTest {

    private fun epochFor(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun `format sesuai OJ-YYYYMMDD-XXXX`() {
        val date = epochFor(2026, 8, 13)
        assertEquals("OJ-20260813-0001", InvoiceGenerator.format(date, 1))
        assertEquals("OJ-20260813-0042", InvoiceGenerator.format(date, 42))
        assertEquals("OJ-20260813-9999", InvoiceGenerator.format(date, 9999))
    }

    @Test
    fun `sequence di luar range ditolak`() {
        val date = epochFor(2026, 8, 13)
        assertThrows(IllegalArgumentException::class.java) { InvoiceGenerator.format(date, 0) }
        assertThrows(IllegalArgumentException::class.java) { InvoiceGenerator.format(date, 10000) }
    }
}
