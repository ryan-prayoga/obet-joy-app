package com.obetjoy.pos.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Audit trail tiap perubahan stok. Tidak boleh ada perubahan products.stock tanpa
 * movement (Section 16).
 *
 * Types: INITIAL, STOCK_IN, SALE_USED, SALE_REVERSAL, ADJUSTMENT (Section 15).
 * unitCost = snapshot cost saat movement dibuat.
 */
@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["productId"])],
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val productId: Long,
    val type: String, // INITIAL | STOCK_IN | SALE_USED | SALE_REVERSAL | ADJUSTMENT
    val quantity: Int, // signed: negatif = keluar, positif = masuk
    val unitCost: Long,
    val referenceId: Long?, // mis. transactionId untuk SALE_USED/SALE_REVERSAL
    val note: String?,
    val createdAt: Long,
)
