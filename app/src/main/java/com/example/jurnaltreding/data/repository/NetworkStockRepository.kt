package com.example.jurnaltreding.data.repository

import com.example.jurnaltreding.data.datastore.StockQuoteCache
import com.example.jurnaltreding.data.remote.StockApi
import com.example.jurnaltreding.data.remote.StockQuote
import com.example.jurnaltreding.data.remote.StockQuotes
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Harga dari [StockApi] untuk daftar pantau tetap dan posisi Open, dengan cadangan di [StockQuoteCache]. */
class NetworkStockRepository(
    private val api: StockApi,
    private val cache: StockQuoteCache
) : StockRepository {

    private class Attempt(val atMillis: Long, val succeeded: Boolean)

    /** Satu permintaan jaringan pada satu waktu; juga melindungi [attempts]. */
    private val mutex = Mutex()
    private val attempts = mutableMapOf<String, Attempt>()

    private val _latestPrices = MutableStateFlow<Map<String, Long>>(emptyMap())
    override val latestPrices: StateFlow<Map<String, Long>> = _latestPrices.asStateFlow()

    override suspend fun cachedQuotes(): StockQuotes? {
        val cached = cache.read()
        if (cached != null) publishCached(cached)
        return cached
    }

    override suspend fun refreshQuotes(): StockQuotes = mutex.withLock {
        val fresh = mutableMapOf<String, StockQuote>()
        WATCHLIST.forEachIndexed { index, code ->
            // Jeda antar permintaan supaya tidak terkena pembatasan laju dari server.
            if (index > 0) delay(REQUEST_GAP_MS)
            fetchOne(code)?.let { fresh[code] = it }
        }
        if (fresh.isEmpty()) throw IOException("Tidak ada harga saham yang berhasil diambil")

        // Saham yang gagal diambil memakai harga lama dari cache agar daftarnya tetap utuh.
        val previous = cache.read()?.quotes.orEmpty().associateBy { it.code }
        val merged = WATCHLIST.mapNotNull { code -> fresh[code] ?: previous[code] }
        val result = StockQuotes(quotes = merged, fetchedAtMillis = System.currentTimeMillis())
        cache.write(result)
        result
    }

    override suspend fun ensurePrices(codes: Set<String>, forceRefresh: Boolean) {
        if (codes.isEmpty()) return
        mutex.withLock {
            // Belum ada harga sama sekali (mis. layar ini dibuka sebelum Dashboard): pakai cache dulu.
            if (_latestPrices.value.isEmpty()) cache.read()?.let(::publishCached)

            val now = System.currentTimeMillis()
            val due = codes.filter { code ->
                val attempt = attempts[code]
                attempt == null || now - attempt.atMillis >= maxAgeMillis(attempt, forceRefresh)
            }
            due.forEachIndexed { index, code ->
                if (index > 0) delay(REQUEST_GAP_MS)
                fetchOne(code)
            }
        }
    }

    /** Mengambil satu harga, mencatat percobaannya, dan mempublikasikan hasilnya. Null jika gagal. */
    private suspend fun fetchOne(code: String): StockQuote? {
        return try {
            val quote = api.fetchQuote(code)
            attempts[code] = Attempt(System.currentTimeMillis(), succeeded = true)
            _latestPrices.update { it + (code to quote.price) }
            quote
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Gagal (offline, kode tidak dikenal, dibatasi server): harga lama tetap dipakai.
            attempts[code] = Attempt(System.currentTimeMillis(), succeeded = false)
            null
        }
    }

    /** Harga cache hanya mengisi yang belum ada, supaya tidak menimpa harga yang lebih baru. */
    private fun publishCached(cached: StockQuotes) {
        val cachedPrices = cached.quotes.associate { it.code to it.price }
        _latestPrices.update { cachedPrices + it }
    }

    private fun maxAgeMillis(attempt: Attempt, forceRefresh: Boolean): Long = when {
        forceRefresh -> FORCE_MAX_AGE_MS
        attempt.succeeded -> FRESH_MS
        else -> RETRY_AFTER_FAILURE_MS
    }

    private companion object {
        val WATCHLIST = listOf("BBCA", "BBRI", "BMRI", "TLKM", "ASII", "ADRO", "ANTM", "GOTO")
        const val REQUEST_GAP_MS = 250L
        const val FRESH_MS = 2 * 60_000L
        const val RETRY_AFTER_FAILURE_MS = 30_000L
        const val FORCE_MAX_AGE_MS = 10_000L
    }
}
