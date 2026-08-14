package com.obetjoy.pos.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.obetjoy.pos.data.AppDatabase
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.data.entity.StockMovementEntity
import com.obetjoy.pos.data.entity.TransactionEntity
import com.obetjoy.pos.model.DashboardSummary
import com.obetjoy.pos.model.StockOpResult
import com.obetjoy.pos.util.Constants
import com.obetjoy.pos.util.DateFormatter
import com.obetjoy.pos.util.InvoiceGenerator
import com.obetjoy.pos.util.StockMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Phase 1: skeleton wiring DAO -> domain saja. Business logic transaksional berat
 * (Mark Used, Undo, Return, Mark All Used, Complete — Section 17-25) ditambahkan
 * di Phase 4/5 sesuai Development Order.
 */
class PosRepository(private val db: AppDatabase) {

    // --- Product ---
    fun observeActiveProducts(): Flow<List<ProductEntity>> = db.productDao().observeActive()
    fun observeLowStockProducts(): Flow<List<ProductEntity>> = db.productDao().observeLowStock()

    suspend fun addProduct(
        name: String,
        costPrice: Long,
        sellPrice: Long,
        initialStock: Int,
        minimumStock: Int,
    ): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val id = db.productDao().insert(
                ProductEntity(
                    name = name,
                    costPrice = costPrice,
                    sellPrice = sellPrice,
                    stock = initialStock,
                    minimumStock = minimumStock,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            if (initialStock > 0) {
                db.stockMovementDao().insert(
                    StockMovementEntity(
                        productId = id,
                        type = Constants.MOVEMENT_INITIAL,
                        quantity = initialStock,
                        unitCost = costPrice,
                        referenceId = null,
                        note = "Stok awal",
                        createdAt = now,
                    ),
                )
            }
            id
        }
    }

    fun searchActiveProducts(query: String): Flow<List<ProductEntity>> = db.productDao().search(query)

    suspend fun getProduct(id: Long): ProductEntity? = db.productDao().getById(id)

