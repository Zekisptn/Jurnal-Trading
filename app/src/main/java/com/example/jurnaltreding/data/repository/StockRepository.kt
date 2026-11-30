package com.example.jurnaltreding.data.repository

import com.example.jurnaltreding.data.remote.StockQuotes
import kotlinx.coroutines.flow.StateFlow

interface StockRepository {
    /**
     * Harga terakhir per kode saham dari semua pengambilan sejauh ini: daftar pantau di Dashboard
     * dan saham dari posisi Open. Harga dari cache ikut masuk, jadi bisa lebih lama dari yang terbaru.
     */
    val latestPrices: StateFlow<Map<String, Long>>

    /** Harga daftar pantau yang pernah berhasil diambil, atau null jika belum ada. */
    suspend fun cachedQuotes(): StockQuotes?

    /**
     * Mengambil harga terbaru untuk daftar pantau dan menyimpannya.
     * Melempar [java.io.IOException] jika tidak ada satu pun harga yang berhasil diambil.
     */
    suspend fun refreshQuotes(): StockQuotes

    /**
     * Memastikan harga [codes] sudah cukup baru di [latestPrices]; kode yang baru saja diambil
     * dilewati supaya server tidak dibanjiri permintaan. [forceRefresh] memperpendek batas "baru".
     * Tidak pernah melempar karena kegagalan jaringan: harga lama tetap dipakai.
     */
    suspend fun ensurePrices(codes: Set<String>, forceRefresh: Boolean = false)
}
