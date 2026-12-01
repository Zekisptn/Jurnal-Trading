package com.example.jurnaltreding.di

import android.content.Context
import com.example.jurnaltreding.data.datastore.DemoSeedState
import com.example.jurnaltreding.data.datastore.SessionManager
import com.example.jurnaltreding.data.datastore.StockQuoteCache
import com.example.jurnaltreding.data.local.AppDatabase
import com.example.jurnaltreding.data.local.DemoDataSeeder
import com.example.jurnaltreding.data.local.JournalDao
import com.example.jurnaltreding.data.local.UserDao
import com.example.jurnaltreding.data.remote.StockApi
import com.example.jurnaltreding.data.remote.YahooStockApi
import com.example.jurnaltreding.data.repository.JournalRepository
import com.example.jurnaltreding.data.repository.NetworkStockRepository
import com.example.jurnaltreding.data.repository.RoomJournalRepository
import com.example.jurnaltreding.data.repository.RoomUserRepository
import com.example.jurnaltreding.data.repository.StockRepository
import com.example.jurnaltreding.data.repository.UserRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Dependency injection Hilt: satu tempat yang mendefinisikan cara membuat semua dependency. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase = AppDatabase.create(context)

    @Provides fun provideUserDao(db: AppDatabase): UserDao = db.userDao()

    @Provides fun provideJournalDao(db: AppDatabase): JournalDao = db.journalDao()

    @Provides @Singleton
    fun provideSessionManager(@ApplicationContext context: Context) = SessionManager(context)

    @Provides @Singleton
    fun provideStockQuoteCache(@ApplicationContext context: Context) = StockQuoteCache(context)

    @Provides @Singleton
    fun provideDemoSeedState(@ApplicationContext context: Context) = DemoSeedState(context)

    @Provides @Singleton
    fun provideStockApi(): StockApi = YahooStockApi()

    @Provides @Singleton
    fun provideUserRepository(userDao: UserDao, sessionManager: SessionManager): UserRepository =
        RoomUserRepository(userDao, sessionManager)

    @Provides @Singleton
    fun provideJournalRepository(journalDao: JournalDao): JournalRepository = RoomJournalRepository(journalDao)

    @Provides @Singleton
    fun provideStockRepository(api: StockApi, cache: StockQuoteCache): StockRepository =
        NetworkStockRepository(api, cache)

    @Provides
    fun provideDemoDataSeeder(userDao: UserDao, journalDao: JournalDao, state: DemoSeedState) =
        DemoDataSeeder(userDao, journalDao, state)
}
