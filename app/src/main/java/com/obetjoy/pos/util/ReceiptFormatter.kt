package com.obetjoy.pos.util

import com.obetjoy.pos.model.ReceiptData

/**
 * ReceiptData -> teks nota monospace (Section 29). Pure, tanpa dependency printer/Android —
 * dipakai preview/reprint (Phase 7) dan nanti wiring printer beneran (Phase 9).
 */
object ReceiptFormatter {

    private const val DIVIDER = "--------------------------------"

    fun format(receipt: ReceiptData): String {
        val sb = StringBuilder()
        sb.appendLine(receipt.shopName)
        if (receipt.shopAddress.isNotBlank()) sb.appendLine(receipt.shopAddress)
        if (receipt.shopPhone.isNotBlank()) sb.appendLine(receipt.shopPhone)
        sb.appendLine(DIVIDER)
        sb.appendLine("No: ${receipt.invoiceNumber}")
        sb.appendLine(receipt.date)
        if (!receipt.customerName.isNullOrBlank()) sb.appendLine("Pelanggan: ${receipt.customerName}")
        val motor = listOfNotNull(receipt.motorBrand, receipt.motorType).joinToString(" ").ifBlank { null }
        if (motor != null) sb.appendLine("Motor: $motor")
        if (!receipt.plateNumber.isNullOrBlank()) sb.appendLine("Plat: ${receipt.plateNumber}")
        sb.appendLine(DIVIDER)

        for (item in receipt.items) {
            sb.appendLine(item.name)
            sb.appendLine("  ${item.qty} x ${CurrencyFormatter.formatPlain(item.sellPrice)} = ${CurrencyFormatter.formatPlain(item.subtotal)}")
        }
        sb.appendLine(DIVIDER)

        sb.appendLine("Subtotal Barang: ${CurrencyFormatter.formatPlain(receipt.subtotalProduct)}")
        sb.appendLine("Subtotal Jasa: ${CurrencyFormatter.formatPlain(receipt.subtotalService)}")
        sb.appendLine("TOTAL: ${CurrencyFormatter.formatPlain(receipt.grandTotal)}")
        if (receipt.paidAmount != null) sb.appendLine("Bayar: ${CurrencyFormatter.formatPlain(receipt.paidAmount)}")
        if (receipt.changeAmount != null) sb.appendLine("Kembali: ${CurrencyFormatter.formatPlain(receipt.changeAmount)}")
        if (!receipt.paymentMethod.isNullOrBlank()) sb.appendLine("Metode: ${receipt.paymentMethod}")
        sb.appendLine("Status: ${receipt.transactionStatus}")

        return sb.toString().trim()
    }
}
