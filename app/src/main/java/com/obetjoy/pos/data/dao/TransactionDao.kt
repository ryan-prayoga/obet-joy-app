package com.obetjoy.pos.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.obetjoy.pos.data.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    /** ABORT (default) supaya UNIQUE(invoiceNumber) conflict bisa ditangkap & di-retry (Section 9). */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: Long): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions WHERE status = 'DRAFT' ORDER BY updatedAt DESC")
    fun observeDrafts(): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE (:query = '' OR invoiceNumber LIKE '%' || :query || '%'
               OR customerName LIKE '%' || :query || '%'
               OR plateNormalized LIKE '%' || :normalizedQuery || '%'
               OR plateNumber LIKE '%' || :query || '%')
          AND (:status = '' OR status = :status)
        ORDER BY createdAt DESC
        """,
    )
    fun search(query: String, normalizedQuery: String, status: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE status = 'DRAFT' ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestDraft(): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE invoiceNumber = :invoiceNumber")
    suspend fun countByInvoiceNumber(invoiceNumber: String): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE status = 'DRAFT'")
    fun observeDraftCount(): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM transactions WHERE status = 'COMPLETED' AND completedAt >= :startOfDay AND completedAt < :endOfDay",
    )
    fun observeTodayCompletedCount(startOfDay: Long, endOfDay: Long): Flow<Int>

    @Query(
        "SELECT COALESCE(SUM(grandTotal), 0) FROM transactions WHERE status = 'COMPLETED' AND completedAt >= :startOfDay AND completedAt < :endOfDay",
    )
    fun observeTodayRevenue(startOfDay: Long, endOfDay: Long): Flow<Long>

    /** Dasar nomor urut invoice_number (Section 9) — hitung transaksi yang dibuat hari ini. */
    @Query("SELECT COUNT(*) FROM transactions WHERE createdAt >= :startOfDay AND createdAt < :endOfDay")
    suspend fun countCreatedBetween(startOfDay: Long, endOfDay: Long): Int
}
