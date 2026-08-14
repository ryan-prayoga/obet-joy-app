package com.obetjoy.pos.model

/**
 * Section 29. Dibuat dari snapshot transaksi, BUKAN master product terbaru.
 *
 * DILARANG punya field: costPrice, unitCost, profit, margin, stock, supplier.
 * Harga modal tidak pernah tercetak (Section 14, 28).
 */
data class ReceiptData(
    val shopName: String,
    val shopAddress: String,
    val shopPhone: String,
    val invoiceNumber: String,
    val date: String,
    val customerName: String?,
    val motorBrand: String?,
    val motorType: String?,
    val plateNumber: String?,
    val items: List<ReceiptItem>,
    val subtotalProduct: Long,
    val subtotalService: Long,
    val grandTotal: Long,
    val paidAmount: Long?,
    val changeAmount: Long?,
    val paymentMethod: String?,
    val transactionStatus: String,
)

data class ReceiptItem(
    val name: String,
    val qty: Int,
    val sellPrice: Long,
    val subtotal: Long,
)
