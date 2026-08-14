package com.obetjoy.pos.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.obetjoy.pos.data.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Insert
    suspend fun insert(product: ProductEntity): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY name ASC")
    fun observeActive(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isActive = 1 AND name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun search(query: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isActive = 1 AND stock <= minimumStock ORDER BY stock ASC")
    fun observeLowStock(): Flow<List<ProductEntity>>

    /** Dipanggil hanya di dalam DB transaction (Mark Used/Undo/Return/Adjustment/Stock In). */
    @Query("UPDATE products SET stock = stock + :delta, updatedAt = :updatedAt WHERE id = :id")
    suspend fun adjustStock(id: Long, delta: Int, updatedAt: Long)

    @Query("UPDATE products SET isActive = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun deactivate(id: Long, updatedAt: Long)
}
