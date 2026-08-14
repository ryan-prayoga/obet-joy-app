package com.obetjoy.pos

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.obetjoy.pos.data.AppDatabase
import com.obetjoy.pos.repository.PosRepository

/**
 * Manual DI (no Hilt/Dagger per plan Section 3). Singleton database + repository
 * dipegang di sini, diakses lewat (application as ObetJoyApp).repository.
 */
class ObetJoyApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: PosRepository by lazy { PosRepository.getInstance(database) }

    override fun onCreate() {
        super.onCreate()
        // Identitas brand dashboard bengkel selalu dark, terlepas dari setting sistem.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
    }
}
