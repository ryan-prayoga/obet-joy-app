package com.obetjoy.pos.util

import com.obetjoy.pos.model.ItemStatus

/**
 * Format status transaksi, status pemakaian item & mutasi stok ke istilah Bahasa Indonesia yang ramah bengkel.
 */
object StatusFormatter {

    fun formatTransactionStatus(status: String): String = when (status.uppercase()) {
        Constants.STATUS_DRAFT -> "Berjalan"
        Constants.STATUS_COMPLETED -> "Selesai"
        Constants.STATUS_CANCELLED -> "Dibatalkan"
        Constants.STATUS_VOID -> "Void"
        else -> status
    }

    fun formatItemStatus(status: ItemStatus): String = when (status) {
        ItemStatus.PENDING -> "Belum Dipakai"
        ItemStatus.PARTIAL -> "Sebagian Terpakai"
        ItemStatus.USED -> "Sudah Dipakai"
        ItemStatus.RETURNED -> "Diretur"
        ItemStatus.PARTIALLY_RETURNED -> "Sebagian Diretur"
    }

    fun formatItemStatus(qty: Int, usedQty: Int, returnedQty: Int): String {
        return formatItemStatus(ItemStatus.derive(qty, usedQty, returnedQty))
    }

    fun formatMovementType(type: String): String = when (type.uppercase()) {
        Constants.MOVEMENT_INITIAL -> "Stok Awal"
        Constants.MOVEMENT_STOCK_IN -> "Stok Masuk"
        Constants.MOVEMENT_SALE_USED -> "Pemakaian Servis"
        Constants.MOVEMENT_SALE_REVERSAL -> "Retur / Batal"
        Constants.MOVEMENT_ADJUSTMENT -> "Penyesuaian Stok"
        else -> type
    }
}
