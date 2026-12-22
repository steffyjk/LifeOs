package com.steffy.reclaim.feature.v1

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.core.ui.ProgressRing
import com.steffy.reclaim.domain.MentorTone
import com.steffy.reclaim.domain.ThemeMode
import com.steffy.reclaim.reclaim.ReclaimUiState

@Composable
fun MeScreen(
    state: ReclaimUiState,
    remindersEnabled: Boolean,
    hideLockScreenText: Boolean,
    onToggleReminders: (Boolean) -> Unit,
    onToggleHideLockScreen: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onSetTone: (MentorTone) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetCapacity: (minutes: Int, bufferPercent: Int) -> Unit,
    onSimulateAbsence: () -> Unit,
    onEditWeightProfile: () -> Unit,
    onExportJson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rank = state.insights.rank

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Me & Control", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(
                    "100% free & offline-first. Your honesty stays on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "LEVEL ${rank.level}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(rank.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${rank.xp} XP · ${state.insights.totalGp} GP · ${state.meta.daysShownUp}d shown up",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ProgressRing(
                        progress = rank.progressFraction,
                        color = MaterialTheme.colorScheme.secondary,
                        centerText = "${(rank.progressFraction * 100).toInt()}%",
                        size = 64.dp,
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "MENTOR TONE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MentorTone.entries.forEach { tone ->
                            FilterChip(
                                selected = state.meta.mentorTone == tone,
                                onClick = { onSetTone(tone) },
                                label = { Text(tone.label) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "APPEARANCE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.meta.themeMode == mode,
                                onClick = { onSetTheme(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "CAPACITY & BUFFER GUARDRAIL",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Daily budget: ${state.meta.dailyCapacityMin}m (${state.insights.capacity.usableMin}m usable · ${state.insights.capacity.bufferMin}m buffer)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = state.meta.dailyCapacityMin.toFloat(),
                        onValueChange = { onSetCapacity(it.toInt(), state.meta.bufferPercent) },
                        valueRange = 45f..300f,
                    )
                    Text("Protected buffer: ${state.meta.bufferPercent}%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = state.meta.bufferPercent.toFloat(),
                        onValueChange = { onSetCapacity(state.meta.dailyCapacityMin, it.toInt()) },
                        valueRange = 10f..40f,
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "LOCAL REMINDERS (OFFLINE)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Check-Ins", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "8:00 AM · 9:30 PM Mirror · 48h comeback nudge",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = remindersEnabled, onCheckedChange = onToggleReminders)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide text on lock screen", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Shows neutral alert title for privacy",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = hideLockScreenText, onCheckedChange = onToggleHideLockScreen)
                    }
                    OutlinedButton(onClick = onSendTestReminder, modifier = Modifier.fillMaxWidth()) {
                        Text("Send Test Notification")
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEditWeightProfile, modifier = Modifier.fillMaxWidth()) {
                    Text("Edit Personal Weight Profile")
                }
                OutlinedButton(onClick = onSimulateAbsence, modifier = Modifier.fillMaxWidth()) {
                    Text("Test \"Where Have You Been?\" Comeback")
                }
                Button(onClick = onExportJson, modifier = Modifier.fillMaxWidth()) {
                    Text("Export Local JSON Backup")
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
