package com.obetjoy.pos.model

/**
 * Hasil operasi stok. Section 21: stok tidak boleh negatif — kalau gagal, tampilkan
 * jumlah tersedia dan yang dibutuhkan.
 */
sealed class StockOpResult {
    data object Success : StockOpResult()
    data class InsufficientStock(val available: Int, val requested: Int) : StockOpResult()
}
