package com.example.jurnaltreding.data.remote

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/** Sumber harga saham. Melempar [IOException] jika permintaan gagal atau respons tidak valid. */
interface StockApi {
    suspend fun fetchQuote(code: String): StockQuote
}

/**
 * Harga dari endpoint chart Yahoo Finance (tidak resmi, tanpa API key). Kode saham IDX memakai
 * akhiran ".JK". Harga bisa tertunda dan endpoint sewaktu-waktu dapat berubah atau membatasi
 * permintaan, jadi pemanggil harus siap menangani kegagalan.
 */
class YahooStockApi : StockApi {

    override suspend fun fetchQuote(code: String): StockQuote = withContext(Dispatchers.IO) {
        val url = URL("https://query1.finance.yahoo.com/v8/finance/chart/$code.JK?interval=1d&range=1d")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "Mozilla/5.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) throw IOException("HTTP $status untuk $code")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseQuote(code, body)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}

internal fun parseQuote(code: String, body: String): StockQuote {
    try {
        val meta = JSONObject(body)
            .getJSONObject("chart")
            .getJSONArray("result")
            .getJSONObject(0)
            .getJSONObject("meta")
        return StockQuote(
            code = code,
            price = meta.getDouble("regularMarketPrice").roundToLong(),
            previousClose = meta.getDouble("chartPreviousClose").roundToLong()
        )
    } catch (e: JSONException) {
        throw IOException("Respons harga $code tidak valid", e)
    }
}
