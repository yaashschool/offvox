package com.yaash.offvox

import android.app.Application
import com.yaash.offvox.models.ModelRepository
import com.yaash.offvox.prefs.OffVoxPreferences

class OffVoxApp : Application() {
    lateinit var prefs: OffVoxPreferences
        private set

    lateinit var modelRepository: ModelRepository
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = OffVoxPreferences(this)
        modelRepository = ModelRepository(this)
    }
}
