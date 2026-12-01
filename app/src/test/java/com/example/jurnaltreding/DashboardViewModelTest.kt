package com.example.jurnaltreding

import com.example.jurnaltreding.data.local.Emotion
import com.example.jurnaltreding.data.local.JournalEntry
import com.example.jurnaltreding.ui.dashboard.DashboardUiState
import com.example.jurnaltreding.ui.dashboard.DashboardViewModel
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DashboardViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val date = LocalDate.of(2026, 11, 1)

    private fun entry(id: Long, userId: Long, code: String, sell: Long?, emotion: Emotion = Emotion.YAKIN) =
        JournalEntry(
            id = id, userId = userId, stockCode = code, buyDate = date.plusDays(id), buyPrice = 1_000, lots = 1,
            sellDate = sell?.let { date.plusDays(id + 5) }, sellPrice = sell, reason = "uji", emotion = emotion
        )

    @Test
    fun ringkasanDihitungDariDataMilikUserSaja() {
        val journal = FakeJournalRepository(
            listOf(
                entry(1, 1, "BBCA", sell = 1_200),   // untung +20.000
                entry(2, 1, "TLKM", sell = 900),     // rugi -10.000
                entry(3, 1, "BBRI", sell = null),    // Open
                entry(4, 2, "ASII", sell = 5_000)    // milik user lain: harus diabaikan
            )
        )
        val vm = DashboardViewModel(FakeUserRepository(userId = 1L), journal, FakeStockRepository())

        val state = vm.uiState.value as DashboardUiState.Success
        assertEquals("Rama", state.userName)
        assertEquals(3, state.stats.totalEntries)
        assertEquals(1, state.stats.openCount)
        assertEquals(10_000L, state.stats.totalProfitLoss)
        assertEquals(0.5, state.stats.winRate!!, 0.0001)
    }

    @Test
    fun belumAdaDataMenghasilkanStatistikKosong() {
        val vm = DashboardViewModel(FakeUserRepository(), FakeJournalRepository(), FakeStockRepository())

        val state = vm.uiState.value as DashboardUiState.Success
        assertEquals(0, state.stats.totalEntries)
        assertNull(state.stats.winRate)
        assertTrue(state.emotionInsights.isEmpty())
    }

    @Test
    fun hargaTerakhirHanyaDipakaiUntukPosisiOpen() {
        val journal = FakeJournalRepository(
            listOf(entry(1, 1, "BBCA", sell = null), entry(2, 1, "TLKM", sell = 1_100))
        )
        val stocks = FakeStockRepository().apply { setPrices(mapOf("BBCA" to 9_800L, "TLKM" to 3_000L)) }
        val vm = DashboardViewModel(FakeUserRepository(), journal, stocks)

        val state = vm.uiState.value as DashboardUiState.Success
        assertEquals(mapOf("BBCA" to 9_800L), state.livePrices)
        assertTrue(stocks.requestedCodes.any { it == setOf("BBCA") })
    }

    @Test
    fun kegagalanMembacaDatabaseMenjadiStateError() {
        val journal = FakeJournalRepository().apply { readError = IOException("db rusak") }
        val vm = DashboardViewModel(FakeUserRepository(), journal, FakeStockRepository())

        assertTrue(vm.uiState.value is DashboardUiState.Error)
    }

    @Test
    fun dashboardReaktifSaatCatatanBertambah() {
        val journal = FakeJournalRepository()
        val vm = DashboardViewModel(FakeUserRepository(), journal, FakeStockRepository())
        assertEquals(0, (vm.uiState.value as DashboardUiState.Success).stats.totalEntries)

        runBlocking { journal.addEntry(entry(0, 1, "BBCA", sell = 1_100)) }

        assertEquals(1, (vm.uiState.value as DashboardUiState.Success).stats.totalEntries)
    }
}
