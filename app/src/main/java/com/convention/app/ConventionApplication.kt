package com.convention.app

import android.app.Application
import com.convention.app.data.AppDatabase
import com.convention.app.data.ConventionRepository
import com.convention.app.data.CurrencyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ConventionApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val repository: ConventionRepository by lazy { ConventionRepository(database) }

    val currencyRepository: CurrencyRepository by lazy { CurrencyRepository(this) }

    override fun onCreate() {
        super.onCreate()
        // Seed starter cost presets exactly once (flag survives preset deletions).
        val flags = getSharedPreferences("convention_flags", MODE_PRIVATE)
        if (!flags.getBoolean("presets_seeded", false)) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { repository.seedDefaultPresetsIfNeeded() }
                flags.edit().putBoolean("presets_seeded", true).apply()
            }
        }
    }
}
