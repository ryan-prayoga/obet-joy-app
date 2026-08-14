package com.obetjoy.pos.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Item transaksi (barang atau jasa), snapshot harga (Section 13).
 *
 * Invariant (Section 11): 0 <= returnedQty <= usedQty <= qty
 * net_used_qty = usedQty - returnedQty
 *
 * Untuk service: usedQty = 0, returnedQty = 0 selalu (Section 10).
 */
@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = ServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["transactionId"]),
        Index(value = ["productId"]),
        Index(value = ["serviceId"]),
    ],
)
data class TransactionItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val transactionId: Long,
    val itemType: String, // PRODUCT | SERVICE
    val productId: Long?,
    val serviceId: Long?,
    val itemName: String,
    val qty: Int,
    val usedQty: Int,
    val returnedQty: Int,
    val costPrice: Long, // snapshot, null-equivalent 0 untuk service
    val sellPrice: Long, // snapshot
    val subtotal: Long,
    val isRemoved: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)
