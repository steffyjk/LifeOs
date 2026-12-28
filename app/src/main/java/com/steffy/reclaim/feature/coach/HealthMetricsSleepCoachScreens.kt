package com.steffy.reclaim.feature.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.coach.HealthCoachUiState
import com.steffy.reclaim.core.ui.MascotExpression
import com.steffy.reclaim.core.ui.PastelCheckCircle
import com.steffy.reclaim.core.ui.PastelSectionHeader
import com.steffy.reclaim.core.ui.ReclaimGlassCard
import com.steffy.reclaim.core.ui.ReclaimGradientButton
import com.steffy.reclaim.core.ui.ReclaimMascotSprite
import com.steffy.reclaim.core.ui.ReclaimPastelProgressBar
import com.steffy.reclaim.core.ui.ReclaimPillChip
import com.steffy.reclaim.core.ui.ReclaimWeightTrendChart
import com.steffy.reclaim.core.ui.WellnessDisclaimerBanner
import com.steffy.reclaim.domain.formatHours
import com.steffy.reclaim.domain.formatLiters
import com.steffy.reclaim.ui.theme.PastelLavenderBg
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPinkBg
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelPurpleStart
import com.steffy.reclaim.ui.theme.PastelSuccessGreen
import com.steffy.reclaim.ui.theme.PastelTileMealBg
import com.steffy.reclaim.ui.theme.PastelWarningBg
import com.steffy.reclaim.ui.theme.PastelWarningBgEnd
import com.steffy.reclaim.ui.theme.PastelWarningInk
import com.steffy.reclaim.weight.WeightInputError
import com.steffy.reclaim.weight.WeightValidation
import java.util.Locale

