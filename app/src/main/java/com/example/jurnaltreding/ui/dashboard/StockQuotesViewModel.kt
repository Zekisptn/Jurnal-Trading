package com.example.jurnaltreding.ui.dashboard

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jurnaltreding.data.remote.StockQuote
import com.example.jurnaltreding.data.repository.StockRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface StockQuotesUiState {
    data object Loading : StockQuotesUiState
    data class Error(val message: String) : StockQuotesUiState

    /**
     * [isStale] true jika yang tampil adalah harga lama dari cache (belum atau gagal diperbarui).
     * [isRefreshing] true selama harga terbaru sedang diambil.
     */
    data class Success(
        val quotes: List<StockQuote>,
        val fetchedAtMillis: Long,
        val isStale: Boolean,
        val isRefreshing: Boolean
    ) : StockQuotesUiState
}

@HiltViewModel
class StockQuotesViewModel @Inject constructor(
    private val stockRepository: StockRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<StockQuotesUiState>(StockQuotesUiState.Loading)
    val uiState: StateFlow<StockQuotesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** Tampilkan harga tersimpan lebih dulu, lalu ambil yang terbaru; dipakai juga untuk "Coba lagi". */
    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val cached = stockRepository.cachedQuotes()
            _uiState.value = if (cached != null) {
                StockQuotesUiState.Success(cached.quotes, cached.fetchedAtMillis, isStale = true, isRefreshing = true)
            } else {
                StockQuotesUiState.Loading
            }

            _uiState.value = try {
                val fresh = stockRepository.refreshQuotes()
                StockQuotesUiState.Success(fresh.quotes, fresh.fetchedAtMillis, isStale = false, isRefreshing = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (cached != null) {
                    StockQuotesUiState.Success(cached.quotes, cached.fetchedAtMillis, isStale = true, isRefreshing = false)
                } else {
                    StockQuotesUiState.Error("Gagal memuat harga saham. Periksa koneksi internet.")
                }
            }
        }
    }
}
