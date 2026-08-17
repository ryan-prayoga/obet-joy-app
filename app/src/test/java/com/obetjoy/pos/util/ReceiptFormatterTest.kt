package com.obetjoy.pos.util

import com.obetjoy.pos.model.ReceiptData
import com.obetjoy.pos.model.ReceiptItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptFormatterTest {

    private fun sampleReceipt(paid: Long? = 100_000L, change: Long? = 10_000L) = ReceiptData(
        shopName = "OBET JOY GARAGE",
        shopAddress = "Jl. Contoh No. 1",
        shopPhone = "0812xxxxxxx",
        invoiceNumber = "OJ-20260813-0001",
        date = "13 Agustus 2026, 14:30",
        customerName = "Budi",
        motorBrand = "Honda",
        motorType = "Beat",
        plateNumber = "B1234XYZ",
        items = listOf(ReceiptItem(name = "Oli Yamalube", qty = 2, sellPrice = 45_000L, subtotal = 90_000L)),
        subtotalProduct = 90_000L,
        subtotalService = 0L,
        grandTotal = 90_000L,
        paidAmount = paid,
        changeAmount = change,
        paymentMethod = "CASH",
        transactionStatus = "COMPLETED",
    )

    @Test
    fun `nota memuat header, item, dan total`() {
        val text = ReceiptFormatter.format(sampleReceipt())
        assertTrue(text.contains("OBET JOY GARAGE"))
        assertTrue(text.contains("OJ-20260813-0001"))
        assertTrue(text.contains("Oli Yamalube"))
        assertTrue(text.contains("TOTAL: 90.000"))
        assertTrue(text.contains("Bayar: 100.000"))
        assertTrue(text.contains("Kembali: 10.000"))
    }

    @Test
    fun `paidAmount dan changeAmount null (draft) tidak dicetak`() {
        val text = ReceiptFormatter.format(sampleReceipt(paid = null, change = null))
        assertFalse(text.contains("Bayar:"))
        assertFalse(text.contains("Kembali:"))
    }

    @Test
    fun `harga modal tidak pernah muncul di nota (Section 14, 28)`() {
        val text = ReceiptFormatter.format(sampleReceipt())
        assertFalse(text.lowercase().contains("modal"))
    }

    @Test
    fun `dividerWidth ikut lebar kertas printer (Phase 9)`() {
        val text58 = ReceiptFormatter.format(sampleReceipt(), dividerWidth = 32)
        val text80 = ReceiptFormatter.format(sampleReceipt(), dividerWidth = 48)
        assertTrue(text58.lines().any { it == "-".repeat(32) })
        assertTrue(text80.lines().any { it == "-".repeat(48) })
    }

    @Test
    fun `nota dengan item retur mencetak kuantitas dan subtotal bersih`() {
        val receipt = ReceiptData(
            shopName = "OBET JOY GARAGE",
            shopAddress = "Jl. Contoh No. 1",
            shopPhone = "0812xxxxxxx",
            invoiceNumber = "OJ-20260817-0005",
            date = "17 Agustus 2026, 08:30",
            customerName = "Budi",
            motorBrand = "Honda",
            motorType = "Beat",
            plateNumber = "B 1234 XYZ",
            items = listOf(ReceiptItem(name = "Kampas Rem", qty = 1, sellPrice = 50_000L, subtotal = 50_000L)),
            subtotalProduct = 50_000L,
            subtotalService = 0L,
            grandTotal = 50_000L,
            paidAmount = 50_000L,
            changeAmount = 0L,
            paymentMethod = "CASH",
            transactionStatus = "COMPLETED",
        )
        val text = ReceiptFormatter.format(receipt)
        assertTrue(text.contains("Kampas Rem"))
        assertTrue(text.contains("1 x 50.000 = 50.000"))
        assertTrue(text.contains("TOTAL: 50.000"))
    }
}
