package com.obetjoy.pos.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Transaksi bengkel. Customer/motor/plat optional (Section 7).
 * Status lifecycle: DRAFT -> COMPLETED | CANCELLED; COMPLETED -> VOID (Section 8).
 * Tidak pernah dihapus dari database (Section 40).
 */
@Entity(
    tableName = "transactions",
    indices = [Index(value = ["invoiceNumber"], unique = true), Index(value = ["plateNormalized"])],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceNumber: String,
    val customerName: String?,
    val motorBrand: String?,
    val motorType: String?,
    val plateNumber: String?,
    val plateNormalized: String?,
    val subtotalProduct: Long,
    val subtotalService: Long,
    val grandTotal: Long,
    val paidAmount: Long,
    val changeAmount: Long,
    val paymentMethod: String?, // CASH | TRANSFER | QRIS, null selama DRAFT
    val status: String, // DRAFT | COMPLETED | CANCELLED | VOID
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?,
    val cancelledAt: Long?,
    val voidedAt: Long?,
    val voidReason: String?,
)
