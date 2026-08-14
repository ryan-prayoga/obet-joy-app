package com.obetjoy.pos.util

import com.obetjoy.pos.model.StockOpResult

/**
 * Invariant murni (Section 21, 38): product.stock >= 0, selalu.
 * Dipisah dari PosRepository supaya bisa di-unit-test tanpa DB (Section 50 DoD: Testing).
 */
object StockMath {
    fun validateAdjustment(currentStock: Int, delta: Int): StockOpResult {
        val resulting = currentStock + delta
        return if (resulting < 0) {
            StockOpResult.InsufficientStock(available = currentStock, requested = -delta)
        } else {
            StockOpResult.Success
        }
    }
}
