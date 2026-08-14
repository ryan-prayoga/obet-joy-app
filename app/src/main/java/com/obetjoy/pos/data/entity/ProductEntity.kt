package com.obetjoy.pos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Barang. cost_price internal only — dilarang keluar ke ReceiptData/nota (lihat Section 14 plan).
 * Product yang pernah dipakai transaksi tidak hard delete — pakai [isActive] = false (Section 40).
 */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val costPrice: Long,
    val sellPrice: Long,
    val stock: Int,
    val minimumStock: Int,
    val isActive: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
)
