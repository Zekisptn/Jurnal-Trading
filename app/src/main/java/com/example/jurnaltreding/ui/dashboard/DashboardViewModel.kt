package com.example.jurnaltreding.ui.dashboard

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jurnaltreding.data.local.JournalEntry
import com.example.jurnaltreding.data.repository.JournalRepository
import com.example.jurnaltreding.data.repository.StockRepository
import com.example.jurnaltreding.data.repository.UserRepository
import com.example.jurnaltreding.util.EmotionInsight
import com.example.jurnaltreding.util.JournalStats
import com.example.jurnaltreding.util.calculateEmotionInsights
import com.example.jurnaltreding.util.calculateStats
import com.example.jurnaltreding.util.emotionHighlight
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Error(val message: String) : DashboardUiState

    /** Jika [stats] menunjukkan 0 transaksi, layar menampilkan state kosong. */
    data class Success(
        val userName: String,
        val stats: JournalStats,
        val recentEntries: List<JournalEntry>,
        /** Harga terakhir per kode saham, hanya untuk posisi Open di [recentEntries]. */
        val livePrices: Map<String, Long> = emptyMap(),
        /** Hasil trading per emosi dari posisi Closed; kosong jika belum ada posisi Closed. */
        val emotionInsights: List<EmotionInsight> = emptyList(),
        val emotionHighlight: String? = null
    ) : DashboardUiState
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val journalRepository: JournalRepository,
    private val stockRepository: StockRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /** Kode saham semua posisi Open milik user; dipakai untuk mengambil harga terakhir. */
    private var openCodes: Set<String> = emptySet()

    init {
        load()
    }

    /** Memperbarui harga terakhir posisi Open; dipanggil bersama tombol refresh harga saham. */
    fun refreshPrices() {
        val codes = openCodes
        viewModelScope.launch { stockRepository.ensurePrices(codes, forceRefresh = true) }
    }

    /** Mulai mengamati data; dipakai juga oleh tombol "Coba lagi". */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = DashboardUiState.Loading
            val entriesFlow = userRepository.currentUserId.flatMapLatest { userId ->
                if (userId == null) flowOf(emptyList()) else journalRepository.observeEntries(userId)
            }
            // Ambil harga terakhir untuk saham yang posisinya masih Open (gagal tidak mengganggu layar).
            launch {
                entriesFlow
                    .map { entries -> entries.filter { !it.isClosed }.map { it.stockCode }.toSet() }
                    .distinctUntilChanged()
                    // Harga bersifat tambahan; kegagalan aliran data dilaporkan oleh alur utama di bawah.
                    .catch { }
                    .collect { codes ->
                        openCodes = codes
                        stockRepository.ensurePrices(codes)
                    }
            }

            // Flow dari repository membuat ringkasan ter-update otomatis saat jurnal atau harga berubah.
            combine(
                userRepository.observeCurrentUser(),
                entriesFlow,
                stockRepository.latestPrices
            ) { user, entries, prices ->
                val recent = entries.take(RECENT_ENTRY_COUNT)
                val insights = calculateEmotionInsights(entries)
                DashboardUiState.Success(
                    userName = user?.name.orEmpty(),
                    stats = calculateStats(entries),
                    recentEntries = recent,
                    livePrices = prices.filterKeys { code -> recent.any { it.stockCode == code && !it.isClosed } },
                    emotionInsights = insights,
                    emotionHighlight = emotionHighlight(insights)
                )
            }
                .catch { _uiState.value = DashboardUiState.Error("Gagal memuat ringkasan jurnal.") }
                .collect { _uiState.value = it }
        }
    }

    private companion object {
        const val RECENT_ENTRY_COUNT = 3
    }
}
