package com.obetjoy.pos.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.obetjoy.pos.data.entity.TransactionItemEntity
import kotlinx.coroutines.flow.Flow

/** Baris barang + nomor invoice transaksinya, buat layar Pemakaian Stok (Phase 4). */
data class ProductUsageRow(
    @Embedded val item: TransactionItemEntity,
    val invoiceNumber: String,
)

@Dao
interface TransactionItemDao {

    @Insert
    suspend fun insert(item: TransactionItemEntity): Long

    @Update
    suspend fun update(item: TransactionItemEntity)

    @Query("SELECT * FROM transaction_items WHERE id = :id")
    suspend fun getById(id: Long): TransactionItemEntity?

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId AND isRemoved = 0 ORDER BY id ASC")
    fun observeByTransaction(transactionId: Long): Flow<List<TransactionItemEntity>>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId AND isRemoved = 0")
    suspend fun getActiveItems(transactionId: Long): List<TransactionItemEntity>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId AND usedQty > returnedQty")
    suspend fun getItemsWithUnreversedStock(transactionId: Long): List<TransactionItemEntity>

    /** Cek apakah barang ini sudah ada di cart (Phase 3) — kalau ada, qty digabung bukan baris baru. */
    @Query(
        "SELECT * FROM transaction_items WHERE transactionId = :transactionId AND productId = :productId AND isRemoved = 0 LIMIT 1",
    )
    suspend fun getActiveByProduct(transactionId: Long, productId: Long): TransactionItemEntity?

    @Query(
        "SELECT * FROM transaction_items WHERE transactionId = :transactionId AND serviceId = :serviceId AND isRemoved = 0 LIMIT 1",
    )
    suspend fun getActiveByService(transactionId: Long, serviceId: Long): TransactionItemEntity?

    /** Barang (bukan jasa — Section 10) di transaksi DRAFT, buat Mark Used/Undo/Return (Phase 4). */
    @Query(
        """
        SELECT ti.*, t.invoiceNumber AS invoiceNumber FROM transaction_items ti
        INNER JOIN transactions t ON t.id = ti.transactionId
        WHERE t.status = 'DRAFT' AND ti.isRemoved = 0 AND ti.itemType = 'PRODUCT'
        ORDER BY ti.updatedAt DESC
        """,
    )
    fun observeActiveProductItems(): Flow<List<ProductUsageRow>>

    @Query("UPDATE transaction_items SET isRemoved = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markRemoved(id: Long, updatedAt: Long)

    /** Dipanggil hanya di dalam DB transaction (Mark Used). */
    @Query("UPDATE transaction_items SET usedQty = usedQty + :delta, updatedAt = :updatedAt WHERE id = :id")
    suspend fun incrementUsedQty(id: Long, delta: Int, updatedAt: Long)

    /** Dipanggil hanya di dalam DB transaction (Undo Usage: delta negatif). */
    @Query("UPDATE transaction_items SET usedQty = usedQty - :delta, updatedAt = :updatedAt WHERE id = :id")
    suspend fun decrementUsedQty(id: Long, delta: Int, updatedAt: Long)

    /** Dipanggil hanya di dalam DB transaction (Return). */
    @Query("UPDATE transaction_items SET returnedQty = returnedQty + :delta, updatedAt = :updatedAt WHERE id = :id")
    suspend fun incrementReturnedQty(id: Long, delta: Int, updatedAt: Long)
}
