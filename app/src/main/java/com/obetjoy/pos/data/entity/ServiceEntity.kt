package com.obetjoy.pos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Jasa. Tidak punya stok dan tidak punya cost price pada MVP (Section 6).
 */
@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val price: Long,
    val isActive: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
)
