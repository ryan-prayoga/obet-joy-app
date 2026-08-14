package com.obetjoy.pos.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.obetjoy.pos.data.dao.ProductDao
import com.obetjoy.pos.data.dao.ServiceDao
import com.obetjoy.pos.data.dao.SettingsDao
import com.obetjoy.pos.data.dao.StockMovementDao
import com.obetjoy.pos.data.dao.TransactionDao
import com.obetjoy.pos.data.dao.TransactionItemDao
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.data.entity.SettingEntity
import com.obetjoy.pos.data.entity.StockMovementEntity
import com.obetjoy.pos.data.entity.TransactionEntity
import com.obetjoy.pos.data.entity.TransactionItemEntity

@Database(
    entities = [
        ProductEntity::class,
        ServiceEntity::class,
        TransactionEntity::class,
        TransactionItemEntity::class,
        StockMovementEntity::class,
        SettingEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao
    abstract fun serviceDao(): ServiceDao
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionItemDao(): TransactionItemDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        private const val DB_NAME = "obetjoy_pos.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: build(context).also { instance = it }
            }
        }

        private fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                // Section 41a: hanya boleh selama belum ada rilis dengan data user real.
                // Ganti dengan .addMigrations(DatabaseMigrations.MIGRATION_1_2, ...) setelah rilis pertama.
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
