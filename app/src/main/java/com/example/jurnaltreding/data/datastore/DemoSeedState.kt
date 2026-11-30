package com.example.jurnaltreding.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

private val Context.demoSeedDataStore: DataStore<Preferences> by preferencesDataStore(name = "demo_seed")

/** Versi data demo yang sudah dimasukkan, supaya data contoh bisa diperbarui di perangkat yang sudah terisi. */
class DemoSeedState(context: Context) {

    private val dataStore = context.applicationContext.demoSeedDataStore

    /** 0 jika data demo belum pernah ditandai. */
    suspend fun version(): Int {
        val preferences = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
        return preferences[KEY] ?: 0
    }

    suspend fun setVersion(version: Int) {
        dataStore.edit { it[KEY] = version }
    }

    private companion object {
        val KEY = intPreferencesKey("seed_version")
    }
}
