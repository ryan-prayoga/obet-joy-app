package com.obetjoy.pos.model

/**
 * Hasil Complete transaksi (Section 17-25, Phase 5). DRAFT -> COMPLETED sengaja dijaga
 * ketat: semua barang (bukan jasa — Section 10) wajib usedQty == qty dulu (Mark Used),
 * dan bayar tidak boleh kurang dari grand total.
 */
sealed class CompleteResult {
    data object Success : CompleteResult()
    data class PendingItems(val itemNames: List<String>) : CompleteResult()
    data class InsufficientPayment(val shortfall: Long) : CompleteResult()
    data object EmptyCart : CompleteResult()
    data object InvalidState : CompleteResult()
}
