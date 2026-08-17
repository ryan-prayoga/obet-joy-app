package com.obetjoy.pos.util

import com.obetjoy.pos.model.ReceiptData

/**
 * ReceiptData -> teks nota monospace (Section 29). Pure, tanpa dependency printer/Android —
 * dipakai preview/reprint (Phase 7) dan nanti wiring printer beneran (Phase 9).
 */
object ReceiptFormatter {

    private const val DEFAULT_DIVIDER_WIDTH = 32 // printer thermal 58mm ~32 kolom (Section 44)

    /** [dividerWidth] ikut lebar kertas printer — 58mm ~32 kolom, 80mm ~48 kolom (Phase 9). */
    fun format(receipt: ReceiptData, dividerWidth: Int = DEFAULT_DIVIDER_WIDTH): String {
        val divider = "-".repeat(dividerWidth)
        val sb = StringBuilder()
        sb.appendLine(receipt.shopName)
        if (receipt.shopAddress.isNotBlank()) sb.appendLine(receipt.shopAddress)
        if (receipt.shopPhone.isNotBlank()) sb.appendLine(receipt.shopPhone)
        sb.appendLine(divider)
        sb.appendLine("No: ${receipt.invoiceNumber}")
        sb.appendLine(receipt.date)
        if (!receipt.customerName.isNullOrBlank()) sb.appendLine("Pelanggan: ${receipt.customerName}")
        val motor = listOfNotNull(receipt.motorBrand, receipt.motorType).joinToString(" ").ifBlank { null }
        if (motor != null) sb.appendLine("Motor: $motor")
        if (!receipt.plateNumber.isNullOrBlank()) sb.appendLine("Plat: ${receipt.plateNumber}")
        sb.appendLine(divider)

        for (item in receipt.items) {
            sb.appendLine(item.name)
            sb.appendLine("  ${item.qty} x ${CurrencyFormatter.formatPlain(item.sellPrice)} = ${CurrencyFormatter.formatPlain(item.subtotal)}")
        }
        sb.appendLine(divider)

        sb.appendLine("Subtotal Barang: ${CurrencyFormatter.formatPlain(receipt.subtotalProduct)}")
        sb.appendLine("Subtotal Jasa: ${CurrencyFormatter.formatPlain(receipt.subtotalService)}")
        sb.appendLine("TOTAL: ${CurrencyFormatter.formatPlain(receipt.grandTotal)}")
        if (receipt.paidAmount != null) sb.appendLine("Bayar: ${CurrencyFormatter.formatPlain(receipt.paidAmount)}")
        if (receipt.changeAmount != null) sb.appendLine("Kembali: ${CurrencyFormatter.formatPlain(receipt.changeAmount)}")
        if (!receipt.paymentMethod.isNullOrBlank()) sb.appendLine("Metode: ${receipt.paymentMethod}")
        sb.appendLine("Status: ${StatusFormatter.formatTransactionStatus(receipt.transactionStatus)}")

        return sb.toString().trim()
    }
}
