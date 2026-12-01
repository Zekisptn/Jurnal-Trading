package com.example.jurnaltreding

import android.app.Application
import com.example.jurnaltreding.data.local.DemoDataSeeder
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class JurnalApplication : Application() {

    @Inject lateinit var demoDataSeeder: DemoDataSeeder

    override fun onCreate() {
        super.onCreate()
        // Isi akun dan catatan contoh di latar belakang agar aplikasi langsung terlihat berjalan.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { demoDataSeeder.seedIfNeeded() }
    }
}
