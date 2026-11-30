package com.example.jurnaltreding

import com.example.jurnaltreding.data.local.Emotion
import com.example.jurnaltreding.data.local.JournalEntry
import com.example.jurnaltreding.util.calculateEmotionInsights
import com.example.jurnaltreding.util.emotionHighlight
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmotionInsightTest {

    private val date = LocalDate.of(2026, 11, 1)

    /** Posisi Closed dengan harga beli 1.000, 1 lot; untung/rugi = (jual − 1.000) × 100. */
    private fun closed(emotion: Emotion, sellPrice: Long) = JournalEntry(
        userId = 1, stockCode = "BBCA", buyDate = date, buyPrice = 1_000, lots = 1,
        sellDate = date.plusDays(5), sellPrice = sellPrice, reason = "uji", emotion = emotion
    )

    private fun open(emotion: Emotion) = JournalEntry(
        userId = 1, stockCode = "BBCA", buyDate = date, buyPrice = 1_000, lots = 1,
        reason = "uji", emotion = emotion
    )

    @Test
    fun hanyaPosisiClosedYangDihitung() {
        val insights = calculateEmotionInsights(listOf(closed(Emotion.YAKIN, 1_100), open(Emotion.FOMO)))
        assertEquals(1, insights.size)
        assertEquals(Emotion.YAKIN, insights[0].emotion)
    }

    @Test
    fun menghitungWinRateDanTotalPerEmosi() {
        val insights = calculateEmotionInsights(
            listOf(
                closed(Emotion.YAKIN, 1_100),  // +10.000
                closed(Emotion.YAKIN, 1_200),  // +20.000
                closed(Emotion.FOMO, 900),     // -10.000
                closed(Emotion.FOMO, 1_050),   // +5.000
                closed(Emotion.FOMO, 800)      // -20.000
            )
        )
        val yakin = insights.first { it.emotion == Emotion.YAKIN }
        assertEquals(2, yakin.closedCount)
        assertEquals(2, yakin.winCount)
        assertEquals(30_000L, yakin.totalProfitLoss)
        assertEquals(1.0, yakin.winRate, 1e-9)

        val fomo = insights.first { it.emotion == Emotion.FOMO }
        assertEquals(3, fomo.closedCount)
        assertEquals(1, fomo.winCount)
        assertEquals(-25_000L, fomo.totalProfitLoss)
        assertEquals(1.0 / 3, fomo.winRate, 1e-9)
    }

    @Test
    fun impasBukanMenang() {
        val insights = calculateEmotionInsights(listOf(closed(Emotion.RAGU, 1_000)))
        assertEquals(0, insights[0].winCount)
        assertEquals(0L, insights[0].totalProfitLoss)
    }

    @Test
    fun urutanWinRateTertinggiDulu_lalu_transaksiTerbanyak() {
        val insights = calculateEmotionInsights(
            listOf(
                closed(Emotion.TAKUT, 900),
                closed(Emotion.FOMO, 1_100), closed(Emotion.FOMO, 900),
                closed(Emotion.YAKIN, 1_100)
            )
        )
        assertEquals(listOf(Emotion.YAKIN, Emotion.FOMO, Emotion.TAKUT), insights.map { it.emotion })
    }

    @Test
    fun tanpaPosisiClosed_kosong() {
        assertTrue(calculateEmotionInsights(listOf(open(Emotion.YAKIN))).isEmpty())
    }

    @Test
    fun highlight_nullJikaHanyaSatuEmosi() {
        val insights = calculateEmotionInsights(listOf(closed(Emotion.YAKIN, 1_100)))
        assertNull(emotionHighlight(insights))
    }

    @Test
    fun highlight_nullJikaWinRateSemuaSama() {
        val insights = calculateEmotionInsights(listOf(closed(Emotion.YAKIN, 1_100), closed(Emotion.FOMO, 1_100)))
        assertNull(emotionHighlight(insights))
    }

    @Test
    fun highlight_menyebutEmosiTertinggiDanTerendah() {
        val insights = calculateEmotionInsights(
            listOf(closed(Emotion.YAKIN, 1_100), closed(Emotion.YAKIN, 1_200), closed(Emotion.RAGU, 900))
        )
        assertEquals(
            "Win rate tertinggi saat Yakin (100% dari 2 transaksi), terendah saat Ragu (0% dari 1 transaksi).",
            emotionHighlight(insights)
        )
    }
}
