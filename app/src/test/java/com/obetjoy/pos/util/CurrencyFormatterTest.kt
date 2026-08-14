package com.obetjoy.pos.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun `format grouping ribuan`() {
        assertEquals("Rp55.000", CurrencyFormatter.format(55_000L))
        assertEquals("Rp1.000.000", CurrencyFormatter.format(1_000_000L))
        assertEquals("Rp0", CurrencyFormatter.format(0L))
    }

    @Test
    fun `format negatif untuk kembalian minus`() {
        assertEquals("Rp-5.000", CurrencyFormatter.format(-5_000L))
    }
}
