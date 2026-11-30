package com.example.jurnaltreding.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.jurnaltreding.data.remote.StockQuote
import com.example.jurnaltreding.ui.components.profitLossColor
import com.example.jurnaltreding.ui.theme.JurnalTredingTheme
import com.example.jurnaltreding.util.formatPercentSigned
import com.example.jurnaltreding.util.formatRupiah
import com.example.jurnaltreding.util.formatTime

/** Daftar harga saham terkini beserta state loading dan error; aman ditaruh di dalam kolom yang bisa di-scroll. */
@Composable
fun StockPricesSection(
    state: StockQuotesUiState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(text = "Harga saham", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = captionFor(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val busy = state is StockQuotesUiState.Loading ||
                (state is StockQuotesUiState.Success && state.isRefreshing)
            IconButton(onClick = onRefresh, enabled = !busy) {
                Icon(Icons.Filled.Refresh, contentDescription = "Perbarui harga saham")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            when (state) {
                StockQuotesUiState.Loading -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Memuat harga saham...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is StockQuotesUiState.Error -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(onClick = onRefresh) { Text("Coba lagi") }
                }

                is StockQuotesUiState.Success -> Column(Modifier.padding(vertical = 4.dp)) {
                    state.quotes.forEachIndexed { index, quote ->
                        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        QuoteRow(quote)
                    }
                }
            }
        }
    }
}

private fun captionFor(state: StockQuotesUiState): String = when (state) {
    StockQuotesUiState.Loading -> "Memuat..."
    is StockQuotesUiState.Error -> "Tidak tersedia"
    is StockQuotesUiState.Success -> when {
        state.isRefreshing -> "Memperbarui..."
        state.isStale -> "Gagal memperbarui · data ${formatTime(state.fetchedAtMillis)}"
        else -> "Bisa tertunda ±15 menit · ${formatTime(state.fetchedAtMillis)}"
    }
}

@Composable
private fun QuoteRow(quote: StockQuote) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = quote.code,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(text = formatRupiah(quote.price), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = formatPercentSigned(quote.changeFraction),
            modifier = Modifier.width(72.dp),
            style = MaterialTheme.typography.labelLarge,
            color = profitLossColor(quote.change),
            textAlign = TextAlign.End
        )
    }
}

internal fun previewQuotes() = listOf(
    StockQuote("BBCA", 6_000, 5_965),
    StockQuote("BBRI", 3_070, 3_100),
    StockQuote("TLKM", 2_090, 2_040),
    StockQuote("GOTO", 62, 62)
)

@Preview(showBackground = true, name = "Harga saham")
@Composable
private fun StockPricesPreview() {
    JurnalTredingTheme {
        StockPricesSection(
            state = StockQuotesUiState.Success(previewQuotes(), System.currentTimeMillis(), isStale = false, isRefreshing = false),
            onRefresh = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, name = "Harga saham error")
@Composable
private fun StockPricesErrorPreview() {
    JurnalTredingTheme {
        StockPricesSection(
            state = StockQuotesUiState.Error("Gagal memuat harga saham. Periksa koneksi internet."),
            onRefresh = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
