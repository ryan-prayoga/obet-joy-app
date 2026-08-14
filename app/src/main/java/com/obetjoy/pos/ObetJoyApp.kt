package com.obetjoy.pos

import android.app.Application
import com.obetjoy.pos.data.AppDatabase
import com.obetjoy.pos.repository.PosRepository

/**
 * Manual DI (no Hilt/Dagger per plan Section 3). Singleton database + repository
 * dipegang di sini, diakses lewat (application as ObetJoyApp).repository.
 */
class ObetJoyApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: PosRepository by lazy { PosRepository.getInstance(database) }
}
