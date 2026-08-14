package com.obetjoy.pos.model

/** Status visual item, diturunkan dari qty/usedQty/returnedQty — bukan sumber kebenaran (Section 12). */
enum class ItemStatus {
    PENDING,
    PARTIAL,
    USED,
    RETURNED,
    PARTIALLY_RETURNED,
    ;

    companion object {
        fun derive(qty: Int, usedQty: Int, returnedQty: Int): ItemStatus = when {
            returnedQty in 1 until usedQty -> PARTIALLY_RETURNED
            returnedQty > 0 && returnedQty == usedQty -> RETURNED
            usedQty >= qty && qty > 0 -> USED
            usedQty > 0 -> PARTIAL
            else -> PENDING
        }
    }
}

enum class TransactionStatus { DRAFT, COMPLETED, CANCELLED, VOID }

enum class PaymentMethod { CASH, TRANSFER, QRIS }

enum class ItemType { PRODUCT, SERVICE }

enum class StockMovementType { INITIAL, STOCK_IN, SALE_USED, SALE_REVERSAL, ADJUSTMENT }

/** Ringkasan dashboard Home (Section 36). */
data class DashboardSummary(
    val transactionsToday: Int,
    val revenueToday: Long,
    val draftCount: Int,
    val lowStockCount: Int,
)

/** Hasil "Tandai Semua Terpakai" (Phase 5) — bulk Mark Used semua barang pending di satu transaksi. */
data class MarkAllUsedResult(val succeeded: Int, val failed: List<String>)

/** Profil bengkel + printer/nota (Section 44, Phase 9) — disimpan sebagai key-value di SettingEntity. */
data class AppSettings(
    val shopName: String,
    val shopAddress: String,
    val shopPhone: String,
    val printerPaperWidth: String,
    val autoShowReceipt: Boolean,
)
