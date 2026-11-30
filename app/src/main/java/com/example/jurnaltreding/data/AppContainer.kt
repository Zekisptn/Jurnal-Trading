package com.example.jurnaltreding.data

import android.content.Context
import com.example.jurnaltreding.data.datastore.DemoSeedState
import com.example.jurnaltreding.data.datastore.SessionManager
import com.example.jurnaltreding.data.datastore.StockQuoteCache
import com.example.jurnaltreding.data.remote.YahooStockApi
import com.example.jurnaltreding.data.repository.NetworkStockRepository
import com.example.jurnaltreding.data.repository.StockRepository
import com.example.jurnaltreding.data.local.AppDatabase
import com.example.jurnaltreding.data.local.DemoDataSeeder
import com.example.jurnaltreding.data.repository.JournalRepository
import com.example.jurnaltreding.data.repository.RoomJournalRepository
import com.example.jurnaltreding.data.repository.RoomUserRepository
import com.example.jurnaltreding.data.repository.UserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Dependency injection manual: satu tempat untuk membuat repository. */
interface AppContainer {
    val userRepository: UserRepository
    val journalRepository: JournalRepository
    val stockRepository: StockRepository
}

/** Container utama: data di Room, sesi login di DataStore. */
class AppDataContainer(context: Context) : AppContainer {

    private val database: AppDatabase by lazy { AppDatabase.create(context) }
    private val sessionManager: SessionManager by lazy { SessionManager(context) }

    override val userRepository: UserRepository by lazy {
        RoomUserRepository(database.userDao(), sessionManager)
    }

    override val journalRepository: JournalRepository by lazy {
        RoomJournalRepository(database.journalDao())
    }

    override val stockRepository: StockRepository by lazy {
        NetworkStockRepository(YahooStockApi(), StockQuoteCache(context))
    }

    init {
        // Isi akun dan catatan contoh di latar belakang agar aplikasi langsung terlihat berjalan.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            DemoDataSeeder(database.userDao(), database.journalDao(), DemoSeedState(context)).seedIfNeeded()
        }
    }
}
