package com.amanvilla.materialsstoke

import android.app.Application
import com.amanvilla.materialsstoke.data.DemoInventoryRepository
import com.amanvilla.materialsstoke.data.FirebaseInventoryRepository
import com.amanvilla.materialsstoke.data.LocalLaborRepository
import com.amanvilla.materialsstoke.data.ThemePreferences
import com.google.firebase.FirebaseApp

class MaterialsStokeApp : Application() {

    lateinit var themePreferences: ThemePreferences
        private set

    lateinit var firebaseRepository: FirebaseInventoryRepository
        private set

    lateinit var demoRepository: DemoInventoryRepository
        private set

    lateinit var localLaborRepository: LocalLaborRepository
        private set

    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (_: Exception) {
            // App gracefully falls back to Offline / Demo Mode when Firebase is unconfigured
        }

        themePreferences = ThemePreferences(this)
        firebaseRepository = FirebaseInventoryRepository(this)
        demoRepository = DemoInventoryRepository(this)
        localLaborRepository = LocalLaborRepository(this)
    }
}
