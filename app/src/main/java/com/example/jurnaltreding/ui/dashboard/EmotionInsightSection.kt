package com.example.jurnaltreding.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.jurnaltreding.ui.components.previewEntries
import com.example.jurnaltreding.ui.components.profitLossColor
import com.example.jurnaltreding.ui.theme.JurnalTredingTheme
import com.example.jurnaltreding.ui.theme.tradingColors
import com.example.jurnaltreding.util.EmotionInsight
import com.example.jurnaltreding.util.calculateEmotionInsights
import com.example.jurnaltreding.util.emotionHighlight
import com.example.jurnaltreding.util.formatPercent
import com.example.jurnaltreding.util.formatRupiahSigned

/**
 * Hasil trading menurut emosi saat membeli: win rate dan total untung/rugi per emosi dari posisi
 * Closed, plus satu kalimat ringkasan ([highlight]) bila ada pembanding.
 */
@Composable
fun EmotionInsightSection(
    insights: List<EmotionInsight>,
    highlight: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(text = "Insight emosi", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Dari posisi Closed, menurut emosi saat membeli",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (highlight != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = highlight,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                insights.forEach { InsightRow(it) }
            }
        }
    }
}

@Composable
private fun InsightRow(insight: EmotionInsight) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = insight.emotion.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${insight.winCount} dari ${insight.closedCount} untung · ${formatPercent(insight.winRate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatRupiahSigned(insight.totalProfitLoss),
                style = MaterialTheme.typography.titleSmall,
                color = profitLossColor(insight.totalProfitLoss)
            )
        }
        LinearProgressIndicator(
            progress = { insight.winRate.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = if (insight.winRate >= 0.5) MaterialTheme.tradingColors.profit else MaterialTheme.tradingColors.loss,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Preview(showBackground = true, name = "Insight emosi")
@Composable
private fun EmotionInsightPreview() {
    val insights = calculateEmotionInsights(previewEntries())
    JurnalTredingTheme {
        EmotionInsightSection(
            insights = insights,
            highlight = emotionHighlight(insights),
            modifier = Modifier.padding(16.dp)
        )
    }
}
