package com.steffy.reclaim.feature.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.core.ui.PastelSectionHeader
import com.steffy.reclaim.core.ui.ReclaimGlassCard
import com.steffy.reclaim.core.ui.ReclaimPillChip
import com.steffy.reclaim.core.ui.ReclaimWeightTrendChart
import com.steffy.reclaim.core.ui.WellnessDisclaimerBanner
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelSuccessGreen
import com.steffy.reclaim.ui.theme.PastelWarningInk
import java.util.Locale

@Composable
fun AnalyticsInsightsScreen(
    state: AnalyticsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = state.report
    var showAverage by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PastelSectionHeader(
                    title = "Weight Insights",
                    subtitle = "7-day moving average & gentle correlations — 100% offline",
                )
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }

        item { WellnessDisclaimerBanner() }

        if (report.paceAlert != null) {
            item {
                ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text("Gentle Heads-Up", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelWarningInk)
                    Spacer(Modifier.height(4.dp))
                    Text(report.paceAlert, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                }
            }
        }

        item {
            ReclaimGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("WEIGHT TREND", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                            Text(
                                report.latestAverageKg?.let { String.format(Locale.US, "7-day avg %.1f kg", it) } ?: "Log weight to see trend",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = PastelPlumText,
                            )
                        }
                        Text(
                            String.format(Locale.US, "%+.2f kg/wk", report.weeklyPaceKg),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (report.weeklyPaceKg < -1.25) PastelWarningInk else PastelSuccessGreen,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReclaimPillChip(text = "7-Day Avg", selected = showAverage, onClick = { showAverage = true })
                        ReclaimPillChip(text = "Raw", selected = !showAverage, onClick = { showAverage = false })
                    }
                    val values = if (showAverage) {
                        report.movingAverage.map { it.averageKg.toFloat() }
                    } else {
                        report.movingAverage.map { it.rawKg.toFloat() }
                    }
                    if (values.size < 2) {
                        Text("Log at least two weights to see your trend.", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    } else {
                        ReclaimWeightTrendChart(values = values, showMovingAverage = false)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReclaimGlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                    Text("On-Plate", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                    Text("${report.onPlateDays}/7", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                }
                ReclaimGlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                    Text("Avg Sleep", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                    Text(String.format(Locale.US, "%.1fh", report.avgSleepHours), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                }
                ReclaimGlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                    Text("Avg Steps", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                    Text("%,d".format(Locale.US, report.avgSteps), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Patterns", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Text(report.sleepAdherence.title, style = MaterialTheme.typography.labelMedium, color = PastelPurpleEnd, fontWeight = FontWeight.Bold)
                    Text(report.sleepAdherence.detail, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    Spacer(Modifier.height(4.dp))
                    Text(report.stepAdherence.title, style = MaterialTheme.typography.labelMedium, color = PastelPurpleEnd, fontWeight = FontWeight.Bold)
                    Text(report.stepAdherence.detail, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Monthly Digest", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Text(report.monthlyDigest, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                }
            }
        }

        if (state.streaks.any { it.achieved }) {
            item {
                ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Resilient 6/7 Streaks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        state.streaks.take(6).forEach { streak ->
                            Text(
                                "Week of day ${streak.weekStartEpochDay}: ${streak.onPlateDays}/${streak.targetDays} on-plate" +
                                    if (streak.achieved) " ✓" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (streak.achieved) PastelSuccessGreen else PastelMutedText,
                            )
                        }
                    }
                }
            }
        }

        if (state.reviews.isNotEmpty()) {
            item {
                Text("Saved Weekly Reviews", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
            }
            items(state.reviews.take(6), key = { it.weekStartEpochDay }) { review ->
                ReclaimGlassCard(contentPadding = PaddingValues(12.dp)) {
                    Text(
                        String.format(
                            Locale.US,
                            "Avg %.1f kg · %+.2f kg/wk · %d/7 on-plate",
                            review.avgWeightKg,
                            review.weeklyPaceKg,
                            review.onPlateDays,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = PastelPlumText,
                    )
                    Text(review.notes, style = MaterialTheme.typography.labelSmall, color = PastelMutedText)
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
