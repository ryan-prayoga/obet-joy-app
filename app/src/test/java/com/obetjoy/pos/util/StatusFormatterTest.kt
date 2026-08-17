package com.obetjoy.pos.util

import com.obetjoy.pos.model.ItemStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusFormatterTest {

    @Test
    fun `formatTransactionStatus menerjemahkan status transaksi ke bahasa indonesia ramah bengkel`() {
        assertEquals("Berjalan", StatusFormatter.formatTransactionStatus(Constants.STATUS_DRAFT))
        assertEquals("Selesai", StatusFormatter.formatTransactionStatus(Constants.STATUS_COMPLETED))
        assertEquals("Dibatalkan", StatusFormatter.formatTransactionStatus(Constants.STATUS_CANCELLED))
        assertEquals("Void", StatusFormatter.formatTransactionStatus(Constants.STATUS_VOID))
    }

    @Test
    fun `formatItemStatus menerjemahkan status pemakaian item ke istilah ramah mekanik`() {
        assertEquals("Belum Dipakai", StatusFormatter.formatItemStatus(ItemStatus.PENDING))
        assertEquals("Sebagian Terpakai", StatusFormatter.formatItemStatus(ItemStatus.PARTIAL))
        assertEquals("Sudah Dipakai", StatusFormatter.formatItemStatus(ItemStatus.USED))
        assertEquals("Diretur", StatusFormatter.formatItemStatus(ItemStatus.RETURNED))
        assertEquals("Sebagian Diretur", StatusFormatter.formatItemStatus(ItemStatus.PARTIALLY_RETURNED))
    }

    @Test
    fun `formatMovementType menerjemahkan tipe mutasi stok`() {
        assertEquals("Stok Awal", StatusFormatter.formatMovementType(Constants.MOVEMENT_INITIAL))
        assertEquals("Stok Masuk", StatusFormatter.formatMovementType(Constants.MOVEMENT_STOCK_IN))
        assertEquals("Pemakaian Servis", StatusFormatter.formatMovementType(Constants.MOVEMENT_SALE_USED))
        assertEquals("Retur / Batal", StatusFormatter.formatMovementType(Constants.MOVEMENT_SALE_REVERSAL))
        assertEquals("Penyesuaian Stok", StatusFormatter.formatMovementType(Constants.MOVEMENT_ADJUSTMENT))
    }
}