@Composable
fun CoachHealthScreen(
    state: HealthCoachUiState,
    onAddWater: (Int) -> Unit,
    onToggleMeal: (Int) -> Unit,
    onSaveMealNote: (String) -> Unit,
    onLogWeight: (Double) -> Unit,
    onOpenWeightHistory: () -> Unit,
    onOpenFoodDiary: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onApplyRecalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile ?: return
    val plan = state.plan ?: return
    val log = state.todayLog
    var tab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Meals, 2=Roadmap
    var showWeightDialog by remember { mutableStateOf(false) }
    var showAverage by remember { mutableStateOf(true) }

    val chartWeights = remember(state.weightHistory, profile.currentWeightKg) {
        val hist = state.weightHistory.sortedBy { it.recordedAt }.map { it.weightKg.toFloat() }
        if (hist.isEmpty()) listOf(profile.startingWeightKg.toFloat(), profile.currentWeightKg.toFloat()) else hist
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PastelSectionHeader(
                title = "Health & Weight",
                subtitle = String.format(Locale.US, "Target %.1f kg in %d months · %s", profile.targetWeightKg, profile.durationMonths, plan.expectedWeeklyRangeLabel),
            )
        }

        item { WellnessDisclaimerBanner() }

        state.adaptiveSuggestion?.let { suggestion ->
            item {
                ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Adaptive Recalibration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        Text(suggestion.message, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                        ReclaimPillChip(text = "Approve & Refresh Targets", selected = false, onClick = onApplyRecalibration)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Overview", "Meals", "Roadmap").forEachIndexed { idx, label ->
                    ReclaimPillChip(
                        text = label,
                        selected = tab == idx,
                        onClick = { tab = idx },
                    )
                }
            }
        }

        when (tab) {
            0 -> {
                item {
                    ReclaimGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f kg", profile.currentWeightKg),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = PastelPlumText,
                            )
                            val delta = profile.lostOrGainedKg
                            val sign = if (profile.isWeightLoss && delta >= 0) "↓" else if (!profile.isWeightLoss && delta >= 0) "↑" else "•"
                            Text(
                                text = String.format(Locale.US, "%s %.1f kg since Day 1 (Target %.1f kg)", sign, kotlin.math.abs(delta), profile.targetWeightKg),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = PastelSuccessGreen,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReclaimPillChip(text = "Raw", selected = !showAverage, onClick = { showAverage = false })
                                ReclaimPillChip(text = "7-Day Avg", selected = showAverage, onClick = { showAverage = true })
                            }
                            val avgWeights = remember(state.weightHistory, profile.currentWeightKg, showAverage) {
                                if (!showAverage) {
                                    chartWeights
                                } else {
                                    val samples = state.weightHistory.sortedBy { it.recordedAt }.map {
                                        com.steffy.reclaim.domain.WeightSample(
                                            epochDay = (it.recordedAt / 86_400_000L),
                                            weightKg = it.weightKg,
                                        )
                                    }
                                    val ma = com.steffy.reclaim.domain.AnalyticsEngine.movingAverage(samples).map { it.averageKg.toFloat() }
                                    ma.ifEmpty { chartWeights }
                                }
                            }
                            ReclaimWeightTrendChart(
                                values = avgWeights,
                                targetValue = profile.targetWeightKg.toFloat(),
                                showMovingAverage = showAverage,
                            )
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReclaimGlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                            Text("BMI", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                            Text(String.format(Locale.US, "%.1f", profile.currentBmi), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                            Text(String.format(Locale.US, "Target: %.1f", profile.targetBmi), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFFC2687A))
                        }
                        ReclaimGlassCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(14.dp),
                            onClick = { onAddWater(250) },
                        ) {
                            Text("💧 Water (+250ml)", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                            Text(formatLiters(log.waterMl), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                            Text("of ${formatLiters(profile.dailyWaterMl)}", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                        }
                    }
                }

                item {
                    ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Meals Today (${profile.dietType.label})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                                Text(
                                    "${log.mealsCompletedFor(profile.mealPattern.mealCount)} / ${profile.mealPattern.mealCount}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PastelPurpleEnd,
                                )
                            }
                            ReclaimPillChip(text = "Open Food Diary", selected = false, onClick = onOpenFoodDiary)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                MealCircleChip("🥗", "B", log.breakfastDone) { onToggleMeal(1) }
                                MealCircleChip("🍲", "L", log.lunchDone) { onToggleMeal(2) }
                                if (profile.mealPattern.mealCount >= 3) {
                                    MealCircleChip("🥣", "D", log.dinnerDone) { onToggleMeal(3) }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReclaimGradientButton(
                            text = "Log Today's Weight (kg)",
                            onClick = { showWeightDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = onOpenWeightHistory,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Weight History")
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onOpenFoodDiary, modifier = Modifier.weight(1f)) {
                            Text("Food Diary & Meals")
                        }
                        OutlinedButton(onClick = onOpenAnalytics, modifier = Modifier.weight(1f)) {
                            Text("Weight Insights")
                        }
                    }
                }
            }

            1 -> {
                item {
                    ReclaimGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("DAILY NUTRITION TARGET", style = MaterialTheme.typography.labelMedium, color = PastelPurpleEnd)
                            Text("${profile.dailyCalories} kcal · ${profile.dailyProteinG}g Protein", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = PastelPlumText)
                            Text("${profile.dietType.label} · ${profile.foodEnvironment.label}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PastelMutedText)
                            Text("Best protein picks: ${profile.dietType.proteinExamples}", style = MaterialTheme.typography.bodySmall, color = PastelPlumText)
                        }
                    }
                }

                val mealRows = mealSlotLabels(profile.mealPattern)
                mealRows.forEachIndexed { idx, label ->
                    val slot = idx + 1
                    val done = log.isMealSlotDone(slot)
                    item(key = "meal_tab_$slot") {
                        ReclaimGlassCard(contentPadding = PaddingValues(14.dp), onClick = { onToggleMeal(slot) }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                                    Text("Clean portion · Zero added sugar", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                                }
                                PastelCheckCircle(checked = done)
                            }
                        }
                    }
                }

                item {
                    var notes by remember(log.epochDay, log.mealNotes) { mutableStateOf(log.mealNotes.take(240)) }
                    ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Quick Meal Note", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it.take(240) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("e.g. Dal + 2 rotis + curd, 120g paneer...") },
                                supportingText = { Text("${notes.length}/240") },
                                shape = RoundedCornerShape(14.dp),
                            )
                            OutlinedButton(onClick = { onSaveMealNote(notes.take(240)) }) {
                                Text("Save Note")
                            }
                        }
                    }
                }
            }

            else -> {
                val weekOnPlate = state.weekLogs.count { it.isOnPlateDay(profile) }
                val weekSteps = state.weekLogs.sumOf { it.stepsCount }
                item {
                    ReclaimGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("WEEKLY CONSISTENCY", style = MaterialTheme.typography.labelMedium, color = PastelPurpleEnd)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$weekOnPlate / ${profile.weeklyOnPlateDays} On-Plate Days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = PastelPlumText)
                                Text("%,d steps".format(Locale.US, weekSteps), style = MaterialTheme.typography.labelLarge, color = PastelSuccessGreen)
                            }
                            ReclaimPastelProgressBar(progress = (weekOnPlate.toFloat() / profile.weeklyOnPlateDays.coerceAtLeast(1)))
                        }
                    }
                }

                items(plan.monthlyRoadmap, key = { it.monthNumber }) { m ->
                    val reached = if (profile.isWeightLoss) profile.currentWeightKg <= m.targetWeightKg else profile.currentWeightKg >= m.targetWeightKg
                    ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Month ${m.monthNumber} · Target ${m.targetWeightKg} kg", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                                Text("${m.focusTitle} — ${m.focusDetail}", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                            }
                            PastelCheckCircle(checked = reached)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showWeightDialog) {
        var input by remember { mutableStateOf(String.format(Locale.US, "%.1f", profile.currentWeightKg)) }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Log Today's Weight") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        error = null
                    },
                    label = { Text("Weight (kg)") },
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
            confirmButton = {
                Button(onClick = {
                    when (val parsed = WeightValidation.parseKilograms(input)) {
                        is WeightValidation.Result.Invalid -> {
                            error = when (parsed.error) {
                                WeightInputError.InvalidNumber -> "Enter a number in kg."
                                WeightInputError.TooPrecise -> "Use at most 1 decimal place (e.g. 72.5)."
                                WeightInputError.OutsideSupportedRange -> "Enter a valid weight between 30 and 300 kg."
                            }
                        }
                        is WeightValidation.Result.Valid -> {
                            if (parsed.weightKg !in 30.0..300.0) {
                                error = "Enter a valid weight between 30 and 300 kg."
                            } else {
                                onLogWeight(parsed.weightKg)
                                showWeightDialog = false
                            }
                        }
                    }
                }) { Text("Save Weight") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MealCircleChip(
    emoji: String,
    label: String,
    done: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(role = Role.Checkbox, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (done) PastelTileMealBg else Color.White.copy(alpha = 0.72f))
                .border(2.dp, if (done) PastelPurpleEnd else Color(0xFFD9C8F0), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(emoji, style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = if (done) "$label ✓" else label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (done) PastelPurpleEnd else PastelMutedText,
        )
    }
}

@Composable
fun CoachSleepAndCheckInScreen(
    state: HealthCoachUiState,
    onLogSleep: (Double) -> Unit,
    onSubmitCheckIn: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile ?: return
    val log = state.todayLog
    var mood by remember(log.epochDay, log.moodScore) { mutableIntStateOf(log.moodScore.coerceIn(1, 5)) }
    var note by remember(log.epochDay, log.nightNote) { mutableStateOf(log.nightNote.take(280)) }

    val weekDays = remember(state.todayEpochDay, state.weekLogs) {
        val byDay = state.weekLogs.associateBy { it.epochDay }
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        (6 downTo 0).map { off ->
            val d = state.todayEpochDay - off
            val idx = (((d + 3L) % 7L) + 7L).toInt() % 7
            labels[idx] to (byDay[d]?.sleepHours ?: 0.0)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PastelSectionHeader(
                title = "Sleep & Night Check-In",
                subtitle = "Target ${formatHours(profile.dailySleepHours)} before ${profile.sleepTime} · Submit day to lock score",
            )
        }

        // Glowing Sleep Orb
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .shadow(18.dp, CircleShape, ambientColor = PastelPurpleEnd.copy(alpha = 0.35f))
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFBD9CFA), Color(0xFF7D4BE8), Color(0xFF5B32BA)),
                            ),
                        )
                        .border(5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌙", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (log.sleepHours > 0) formatHours(log.sleepHours) else "--",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                        Text("Logged Sleep", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
                    }
                }

                // Quick sleep buttons
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(6.0, 7.0, 7.5, 8.0, 8.5).forEach { hrs ->
                        ReclaimPillChip(
                            text = formatHours(hrs),
                            selected = kotlin.math.abs(log.sleepHours - hrs) < 0.05,
                            onClick = { onLogSleep(hrs) },
                        )
                    }
                }
            }
        }

        // 7-day Sleep Bars + Sleepy Peek Card
        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("7-DAY SLEEP", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        weekDays.forEach { (lbl, hrs) ->
                            val barH = ((hrs / 9.0).coerceIn(0.08, 1.0) * 60.0).dp
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 14.dp, height = barH)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.verticalGradient(listOf(PastelPurpleStart, Color(0xFFE2CEFA)))),
                                )
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = PastelMutedText)
                            }
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                ReclaimGlassCard(
                    modifier = Modifier.padding(top = 26.dp),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sleep Quality", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(PastelWarningBg, PastelWarningBgEnd)))
                                .padding(10.dp),
                        ) {
                            Text(
                                text = if (log.sleepHours >= profile.dailySleepHours) "🏆 Target met — recovery protects hunger hormones!" else "Aim for 7.5h+ to avoid next-day sugar cravings.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = PastelWarningInk,
                            )
                        }
                    }
                }
                ReclaimMascotSprite(
                    expression = MascotExpression.SLEEPY,
                    size = 76.dp,
                    peekTopCrop = true,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp),
                )
            }
        }

        // Night Check-In (Submit Day)
        item {
            val faces = listOf(1 to "😞", 2 to "😕", 3 to "😐", 4 to "😊", 5 to "😍")
            val moodBgs = listOf(Color(0xFFA9C4EE), Color(0xFFFAD89B), Color(0xFFBCE0C1), Color(0xFFFCD28D), Color(0xFFF7B4C4))
            ReclaimGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Night Check-In (Submit Day)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = PastelPlumText)
                        Text("${log.completionPercent(profile)}% Plate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = PastelPurpleEnd)
                    }

                    Text("How did today's plate feel?", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        faces.forEachIndexed { i, (score, emoji) ->
                            val selected = mood == score
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(moodBgs[i].copy(alpha = if (selected) 1f else 0.55f))
                                    .border(if (selected) 3.dp else 0.dp, Color.White, CircleShape)
                                    .clickable(role = Role.RadioButton) { mood = score },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(280) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Optional 1-line note about today...") },
                        supportingText = { Text("${note.length}/280") },
                        shape = RoundedCornerShape(14.dp),
                    )

                    ReclaimGradientButton(
                        text = if (log.submittedAt != null) "Update Today's Check-In ✓" else "Submit Day & Lock Score",
                        onClick = { onSubmitCheckIn(mood, note.take(280)) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun MentorCoachChatScreen(
    state: HealthCoachUiState,
    remindersEnabled: Boolean,
    hideLockScreenText: Boolean,
    onAskCoach: (String) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onToggleHideLockScreen: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onEditProfile: () -> Unit,
    onExportJson: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenFoodDiary: () -> Unit,
    onOpenPrivacyBackup: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile ?: return
    var query by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PastelSectionHeader(
                title = "Mentor Coach",
                subtitle = "${profile.coachStyle.label} · 100% offline & free",
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                PastelLavenderBg.copy(alpha = 0.92f),
                                PastelPinkBg.copy(alpha = 0.94f),
                            ),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(24.dp))
                    .padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Hey ${profile.name}! ✨", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = PastelPlumText)
                            Text(
                                "Want me to plan today's remaining steps, meals & water for your ${profile.targetWeightKg} kg goal?",
                                style = MaterialTheme.typography.bodySmall,
                                color = PastelPlumText,
                            )
                        }
                        ReclaimMascotSprite(expression = MascotExpression.COACH, size = 78.dp, tiltDegrees = 5f)
                    }

                    listOf(
                        "Plan my day",
                        "Analyze my week & pace",
                        "I slipped — reset me today",
                    ).forEach { prompt ->
                        ReclaimGlassCard(
                            strong = true,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            onClick = { onAskCoach(prompt) },
                        ) {
                            Text(prompt, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PastelPlumText)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.actionChips.forEach { chip ->
                    ReclaimPillChip(
                        text = chip.label,
                        selected = false,
                        onClick = { onAskCoach(chip.query) },
                    )
                }
            }
        }

        items(state.coachMessages, key = { it.id }) { msg ->
            ReclaimGlassCard(
                strong = msg.fromCoach,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (msg.fromCoach) "Mentor Coach" else "You",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (msg.fromCoach) PastelPurpleEnd else PastelMutedText,
                )
                Spacer(Modifier.height(2.dp))
                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = PastelPlumText)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask coach anything...") },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                )
                Button(
                    onClick = {
                        onAskCoach(query)
                        query = ""
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text("➤", fontWeight = FontWeight.Black)
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PLAN & PREFERENCES", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Reminders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PastelPlumText)
                            Text(formatReminderTimesLabel(profile.wakeTime, profile.sleepTime), style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                        }
                        Switch(checked = remindersEnabled, onCheckedChange = onToggleReminders)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Text on Lock Screen", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PastelPlumText)
                            Text("Shows only a private nudge until you unlock.", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                        }
                        Switch(checked = hideLockScreenText, onCheckedChange = onToggleHideLockScreen)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEditProfile, modifier = Modifier.weight(1f)) {
                            Text("Edit Profile & Goal")
                        }
                        OutlinedButton(onClick = onSendTestReminder, modifier = Modifier.weight(1f)) {
                            Text("Test Reminder")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenWorkouts, modifier = Modifier.weight(1f)) {
                            Text("Workouts")
                        }
                        OutlinedButton(onClick = onOpenFoodDiary, modifier = Modifier.weight(1f)) {
                            Text("Food Diary")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenAnalytics, modifier = Modifier.weight(1f)) {
                            Text("Insights")
                        }
                        OutlinedButton(onClick = onOpenPrivacyBackup, modifier = Modifier.weight(1f)) {
                            Text("Privacy & Backup")
                        }
                    }
                    OutlinedButton(onClick = onClearChat, modifier = Modifier.fillMaxWidth()) {
                        Text("Clear Coach Chat History")
                    }
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.fillMaxWidth()) {
                        Text("Export Local Backup JSON")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        item { WellnessDisclaimerBanner() }
    }
}

private fun formatReminderTimesLabel(wakeTime: String, sleepTime: String): String {
    val wake = com.steffy.reclaim.domain.TimeFormat.parseHhMm(wakeTime)
        ?: com.steffy.reclaim.domain.TimeFormat.DEFAULT_WAKE_MINUTES
    val sleep = com.steffy.reclaim.domain.TimeFormat.parseHhMm(sleepTime)
        ?: com.steffy.reclaim.domain.TimeFormat.DEFAULT_SLEEP_MINUTES
    val morning = com.steffy.reclaim.domain.TimeFormat.formatHhMm(wake + 30)
    val evening = com.steffy.reclaim.domain.TimeFormat.formatHhMm(sleep - 60)
    return "Morning $morning · Evening $evening (from wake $wakeTime & bed $sleepTime)"
}
