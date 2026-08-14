package com.obetjoy.pos.util

import com.obetjoy.pos.model.StockOpResult
import org.junit.Assert.assertEquals
import org.junit.Test

class StockMathTest {

    @Test
    fun `stock in (delta positif) selalu sukses`() {
        assertEquals(StockOpResult.Success, StockMath.validateAdjustment(currentStock = 5, delta = 10))
    }

    @Test
    fun `adjustment negatif dalam batas stok sukses`() {
        assertEquals(StockOpResult.Success, StockMath.validateAdjustment(currentStock = 5, delta = -5))
    }

    @Test
    fun `adjustment melebihi stok ditolak dengan info tersedia dan dibutuhkan`() {
        val result = StockMath.validateAdjustment(currentStock = 3, delta = -5)
        assertEquals(StockOpResult.InsufficientStock(available = 3, requested = 5), result)
    }

    @Test
    fun `hasil tepat nol tetap sukses (stock boleh 0, tidak boleh negatif)`() {
        assertEquals(StockOpResult.Success, StockMath.validateAdjustment(currentStock = 4, delta = -4))
    }
}