    /** Edit master data saja (nama/harga/minimum stok) — TIDAK mengubah stock (Section 16). */
    suspend fun updateProduct(
        id: Long,
        name: String,
        costPrice: Long,
        sellPrice: Long,
        minimumStock: Int,
    ) {
        val existing = db.productDao().getById(id) ?: return
        db.productDao().update(
            existing.copy(
                name = name,
                costPrice = costPrice,
                sellPrice = sellPrice,
                minimumStock = minimumStock,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    /** Tambah Stok (Section 15 STOCK_IN) — barang fisik masuk, bukan hasil penjualan. */
    suspend fun stockIn(productId: Long, qty: Int, note: String?): StockOpResult {
        require(qty > 0) { "qty stock in harus > 0" }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val product = db.productDao().getById(productId) ?: return@withTransaction
            db.productDao().adjustStock(productId, qty, now)
            db.stockMovementDao().insert(
                StockMovementEntity(
                    productId = productId,
                    type = Constants.MOVEMENT_STOCK_IN,
                    quantity = qty,
                    unitCost = product.costPrice,
                    referenceId = null,
                    note = note,
                    createdAt = now,
                ),
            )
        }
        return StockOpResult.Success
    }

    /**
     * Adjustment stok manual (selisih fisik vs sistem, rusak, dll — Section 15 ADJUSTMENT).
     * [delta] boleh negatif; ditolak kalau hasil akhir < 0 (Section 21, Section 38).
     */
    suspend fun adjustStock(productId: Long, delta: Int, note: String?): StockOpResult {
        val now = System.currentTimeMillis()
        var result: StockOpResult = StockOpResult.Success
        db.withTransaction {
            val product = db.productDao().getById(productId) ?: return@withTransaction
            val validation = StockMath.validateAdjustment(product.stock, delta)
            if (validation is StockOpResult.InsufficientStock) {
                result = validation
                return@withTransaction
            }
            db.productDao().adjustStock(productId, delta, now)
            db.stockMovementDao().insert(
                StockMovementEntity(
                    productId = productId,
                    type = Constants.MOVEMENT_ADJUSTMENT,
                    quantity = delta,
                    unitCost = product.costPrice,
                    referenceId = null,
                    note = note,
                    createdAt = now,
                ),
            )
        }
        return result
    }

    suspend fun deactivateProduct(id: Long) {
        db.productDao().deactivate(id, System.currentTimeMillis())
    }

    fun observeStockMovements(productId: Long) = db.stockMovementDao().observeByProduct(productId)

    // --- Service ---
    fun observeActiveServices(): Flow<List<ServiceEntity>> = db.serviceDao().observeActive()

    fun searchActiveServices(query: String): Flow<List<ServiceEntity>> = db.serviceDao().search(query)

    suspend fun getService(id: Long): ServiceEntity? = db.serviceDao().getById(id)

    suspend fun addService(name: String, price: Long): Long {
        val now = System.currentTimeMillis()
        return db.serviceDao().insert(ServiceEntity(name = name, price = price, createdAt = now, updatedAt = now))
    }

    suspend fun updateService(id: Long, name: String, price: Long) {
        val existing = db.serviceDao().getById(id) ?: return
        db.serviceDao().update(existing.copy(name = name, price = price, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deactivateService(id: Long) {
        db.serviceDao().deactivate(id, System.currentTimeMillis())
    }

    // --- Transaction / invoice numbering (Section 9 mekanisme) ---

    /**
     * Generate invoice_number unik lalu insert draft transaksi baru, dalam satu
     * Room transaction. Retry sampai [maxRetries] kalau conflict UNIQUE index
     * (race antar device/tap ganda).
     */
    suspend fun createDraftTransaction(maxRetries: Int = 5): TransactionEntity {
        val now = System.currentTimeMillis()
        var attempt = 0
        var lastError: SQLiteConstraintException? = null

        while (attempt < maxRetries) {
            attempt++
            // Hitung transaksi hari ini buat nomor urut berikutnya.
            val todayCount = countTransactionsToday()
            val invoiceNumber = InvoiceGenerator.format(now, todayCount + attempt)

            val draft = TransactionEntity(
                invoiceNumber = invoiceNumber,
                customerName = null,
                motorBrand = null,
                motorType = null,
                plateNumber = null,
                plateNormalized = null,
                subtotalProduct = 0,
                subtotalService = 0,
                grandTotal = 0,
                paidAmount = 0,
                changeAmount = 0,
                paymentMethod = null,
                status = Constants.STATUS_DRAFT,
                createdAt = now,
                updatedAt = now,
                completedAt = null,
                cancelledAt = null,
                voidedAt = null,
                voidReason = null,
            )

            try {
                val id = db.withTransaction { db.transactionDao().insert(draft) }
                return draft.copy(id = id)
            } catch (e: SQLiteConstraintException) {
                lastError = e // invoice_number conflict — retry dengan nomor berikutnya
            }
        }
        throw lastError ?: IllegalStateException("Gagal generate invoice number setelah $maxRetries percobaan")
    }

    private fun countTransactionsToday(): Int {
        // Placeholder sederhana Phase 1: dipakai hanya untuk nomor urut awal.
        // DAO count query ditambahkan lengkap saat Phase 3 (POS) diimplementasi.
        return 0
    }

    // --- Dashboard (Section 36) ---
    fun observeDashboardSummary(): Flow<DashboardSummary> {
        val start = DateFormatter.startOfDay()
        val end = DateFormatter.endOfDay()
        return combine(
            db.transactionDao().observeTodayCompletedCount(start, end),
            db.transactionDao().observeTodayRevenue(start, end),
            db.transactionDao().observeDraftCount(),
            db.productDao().observeLowStock(),
        ) { txCount, revenue, draftCount, lowStock ->
            DashboardSummary(
                transactionsToday = txCount,
                revenueToday = revenue,
                draftCount = draftCount,
                lowStockCount = lowStock.size,
            )
        }
    }

    companion object {
        @Volatile
        private var instance: PosRepository? = null

        fun getInstance(db: AppDatabase): PosRepository {
            return instance ?: synchronized(this) {
                instance ?: PosRepository(db).also { instance = it }
            }
        }
    }
}
