package com.steffy.reclaim.feature.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.core.ui.PastelSectionHeader
import com.steffy.reclaim.core.ui.ReclaimGlassCard
import com.steffy.reclaim.core.ui.ReclaimGradientButton
import com.steffy.reclaim.core.ui.ReclaimPastelProgressBar
import com.steffy.reclaim.core.ui.ReclaimPillChip
import com.steffy.reclaim.core.ui.WellnessDisclaimerBanner
import com.steffy.reclaim.domain.WorkoutCategory
import com.steffy.reclaim.domain.WorkoutEngine
import com.steffy.reclaim.domain.WorkoutTemplate
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelSuccessGreen
import com.steffy.reclaim.ui.theme.PastelWarningBg
import com.steffy.reclaim.ui.theme.PastelWarningBgEnd
import com.steffy.reclaim.ui.theme.PastelWarningInk
import kotlinx.coroutines.delay

@Composable
fun WorkoutLibraryScreen(
    state: WorkoutUiState,
    onBack: () -> Unit,
    onSelectCategory: (WorkoutCategory?) -> Unit,
    onSelectTemplate: (WorkoutTemplate) -> Unit,
    onStartTemplate: (WorkoutTemplate) -> Unit,
    onAddCustom: (name: String, category: WorkoutCategory, durationMin: Int, focus: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<WorkoutTemplate?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PastelSectionHeader(
                    title = "Joint-Safe Workouts",
                    subtitle = "Gentle fat-loss movement curated for your joints",
                )
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }

        item { WellnessDisclaimerBanner(text = WorkoutEngine.SAFETY_DISCLAIMER) }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PastelWarningBg)
                    .border(1.dp, PastelWarningBgEnd, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text(
                    text = "⚠️ ${WorkoutEngine.PAIN_STOP_GUIDANCE}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = PastelWarningInk,
                )
            }
        }

        if (state.progressionSuggestion.isNotEmpty()) {
            item {
                ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text("This Week", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Spacer(Modifier.height(4.dp))
                    Text(state.progressionSuggestion, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReclaimPillChip(text = "All", selected = state.selectedCategory == null, onClick = { onSelectCategory(null) })
                WorkoutCategory.entries.forEach { cat ->
                    ReclaimPillChip(
                        text = cat.label,
                        selected = state.selectedCategory == cat,
                        onClick = { onSelectCategory(if (state.selectedCategory == cat) null else cat) },
                    )
                }
            }
        }

        item {
            OutlinedButton(onClick = { showCustomDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Text("+ Add Custom Routine")
            }
        }

        if (state.filtered.isEmpty()) {
            item {
                ReclaimGlassCard {
                    Text("No routines match this filter yet.", color = PastelMutedText)
                }
            }
        }

        items(state.filtered, key = { it.id }) { template ->
            val doneToday = state.todayLogs.any { it.templateId == template.id && it.completed }
            ReclaimGlassCard(
                contentPadding = PaddingValues(14.dp),
                onClick = { selected = template; onSelectTemplate(template) },
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(template.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        Text(
                            "${template.category.label} · ${template.durationMin} min · ${template.intensity.label} · ~${template.caloriesApprox} kcal",
                            style = MaterialTheme.typography.bodySmall,
                            color = PastelMutedText,
                        )
                        if (template.jointSafe) {
                            Text("Knee / back friendly", style = MaterialTheme.typography.labelSmall, color = PastelSuccessGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (doneToday) {
                        Text("Done ✓", style = MaterialTheme.typography.labelMedium, color = PastelSuccessGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    selected?.let { template ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(template.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(template.description, style = MaterialTheme.typography.bodySmall)
                    Text("Focus: ${template.focus}", style = MaterialTheme.typography.bodySmall)
                    WorkoutEngine.segments(template).forEach { seg ->
                        Text("• $seg", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(WorkoutEngine.PAIN_STOP_GUIDANCE, style = MaterialTheme.typography.labelSmall, color = PastelWarningInk)
                }
            },
            confirmButton = {
                Button(onClick = {
                    selected = null
                    onStartTemplate(template)
                }) { Text("Start Session") }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Close") } },
        )
    }

    if (showCustomDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(WorkoutCategory.WALKING) }
        var minutes by remember { mutableStateOf("20") }
        var focus by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Add Custom Routine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text("Routine name") }, singleLine = true)
                    OutlinedTextField(value = focus, onValueChange = { focus = it.take(80) }, label = { Text("Focus") }, singleLine = true)
                    OutlinedTextField(value = minutes, onValueChange = { minutes = it.filter { ch -> ch.isDigit() }.take(3) }, label = { Text("Minutes (5-120)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkoutCategory.entries.take(3).forEach { cat ->
                            ReclaimPillChip(text = cat.label, selected = category == cat, onClick = { category = cat })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mins = minutes.toIntOrNull() ?: 20
                    if (name.isNotBlank()) {
                        onAddCustom(name, category, mins, focus)
                        showCustomDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun WorkoutSessionScreen(
    template: WorkoutTemplate,
    state: WorkoutUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onSwap: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.isSessionActive) {
        while (state.isSessionActive) {
            nowMillis = System.currentTimeMillis()
            delay(500L)
        }
    }
    val elapsedSec = if (state.isSessionActive) {
        ((nowMillis - state.sessionStartedAt).coerceAtLeast(0L) / 1000L).toInt()
    } else {
        0
    }
    val progress = WorkoutEngine.sessionProgress(template, elapsedSec)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PastelSectionHeader(title = template.name, subtitle = "${template.category.label} · ${template.durationMin} min")
                OutlinedButton(onClick = onBack) { Text("Exit") }
            }
        }

        item { WellnessDisclaimerBanner(text = WorkoutEngine.SAFETY_DISCLAIMER) }

        item {
            ReclaimGlassCard(strong = true, contentPadding = PaddingValues(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (state.isSessionActive) progress.remainingLabel else "${template.durationMin}:00", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = PastelPurpleEnd)
                    Text(if (state.isSessionActive) "remaining" else "ready when you are", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    ReclaimPastelProgressBar(progress = progress.progressFraction)
                    if (progress.isFinished) {
                        Text("Session complete — tap Finish to save.", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PastelSuccessGreen)
                    }
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Routine Segments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    WorkoutEngine.segments(template).forEach { seg ->
                        Text("• $seg", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PastelWarningBg)
                    .padding(12.dp),
            ) {
                Text("⚠️ ${WorkoutEngine.PAIN_STOP_GUIDANCE}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PastelWarningInk)
            }
        }

        item {
            if (!state.isSessionActive) {
                ReclaimGradientButton(text = "Start Session", onClick = onStart)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReclaimGradientButton(text = "Finish & Save Session", onClick = { onComplete(); onBack() })
                    OutlinedButton(onClick = onSwap, modifier = Modifier.fillMaxWidth()) {
                        Text(if (state.swapped) "Swapped once — try another swap" else "Swap Exercise")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun WorkoutTintDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(50)).background(color))
}
