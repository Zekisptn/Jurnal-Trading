package com.example.jurnaltreding.data.remote

/** Harga satu saham: harga terakhir dan penutupan hari bursa sebelumnya (dalam rupiah per lembar). */
data class StockQuote(
    val code: String,
    val price: Long,
    val previousClose: Long
) {
    /** Selisih harga terhadap penutupan sebelumnya; positif = naik. */
    val change: Long get() = price - previousClose

    /** Perubahan relatif: 0.012 berarti naik 1,2%. */
    val changeFraction: Double
        get() = if (previousClose == 0L) 0.0 else change.toDouble() / previousClose
}

/** Kumpulan harga beserta waktu pengambilannya (epoch milidetik). */
data class StockQuotes(
    val quotes: List<StockQuote>,
    val fetchedAtMillis: Long
)
