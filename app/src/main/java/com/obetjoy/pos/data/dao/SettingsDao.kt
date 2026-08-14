package com.obetjoy.pos.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.obetjoy.pos.data.entity.SettingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {

    @Upsert
    suspend fun set(setting: SettingEntity)

    @Query("SELECT * FROM settings WHERE key = :key")
    suspend fun get(key: String): SettingEntity?

    @Query("SELECT * FROM settings WHERE key = :key")
    fun observe(key: String): Flow<SettingEntity?>

    @Query("SELECT * FROM settings")
    fun observeAll(): Flow<List<SettingEntity>>

    @Query("SELECT * FROM settings")
    suspend fun getAll(): List<SettingEntity>
}
