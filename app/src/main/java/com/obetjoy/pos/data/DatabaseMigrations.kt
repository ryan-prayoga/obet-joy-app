package com.obetjoy.pos.data

/**
 * Migration Policy (plan Section 41a):
 *
 * - Sebelum rilis pertama ke user (fase dev/testing internal): boleh pakai
 *   fallbackToDestructiveMigration() di AppDatabase — lihat [AppDatabase.getInstance].
 * - Setelah rilis pertama (sudah ada data user real): WAJIB explicit Migration
 *   object per version bump di sini, destructive migration dilarang.
 *
 * Tambahkan Migration object di sini begitu database version naik dari 1,
 * lalu daftarkan lewat Room.databaseBuilder(...).addMigrations(MIGRATION_1_2, ...)
 * dan hapus fallbackToDestructiveMigration().
 */
object DatabaseMigrations {
    // val MIGRATION_1_2 = object : Migration(1, 2) {
    //     override fun migrate(db: SupportSQLiteDatabase) {
    //         db.execSQL("ALTER TABLE ...")
    //     }
    // }
}
