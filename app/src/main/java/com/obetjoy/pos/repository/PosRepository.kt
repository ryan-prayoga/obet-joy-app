package com.obetjoy.pos.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.obetjoy.pos.data.AppDatabase
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.data.entity.StockMovementEntity
import com.obetjoy.pos.data.entity.TransactionEntity
import com.obetjoy.pos.data.dao.ProductUsageRow
import com.obetjoy.pos.data.entity.SettingEntity
import com.obetjoy.pos.data.entity.TransactionItemEntity
import com.obetjoy.pos.model.AppSettings
import com.obetjoy.pos.model.CompleteResult
import com.obetjoy.pos.model.DashboardSummary
import com.obetjoy.pos.model.MarkAllUsedResult
import com.obetjoy.pos.model.ReceiptData
import com.obetjoy.pos.model.ReceiptItem
import com.obetjoy.pos.model.StockOpResult
import com.obetjoy.pos.util.Constants
import com.obetjoy.pos.util.DateFormatter
import com.obetjoy.pos.util.InvoiceGenerator
import com.obetjoy.pos.util.PlateNormalizer
import com.obetjoy.pos.util.StockMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PosRepository(private val db: AppDatabase) {

    private val draftCreationMutex = Mutex()

    // --- Product ---
    fun observeActiveProducts(): Flow<List<ProductEntity>> = db.productDao().observeActive()
    fun observeLowStockProducts(): Flow<List<ProductEntity>> = db.productDao().observeLowStock()

    suspend fun addProduct(
        name: String,
        costPrice: Long = 0L,
        sellPrice: Long,
        initialStock: Int = 0,
        minimumStock: Int = 0,
    ): Long {
        require(name.isNotBlank()) { "Nama barang tidak boleh kosong" }
        require(costPrice >= 0) { "Harga modal harus >= 0" }
        require(sellPrice >= 0) { "Harga jual harus >= 0" }
        require(initialStock >= 0) { "Stok awal harus >= 0" }
        require(minimumStock >= 0) { "Stok minimum harus >= 0" }

        val now = System.currentTimeMillis()
        return db.withTransaction {
            val id = db.productDao().insert(
                ProductEntity(
                    name = name.trim(),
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

    fun searchActiveProducts(query: String): Flow<List<ProductEntity>> = db.productDao().search(query.trim())

    suspend fun getProduct(id: Long): ProductEntity? = db.productDao().getById(id)

    /** Edit master data saja (nama/harga/minimum stok) — TIDAK mengubah stock (Section 16). */
    suspend fun updateProduct(
        id: Long,
        name: String,
        costPrice: Long = 0L,
        sellPrice: Long,
        minimumStock: Int = 0,
    ) {
        require(name.isNotBlank()) { "Nama barang tidak boleh kosong" }
        require(costPrice >= 0) { "Harga modal harus >= 0" }
        require(sellPrice >= 0) { "Harga jual harus >= 0" }
        require(minimumStock >= 0) { "Stok minimum harus >= 0" }

        val existing = db.productDao().getById(id) ?: return
        db.productDao().update(
            existing.copy(
                name = name.trim(),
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
                    note = note?.trim(),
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
                    note = note?.trim(),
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

    fun searchActiveServices(query: String): Flow<List<ServiceEntity>> = db.serviceDao().search(query.trim())

    suspend fun getService(id: Long): ServiceEntity? = db.serviceDao().getById(id)

    suspend fun addService(name: String, price: Long = 0L): Long {
        require(name.isNotBlank()) { "Nama jasa tidak boleh kosong" }
        require(price >= 0) { "Harga jasa harus >= 0" }
        val now = System.currentTimeMillis()
        return db.serviceDao().insert(ServiceEntity(name = name.trim(), price = price, createdAt = now, updatedAt = now))
    }

    suspend fun updateService(id: Long, name: String, price: Long = 0L) {
        require(name.isNotBlank()) { "Nama jasa tidak boleh kosong" }
        require(price >= 0) { "Harga jasa harus >= 0" }
        val existing = db.serviceDao().getById(id) ?: return
        db.serviceDao().update(existing.copy(name = name.trim(), price = price, updatedAt = System.currentTimeMillis()))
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

    private suspend fun countTransactionsToday(): Int {
        val now = System.currentTimeMillis()
        return db.transactionDao().countCreatedBetween(DateFormatter.startOfDay(now), DateFormatter.endOfDay(now))
    }

    // --- Kasir / Cart (Phase 3) ---

    suspend fun getTransaction(id: Long): TransactionEntity? = db.transactionDao().getById(id)

    fun observeTransaction(id: Long): Flow<TransactionEntity?> = db.transactionDao().observeById(id)

    fun observeCartItems(transactionId: Long): Flow<List<TransactionItemEntity>> =
        db.transactionItemDao().observeByTransaction(transactionId)

    suspend fun getActiveCartItems(transactionId: Long): List<TransactionItemEntity> =
        db.transactionItemDao().getActiveItems(transactionId)

    suspend fun getLatestDraft(): TransactionEntity? = db.transactionDao().getLatestDraft()

    /** Draft dipakai lagi kalau [existingId] masih valid; kalau belum ada, cek draft aktif atau buat baru. */
    suspend fun ensureDraft(existingId: Long?): TransactionEntity = draftCreationMutex.withLock {
        if (existingId != null) {
            db.transactionDao().getById(existingId)?.let { return@withLock it }
        }
        db.transactionDao().getLatestDraft()?.let { return@withLock it }
        return@withLock createDraftTransaction()
    }

    /** Memaksa pembuatan draft baru (mis. saat user klik + Transaksi Baru). */
    suspend fun createNewDraftExplicitly(): TransactionEntity = draftCreationMutex.withLock {
        createDraftTransaction()
    }

    suspend fun addProductToCart(transactionId: Long, product: ProductEntity, qty: Int = 1) {
        require(qty > 0) { "qty harus > 0" }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = db.transactionItemDao().getActiveByProduct(transactionId, product.id)
            if (existing != null) {
                val newQty = existing.qty + qty
                val billableQty = (newQty - existing.returnedQty).coerceAtLeast(0)
                db.transactionItemDao().update(
                    existing.copy(qty = newQty, subtotal = billableQty * product.sellPrice, updatedAt = now),
                )
            } else {
                db.transactionItemDao().insert(
                    TransactionItemEntity(
                        transactionId = transactionId,
                        itemType = Constants.ITEM_TYPE_PRODUCT,
                        productId = product.id,
                        serviceId = null,
                        itemName = product.name,
                        qty = qty,
                        usedQty = 0,
                        returnedQty = 0,
                        costPrice = product.costPrice,
                        sellPrice = product.sellPrice,
                        subtotal = qty * product.sellPrice,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }
            recalcTotals(transactionId, now)
        }
    }

    suspend fun addServiceToCart(transactionId: Long, service: ServiceEntity, qty: Int = 1) {
        require(qty > 0) { "qty harus > 0" }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = db.transactionItemDao().getActiveByService(transactionId, service.id)
            if (existing != null) {
                val newQty = existing.qty + qty
                val billableQty = (newQty - existing.returnedQty).coerceAtLeast(0)
                db.transactionItemDao().update(
                    existing.copy(qty = newQty, subtotal = billableQty * service.price, updatedAt = now),
                )
            } else {
                db.transactionItemDao().insert(
                    TransactionItemEntity(
                        transactionId = transactionId,
                        itemType = Constants.ITEM_TYPE_SERVICE,
                        productId = null,
                        serviceId = service.id,
                        itemName = service.name,
                        qty = qty,
                        usedQty = 0,
                        returnedQty = 0,
                        costPrice = 0,
                        sellPrice = service.price,
                        subtotal = qty * service.price,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }
            recalcTotals(transactionId, now)
        }
    }

    /**
     * Ubah qty pesanan di cart (BUKAN usedQty).
     * Mengembalikan false jika dilarang (mis. qty diturunkan di bawah usedQty).
     */
    suspend fun updateCartItemQty(transactionId: Long, itemId: Long, qty: Int): Boolean {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val item = db.transactionItemDao().getById(itemId) ?: return@withTransaction false
            if (qty < item.usedQty) {
                // Invariant: qty tidak boleh lebih kecil dari usedQty yang sudah terpasang
                return@withTransaction false
            }
            if (qty <= 0) {
                if (item.usedQty > item.returnedQty) {
                    // Dilarang menghapus item jika masih ada stok fisik terpakai yang belum di-undo/retur
                    return@withTransaction false
                }
                db.transactionItemDao().markRemoved(itemId, now)
            } else {
                val billableQty = (qty - item.returnedQty).coerceAtLeast(0)
                db.transactionItemDao().update(
                    item.copy(qty = qty, subtotal = billableQty * item.sellPrice, updatedAt = now),
                )
            }
            recalcTotals(transactionId, now)
            true
        }
    }

    suspend fun removeCartItem(transactionId: Long, itemId: Long): Boolean {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val item = db.transactionItemDao().getById(itemId) ?: return@withTransaction false
            if (item.usedQty > item.returnedQty) {
                // Dilarang menghapus item jika masih ada stok fisik terpakai yang belum di-undo/retur
                return@withTransaction false
            }
            db.transactionItemDao().markRemoved(itemId, now)
            recalcTotals(transactionId, now)
            true
        }
    }

    /** Update data pelanggan/motor draft (Section 7) — tidak menyentuh cart/total. */
    suspend fun updateTransactionCustomer(
        transactionId: Long,
        customerName: String?,
        motorBrand: String?,
        motorType: String?,
        plateNumber: String?,
    ) {
        val existing = db.transactionDao().getById(transactionId) ?: return
        db.transactionDao().update(
            existing.copy(
                customerName = customerName?.trim().takeUnless { it.isNullOrBlank() },
                motorBrand = motorBrand?.trim().takeUnless { it.isNullOrBlank() },
                motorType = motorType?.trim().takeUnless { it.isNullOrBlank() },
                plateNumber = plateNumber?.trim().takeUnless { it.isNullOrBlank() },
                plateNormalized = PlateNormalizer.normalize(plateNumber),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    /** Dipanggil hanya di dalam DB transaction — jumlah ulang subtotal per tipe & grand total (dikurangi retur). */
    private suspend fun recalcTotals(transactionId: Long, now: Long) {
        val items = db.transactionItemDao().getActiveItems(transactionId)
        val subtotalProduct = items.filter { it.itemType == Constants.ITEM_TYPE_PRODUCT }
            .sumOf { (it.qty - it.returnedQty).coerceAtLeast(0) * it.sellPrice }
        val subtotalService = items.filter { it.itemType == Constants.ITEM_TYPE_SERVICE }
            .sumOf { (it.qty - it.returnedQty).coerceAtLeast(0) * it.sellPrice }
        val transaction = db.transactionDao().getById(transactionId) ?: return
        db.transactionDao().update(
            transaction.copy(
                subtotalProduct = subtotalProduct,
                subtotalService = subtotalService,
                grandTotal = subtotalProduct + subtotalService,
                updatedAt = now,
            ),
        )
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

    // --- Stock: Mark Used / Undo / Return (Section 17-25, Phase 4) ---

    fun observeActiveProductItems(): Flow<List<ProductUsageRow>> = db.transactionItemDao().observeActiveProductItems()

    suspend fun markItemUsed(itemId: Long, qty: Int): StockOpResult {
        require(qty > 0) { "qty harus > 0" }
        val now = System.currentTimeMillis()
        var result: StockOpResult = StockOpResult.Success
        db.withTransaction {
            val item = db.transactionItemDao().getById(itemId) ?: return@withTransaction
            val productId = item.productId ?: return@withTransaction // jasa tidak punya stok (Section 10)
            val remaining = item.qty - item.usedQty
            if (qty > remaining) {
                result = StockOpResult.InsufficientStock(available = remaining, requested = qty)
                return@withTransaction
            }
            val product = db.productDao().getById(productId) ?: return@withTransaction
            val validation = StockMath.validateAdjustment(product.stock, -qty)
            if (validation is StockOpResult.InsufficientStock) {
                result = validation
                return@withTransaction
            }
            db.transactionItemDao().incrementUsedQty(itemId, qty, now)
            db.productDao().adjustStock(productId, -qty, now)
            db.stockMovementDao().insert(
                StockMovementEntity(
                    productId = productId,
                    type = Constants.MOVEMENT_SALE_USED,
                    quantity = -qty,
                    unitCost = product.costPrice,
                    referenceId = item.transactionId,
                    note = "Pakai: ${item.itemName}",
                    createdAt = now,
                ),
            )
        }
        return result
    }

    /** Balikin Mark Used yang salah pencet — hanya boleh sebatas usedQty yang belum di-return. */
    suspend fun undoItemUsage(itemId: Long, qty: Int): StockOpResult {
        require(qty > 0) { "qty harus > 0" }
        val now = System.currentTimeMillis()
        var result: StockOpResult = StockOpResult.Success
        db.withTransaction {
            val item = db.transactionItemDao().getById(itemId) ?: return@withTransaction
            val productId = item.productId ?: return@withTransaction
            val undoable = item.usedQty - item.returnedQty
            if (qty > undoable) {
                result = StockOpResult.InsufficientStock(available = undoable, requested = qty)
                return@withTransaction
            }
            val product = db.productDao().getById(productId) ?: return@withTransaction
            db.transactionItemDao().decrementUsedQty(itemId, qty, now)
            db.productDao().adjustStock(productId, qty, now)
            db.stockMovementDao().insert(
                StockMovementEntity(
                    productId = productId,
                    type = Constants.MOVEMENT_SALE_REVERSAL,
                    quantity = qty,
                    unitCost = product.costPrice,
                    referenceId = item.transactionId,
                    note = "Undo pemakaian: ${item.itemName}",
                    createdAt = now,
                ),
            )
        }
        return result
    }

    /** Customer balikin barang yang sudah terpasang (Section 11 invariant: returnedQty <= usedQty). */
    suspend fun returnItem(itemId: Long, qty: Int): StockOpResult {
        require(qty > 0) { "qty harus > 0" }
        val now = System.currentTimeMillis()
        var result: StockOpResult = StockOpResult.Success
        db.withTransaction {
            val item = db.transactionItemDao().getById(itemId) ?: return@withTransaction
            val productId = item.productId ?: return@withTransaction
            val returnable = item.usedQty - item.returnedQty
            if (qty > returnable) {
                result = StockOpResult.InsufficientStock(available = returnable, requested = qty)
                return@withTransaction
            }
            val product = db.productDao().getById(productId) ?: return@withTransaction
            val newReturned = item.returnedQty + qty
            val billableQty = (item.qty - newReturned).coerceAtLeast(0)
            db.transactionItemDao().update(
                item.copy(
                    returnedQty = newReturned,
                    subtotal = billableQty * item.sellPrice,
                    updatedAt = now,
                ),
            )
            db.productDao().adjustStock(productId, qty, now)
            db.stockMovementDao().insert(
                StockMovementEntity(
                    productId = productId,
                    type = Constants.MOVEMENT_SALE_REVERSAL,
                    quantity = qty,
                    unitCost = product.costPrice,
                    referenceId = item.transactionId,
                    note = "Return: ${item.itemName}",
                    createdAt = now,
                ),
            )
            recalcTotals(item.transactionId, now)
        }
        return result
    }

    // --- Complete / Payment (Section 17-25, Phase 5) ---

    /** Mark Used semua barang pending sekaligus, dipanggil sebelum Complete (Section 25). */
    suspend fun markAllUsed(transactionId: Long): MarkAllUsedResult {
        val pending = db.transactionItemDao().getActiveItems(transactionId)
            .filter { it.itemType == Constants.ITEM_TYPE_PRODUCT && it.usedQty < it.qty }
        var succeeded = 0
        val failed = mutableListOf<String>()
        for (item in pending) {
            when (markItemUsed(item.id, item.qty - item.usedQty)) {
                StockOpResult.Success -> succeeded++
                is StockOpResult.InsufficientStock -> failed += item.itemName
            }
        }
        return MarkAllUsedResult(succeeded, failed)
    }

    /**
     * DRAFT -> COMPLETED. Ditolak kalau masih ada barang belum di-Mark Used atau bayar kurang dari grand total.
     */
    suspend fun completeTransaction(transactionId: Long, paymentMethod: String, paidAmount: Long): CompleteResult {
        return db.withTransaction {
            val transaction = db.transactionDao().getById(transactionId) ?: return@withTransaction CompleteResult.InvalidState
            if (transaction.status != Constants.STATUS_DRAFT) return@withTransaction CompleteResult.InvalidState

            val items = db.transactionItemDao().getActiveItems(transactionId)
            if (items.isEmpty()) return@withTransaction CompleteResult.EmptyCart

            // Cek barang yang belum ditandai dipakai (untuk barang yang belum diretur)
            val pending = items.filter {
                it.itemType == Constants.ITEM_TYPE_PRODUCT && (it.qty - it.returnedQty) > (it.usedQty - it.returnedQty) && it.usedQty < it.qty
            }
            if (pending.isNotEmpty()) return@withTransaction CompleteResult.PendingItems(pending.map { it.itemName })

            if (paidAmount < transaction.grandTotal) {
                return@withTransaction CompleteResult.InsufficientPayment(shortfall = transaction.grandTotal - paidAmount)
            }

            val now = System.currentTimeMillis()
            db.transactionDao().update(
                transaction.copy(
                    paymentMethod = paymentMethod,
                    paidAmount = paidAmount,
                    changeAmount = paidAmount - transaction.grandTotal,
                    status = Constants.STATUS_COMPLETED,
                    completedAt = now,
                    updatedAt = now,
                ),
            )
            CompleteResult.Success
        }
    }

    // --- Riwayat (Section 8, Phase 7): list, detail, reprint, cancel, void ---

    fun observeTransactions(query: String, status: String): Flow<List<TransactionEntity>> {
        val trimmed = query.trim()
        val normalized = PlateNormalizer.normalize(trimmed).orEmpty()
        return db.transactionDao().search(trimmed, normalized, status)
    }

    /** DRAFT -> CANCELLED. Balikin stok barang yang sudah sempat Mark Used tapi belum di-return. */
    suspend fun cancelTransaction(transactionId: Long, reason: String?): Boolean {
        return db.withTransaction {
            val transaction = db.transactionDao().getById(transactionId) ?: return@withTransaction false
            if (transaction.status != Constants.STATUS_DRAFT) return@withTransaction false
            val note = "Batal transaksi" + (reason?.takeUnless { it.isBlank() }?.let { ": $it" } ?: "")
            reverseUsedStock(transactionId, note)
            val now = System.currentTimeMillis()
            db.transactionDao().update(transaction.copy(status = Constants.STATUS_CANCELLED, cancelledAt = now, updatedAt = now))
            true
        }
    }

    /** COMPLETED -> VOID (Section 8) — alasan wajib diisi, transaksi selesai dibatalkan belakangan. */
    suspend fun voidTransaction(transactionId: Long, reason: String): Boolean {
        require(reason.isNotBlank()) { "Alasan void wajib diisi" }
        return db.withTransaction {
            val transaction = db.transactionDao().getById(transactionId) ?: return@withTransaction false
            if (transaction.status != Constants.STATUS_COMPLETED) return@withTransaction false
            reverseUsedStock(transactionId, "Void: $reason")
            val now = System.currentTimeMillis()
            db.transactionDao().update(
                transaction.copy(status = Constants.STATUS_VOID, voidedAt = now, voidReason = reason, updatedAt = now),
            )
            true
        }
    }

    /** Balikin ke stok semua barang yang usedQty-nya belum sepenuhnya di-return (Cancel/Void). */
    private suspend fun reverseUsedStock(transactionId: Long, note: String) {
        val pending = db.transactionItemDao().getItemsWithUnreversedStock(transactionId)
            .filter { it.itemType == Constants.ITEM_TYPE_PRODUCT }
        for (item in pending) {
            val productId = item.productId ?: continue
            val qty = item.usedQty - item.returnedQty
            if (qty <= 0) continue
            val now = System.currentTimeMillis()
            val product = db.productDao().getById(productId) ?: continue
            db.transactionItemDao().incrementReturnedQty(item.id, qty, now)
            db.productDao().adjustStock(productId, qty, now)
            db.stockMovementDao().insert(
                StockMovementEntity(
                    productId = productId,
                    type = Constants.MOVEMENT_SALE_REVERSAL,
                    quantity = qty,
                    unitCost = product.costPrice,
                    referenceId = transactionId,
                    note = "$note — ${item.itemName}",
                    createdAt = now,
                ),
            )
        }
    }

    /** Snapshot nota dari data transaksi tersimpan, BUKAN master product terbaru (Section 29). */
    suspend fun buildReceipt(transactionId: Long): ReceiptData? {
        val transaction = db.transactionDao().getById(transactionId) ?: return null
        val items = db.transactionItemDao().getActiveItems(transactionId).mapNotNull {
            val billableQty = (it.qty - it.returnedQty).coerceAtLeast(0)
            if (billableQty <= 0) null
            else ReceiptItem(
                name = it.itemName,
                qty = billableQty,
                sellPrice = it.sellPrice,
                subtotal = billableQty * it.sellPrice,
            )
        }
        val settings = getAppSettings()
        val isDraft = transaction.status == Constants.STATUS_DRAFT
        return ReceiptData(
            shopName = settings.shopName,
            shopAddress = settings.shopAddress,
            shopPhone = settings.shopPhone,
            invoiceNumber = transaction.invoiceNumber,
            date = DateFormatter.formatDateTime(transaction.completedAt ?: transaction.createdAt),
            customerName = transaction.customerName,
            motorBrand = transaction.motorBrand,
            motorType = transaction.motorType,
            plateNumber = transaction.plateNumber,
            items = items,
            subtotalProduct = transaction.subtotalProduct,
            subtotalService = transaction.subtotalService,
            grandTotal = transaction.grandTotal,
            paidAmount = transaction.paidAmount.takeUnless { isDraft },
            changeAmount = transaction.changeAmount.takeUnless { isDraft },
            paymentMethod = transaction.paymentMethod,
            transactionStatus = transaction.status,
        )
    }

    // --- Settings: profil bengkel, printer, receipt toggles (Section 44, Phase 9) ---

    fun observeAppSettings(): Flow<AppSettings> = db.settingsDao().observeAll().map(::toAppSettings)

    suspend fun getAppSettings(): AppSettings = toAppSettings(db.settingsDao().getAll())

    suspend fun saveAppSettings(settings: AppSettings) {
        db.settingsDao().set(SettingEntity(Constants.SETTING_SHOP_NAME, settings.shopName.trim()))
        db.settingsDao().set(SettingEntity(Constants.SETTING_SHOP_ADDRESS, settings.shopAddress.trim()))
        db.settingsDao().set(SettingEntity(Constants.SETTING_SHOP_PHONE, settings.shopPhone.trim()))
        db.settingsDao().set(SettingEntity(Constants.SETTING_PRINTER_PAPER_WIDTH, settings.printerPaperWidth))
        db.settingsDao().set(SettingEntity(Constants.SETTING_AUTO_SHOW_RECEIPT, settings.autoShowReceipt.toString()))
    }

    private fun toAppSettings(rows: List<SettingEntity>): AppSettings {
        val map = rows.associate { it.key to it.value }
        return AppSettings(
            shopName = map[Constants.SETTING_SHOP_NAME] ?: "OBET JOY GARAGE",
            shopAddress = map[Constants.SETTING_SHOP_ADDRESS].orEmpty(),
            shopPhone = map[Constants.SETTING_SHOP_PHONE].orEmpty(),
            printerPaperWidth = map[Constants.SETTING_PRINTER_PAPER_WIDTH] ?: Constants.PAPER_WIDTH_58MM,
            autoShowReceipt = (map[Constants.SETTING_AUTO_SHOW_RECEIPT] ?: "true").toBoolean(),
        )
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
