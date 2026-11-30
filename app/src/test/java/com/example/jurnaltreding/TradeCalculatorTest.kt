package com.example.jurnaltreding

import com.example.jurnaltreding.data.local.Emotion
import com.example.jurnaltreding.data.local.JournalEntry
import com.example.jurnaltreding.util.floatingProfitLoss
import com.example.jurnaltreding.util.floatingProfitLossFraction
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TradeCalculatorTest {

    private fun open(buyPrice: Long = 6_000, lots: Int = 5) = JournalEntry(
        userId = 1,
        stockCode = "BBCA",
        buyDate = LocalDate.of(2026, 11, 1),
        buyPrice = buyPrice,
        lots = lots,
        reason = "uji",
        emotion = Emotion.YAKIN
    )

    @Test
    fun floatingProfitLoss_naik_positif() {
        // (6.250 - 6.000) x 5 lot x 100 lembar = 125.000
        assertEquals(125_000L, open().floatingProfitLoss(6_250))
    }

    @Test
    fun floatingProfitLoss_turun_negatif() {
        // (5.900 - 6.000) x 5 x 100 = -50.000
        assertEquals(-50_000L, open().floatingProfitLoss(5_900))
    }

    @Test
    fun floatingProfitLoss_samaDenganHargaBeli_nol() {
        assertEquals(0L, open().floatingProfitLoss(6_000))
    }

    @Test
    fun floatingProfitLoss_posisiClosed_null() {
        val closed = open().copy(sellDate = LocalDate.of(2026, 11, 20), sellPrice = 6_500)
        assertNull(closed.floatingProfitLoss(7_000))
        assertNull(closed.floatingProfitLossFraction(7_000))
    }

    @Test
    fun floatingProfitLossFraction_dihitungTerhadapHargaBeli() {
        assertEquals(0.05, open().floatingProfitLossFraction(6_300)!!, 1e-9)
        assertEquals(-0.1, open().floatingProfitLossFraction(5_400)!!, 1e-9)
    }
}
