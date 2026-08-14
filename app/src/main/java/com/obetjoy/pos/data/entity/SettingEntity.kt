package com.obetjoy.pos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Key-value settings tersimpan di Room (data terstruktur: profil bengkel, printer,
 * receipt toggles — Section 44). Preferensi ringan/sesi non-struktural memakai
 * DataStore Preferences terpisah, bukan table ini.
 */
@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey
    val key: String,
    val value: String,
)
