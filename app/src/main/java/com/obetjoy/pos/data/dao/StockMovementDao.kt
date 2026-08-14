package com.obetjoy.pos.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.obetjoy.pos.data.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StockMovementDao {

    @Insert
    suspend fun insert(movement: StockMovementEntity): Long

    @Query("SELECT * FROM stock_movements WHERE productId = :productId ORDER BY createdAt DESC")
    fun observeByProduct(productId: Long): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE referenceId = :referenceId ORDER BY createdAt DESC")
    suspend fun getByReference(referenceId: Long): List<StockMovementEntity>
}
