package com.example.jurnaltreding.util

import com.example.jurnaltreding.data.local.Emotion
import com.example.jurnaltreding.data.local.JournalEntry

/** Hasil trading untuk satu emosi saat membeli, dihitung hanya dari posisi Closed. */
data class EmotionInsight(
    val emotion: Emotion,
    val closedCount: Int,
    val winCount: Int,
    val totalProfitLoss: Long
) {
    /** Closed yang untung / total Closed untuk emosi ini, 0.0 sampai 1.0. */
    val winRate: Double get() = if (closedCount == 0) 0.0 else winCount.toDouble() / closedCount
}

/**
 * Mengelompokkan posisi Closed menurut emosi. Emosi tanpa posisi Closed tidak ikut. Urutan: win rate
 * tertinggi dulu; jika sama, yang transaksinya lebih banyak, lalu yang total untung/ruginya lebih besar.
 */
fun calculateEmotionInsights(entries: List<JournalEntry>): List<EmotionInsight> =
    entries
        .filter { it.isClosed }
        .groupBy { it.emotion }
        .map { (emotion, group) ->
            EmotionInsight(
                emotion = emotion,
                closedCount = group.size,
                winCount = group.count { (it.profitLoss() ?: 0) > 0 },
                totalProfitLoss = group.sumOf { it.profitLoss() ?: 0 }
            )
        }
        .sortedWith(
            compareByDescending<EmotionInsight> { it.winRate }
                .thenByDescending { it.closedCount }
                .thenByDescending { it.totalProfitLoss }
        )

/**
 * Satu kalimat yang membandingkan emosi dengan win rate tertinggi dan terendah. Null jika belum ada
 * pembanding (kurang dari dua emosi) atau semua emosi win rate-nya sama. [insights] harus hasil
 * [calculateEmotionInsights] (sudah berurutan).
 */
fun emotionHighlight(insights: List<EmotionInsight>): String? {
    if (insights.size < 2) return null
    val best = insights.first()
    val worst = insights.last()
    if (best.winRate == worst.winRate) return null
    return "Win rate tertinggi saat ${best.emotion.label} " +
        "(${formatPercent(best.winRate)} dari ${best.closedCount} transaksi), " +
        "terendah saat ${worst.emotion.label} " +
        "(${formatPercent(worst.winRate)} dari ${worst.closedCount} transaksi)."
}
