package com.example.jurnaltreding.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.jurnaltreding.data.remote.StockQuote
import com.example.jurnaltreding.data.remote.StockQuotes
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val Context.stockQuoteDataStore: DataStore<Preferences> by preferencesDataStore(name = "stock_quotes")

/** Menyimpan harga saham terakhir yang berhasil diambil supaya tetap tampil saat offline. */
class StockQuoteCache(context: Context) {

    private val dataStore = context.applicationContext.stockQuoteDataStore

    /** Harga tersimpan, atau null jika belum ada atau isinya rusak. */
    suspend fun read(): StockQuotes? {
        val preferences = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
        val raw = preferences[KEY] ?: return null
        return try {
            decode(raw)
        } catch (e: JSONException) {
            null
        }
    }

    suspend fun write(quotes: StockQuotes) {
        dataStore.edit { it[KEY] = encode(quotes) }
    }

    private companion object {
        val KEY = stringPreferencesKey("quotes_json")
    }
}

private fun encode(quotes: StockQuotes): String {
    val items = JSONArray()
    quotes.quotes.forEach { quote ->
        items.put(
            JSONObject()
                .put("code", quote.code)
                .put("price", quote.price)
                .put("previousClose", quote.previousClose)
        )
    }
    return JSONObject()
        .put("fetchedAt", quotes.fetchedAtMillis)
        .put("quotes", items)
        .toString()
}

private fun decode(raw: String): StockQuotes {
    val root = JSONObject(raw)
    val items = root.getJSONArray("quotes")
    val quotes = List(items.length()) { index ->
        val item = items.getJSONObject(index)
        StockQuote(
            code = item.getString("code"),
            price = item.getLong("price"),
            previousClose = item.getLong("previousClose")
        )
    }
    return StockQuotes(quotes = quotes, fetchedAtMillis = root.getLong("fetchedAt"))
}
