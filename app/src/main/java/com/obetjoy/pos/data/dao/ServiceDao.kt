package com.obetjoy.pos.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.obetjoy.pos.data.entity.ServiceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceDao {

    @Insert
    suspend fun insert(service: ServiceEntity): Long

    @Update
    suspend fun update(service: ServiceEntity)

    @Query("SELECT * FROM services WHERE id = :id")
    suspend fun getById(id: Long): ServiceEntity?

    @Query("SELECT * FROM services WHERE isActive = 1 ORDER BY name ASC")
    fun observeActive(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services WHERE isActive = 1 AND name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun search(query: String): Flow<List<ServiceEntity>>

    @Query("UPDATE services SET isActive = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun deactivate(id: Long, updatedAt: Long)
}
