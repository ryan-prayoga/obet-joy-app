package com.obetjoy.pos.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ItemStatusTest {

    @Test
    fun `status PENDING jika usedQty 0`() {
        assertEquals(ItemStatus.PENDING, ItemStatus.derive(qty = 2, usedQty = 0, returnedQty = 0))
    }

    @Test
    fun `status PARTIAL jika usedQty lebih dari 0 tapi kurang dari qty`() {
        assertEquals(ItemStatus.PARTIAL, ItemStatus.derive(qty = 3, usedQty = 1, returnedQty = 0))
    }

    @Test
    fun `status USED jika usedQty sama dengan atau lebih dari qty dan returnedQty 0`() {
        assertEquals(ItemStatus.USED, ItemStatus.derive(qty = 2, usedQty = 2, returnedQty = 0))
    }

    @Test
    fun `status PARTIALLY_RETURNED jika returnedQty di antara 1 dan usedQty`() {
        assertEquals(ItemStatus.PARTIALLY_RETURNED, ItemStatus.derive(qty = 3, usedQty = 3, returnedQty = 1))
    }

    @Test
    fun `status RETURNED jika semua usedQty sudah di-return`() {
        assertEquals(ItemStatus.RETURNED, ItemStatus.derive(qty = 2, usedQty = 2, returnedQty = 2))
    }
}
