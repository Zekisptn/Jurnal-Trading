package com.example.jurnaltreding

import androidx.lifecycle.SavedStateHandle
import com.example.jurnaltreding.data.local.Emotion
import com.example.jurnaltreding.data.local.JournalEntry
import com.example.jurnaltreding.ui.journal.JournalFormUiState
import com.example.jurnaltreding.ui.journal.JournalFormViewModel
import com.example.jurnaltreding.ui.navigation.Routes
import com.example.jurnaltreding.util.JournalField
import com.example.jurnaltreding.util.JournalFormInput
import java.io.IOException
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class JournalFormViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 11, 20)

    private fun validInput() = JournalFormInput(
        stockCode = "bbca", buyDate = today, buyPrice = "9500", lots = "2",
        reason = "Laba bank solid", emotion = Emotion.YAKIN
    )

    private fun newForm(journal: FakeJournalRepository, entryId: Long? = null) = JournalFormViewModel(
        SavedStateHandle(mapOf(Routes.ARG_ENTRY_ID to (entryId ?: Routes.NO_ENTRY_ID))),
        FakeUserRepository(userId = 1L),
        journal
    )

    @Test
    fun simpanCatatanBaruMasukKeRepositoryMilikUserLogin() {
        val journal = FakeJournalRepository()
        val vm = newForm(journal)

        vm.save(validInput())

        assertEquals(1, journal.all.size)
        assertEquals(1L, journal.all[0].userId)
        assertEquals("BBCA", journal.all[0].stockCode)
        assertTrue((vm.uiState.value as JournalFormUiState.Editing).isSaved)
    }

    @Test
    fun inputTidakValidTidakDisimpanDanAdaErrorPerField() {
        val journal = FakeJournalRepository()
        val vm = newForm(journal)

        vm.save(validInput().copy(stockCode = "", buyPrice = "0", lots = "0"))

        val state = vm.uiState.value as JournalFormUiState.Editing
        assertEquals(0, journal.addCalls)
        assertNotNull(state.fieldErrors[JournalField.STOCK_CODE])
        assertNotNull(state.fieldErrors[JournalField.BUY_PRICE])
        assertNotNull(state.fieldErrors[JournalField.LOTS])
    }

    @Test
    fun tanggalJualSebelumTanggalBeliDitolak() {
        val journal = FakeJournalRepository()
        val vm = newForm(journal)

        vm.save(validInput().copy(isSold = true, sellDate = today.minusDays(3), sellPrice = "10000"))

        val state = vm.uiState.value as JournalFormUiState.Editing
        assertNotNull(state.fieldErrors[JournalField.SELL_DATE])
        assertEquals(0, journal.addCalls)
    }

    @Test
    fun kegagalanDatabaseSaatSimpanMenampilkanPesanError() {
        val journal = FakeJournalRepository().apply { writeError = IOException("disk penuh") }
        val vm = newForm(journal)

        vm.save(validInput())

        val state = vm.uiState.value as JournalFormUiState.Editing
        assertEquals("Gagal menyimpan catatan. Coba lagi.", state.saveError)
        assertEquals(false, state.isSaved)
        assertEquals(false, state.isSaving)
    }

    @Test
    fun modeEditMemuatDataLamaLaluMemperbarui() {
        val old = JournalEntry(
            id = 5, userId = 1, stockCode = "TLKM", buyDate = today, buyPrice = 3000, lots = 1,
            reason = "Dividen", emotion = Emotion.RAGU
        )
        val journal = FakeJournalRepository(listOf(old))
        val vm = newForm(journal, entryId = 5)

        val loaded = vm.uiState.value as JournalFormUiState.Editing
        assertTrue(loaded.isEditMode)
        assertEquals("TLKM", loaded.initialInput.stockCode)

        vm.save(loaded.initialInput.copy(reason = "Dividen dan prospek"))

        assertEquals(1, journal.all.size)
        assertEquals("Dividen dan prospek", journal.all[0].reason)
    }

    @Test
    fun catatanMilikUserLainTidakBisaDibuka() {
        val other = JournalEntry(
            id = 9, userId = 2, stockCode = "ASII", buyDate = today, buyPrice = 5000, lots = 1,
            reason = "x", emotion = Emotion.FOMO
        )
        val vm = newForm(FakeJournalRepository(listOf(other)), entryId = 9)

        assertTrue(vm.uiState.value is JournalFormUiState.NotFound)
    }
}
