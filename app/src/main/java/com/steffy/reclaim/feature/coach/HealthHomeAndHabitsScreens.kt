package com.steffy.reclaim.feature.coach

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.DailyHealthLog
import com.steffy.reclaim.domain.HealthCoachProfile
import com.steffy.reclaim.domain.MealPattern
import com.steffy.reclaim.domain.PlateCheckAction
import com.steffy.reclaim.domain.formatHours
import com.steffy.reclaim.domain.formatLiters
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelPurpleStart
import com.steffy.reclaim.ui.theme.PastelSuccessGreen
import com.steffy.reclaim.ui.theme.PastelTileMealBg
import com.steffy.reclaim.ui.theme.PastelTileSleepBg
import com.steffy.reclaim.ui.theme.PastelTileStepsBg
import com.steffy.reclaim.ui.theme.PastelTileWaterBg
import java.util.Calendar
import java.util.Locale

@Composable
fun CoachHomeScreen(
    state: HealthCoachUiState,
    onAddSteps: (Int) -> Unit,
    onAddWater: (Int) -> Unit,
    onToggleMeal: (Int) -> Unit,
    onToggleWorkout: () -> Unit,
    onToggleCutout: (CutoutRule) -> Unit,
    onOpenHabits: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenSleepAndCheckIn: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenFoodDiary: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onApplyRecalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile ?: return
    val log = state.todayLog
    val mealCount = profile.mealPattern.mealCount
    val done = log.doneCount(profile)
    val total = log.totalCount(profile)
    val fraction = log.completionFraction(profile)
    val percent = log.completionPercent(profile)
    val weekOnPlate = state.weekLogs.count { it.isOnPlateDay(profile) }
    val greeting = timeGreeting(profile.name)
    val nextMealSlot = log.nextIncompleteMealSlot(mealCount)
    val nextFocusItem = log.plateChecks(profile).firstOrNull { !it.done }
    val nextFocus = nextFocusItem?.label ?: "All daily items complete! Submit tonight."

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top header + week badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PastelPurpleStart.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = profile.name.take(1).uppercase(Locale.US),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = PastelPurpleEnd,
                        )
                    }
                    ReclaimPillChip(
                        text = "Week · $weekOnPlate/${profile.weeklyOnPlateDays} On-Plate",
                        selected = false,
                        onClick = onOpenHealth,
                    )
                }
                ReclaimPillChip(
                    text = if (log.submittedAt != null) "Submitted ✓" else "Night Check-In",
                    selected = log.submittedAt != null,
                    onClick = onOpenSleepAndCheckIn,
                )
            }
        }

        // Greeting + Peeking Companion over Daily Progress
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 92.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = PastelPlumText,
                        )
                        Text(
                            text = if (done >= total) "Daily plate complete! Lock it tonight." else "${total - done} item(s) left on your plate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PastelMutedText,
                        )
                    }
                }
                ReclaimMascotSprite(
                    expression = if (done >= total) MascotExpression.PROUD else MascotExpression.HAPPY,
                    size = 92.dp,
                    peekTopCrop = true,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }

            ReclaimGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("⭐", style = MaterialTheme.typography.headlineSmall)
                            Column {
                                Text("Daily Progress", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PastelMutedText)
                                Text("$done / $total", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = PastelPlumText)
                            }
                        }
                        Text("$percent%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = PastelPurpleEnd)
                    }
                    ReclaimPastelProgressBar(progress = fraction)
                }
            }
        }

        // 4 Live Quick-Tap Tiles
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiveQuickTile(
                    icon = "👟",
                    iconBg = PastelTileStepsBg,
                    value = formatSteps(log.stepsCount),
                    tag = "+1k steps",
                    modifier = Modifier.weight(1f),
                    onClick = { onAddSteps(1000) },
                )
                LiveQuickTile(
                    icon = "🌙",
                    iconBg = PastelTileSleepBg,
                    value = if (log.sleepHours > 0) formatHours(log.sleepHours) else "--",
                    tag = "Log sleep",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSleepAndCheckIn,
                )
                LiveQuickTile(
                    icon = "💧",
                    iconBg = PastelTileWaterBg,
                    value = formatLiters(log.waterMl),
                    tag = "+250ml",
                    modifier = Modifier.weight(1f),
                    onClick = { onAddWater(250) },
                )
                LiveQuickTile(
                    icon = "🥗",
                    iconBg = PastelTileMealBg,
                    value = "${log.mealsCompletedFor(mealCount)}/$mealCount",
                    tag = "+Meal",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val slot = nextMealSlot
                        if (slot != null) onToggleMeal(slot) else onOpenHealth()
                    },
                )
            }
        }

        // 48h Comeback Reset Banner (PDR-004: no catch-up deficit)
        if (state.comeback.needsComeback) {
            item {
                ReclaimGlassCard(strong = true, contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "💜 ${state.comeback.headline}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = PastelPlumText,
                        )
                        Text(
                            "You were away ${state.comeback.daysAway} days. ${state.comeback.anchorStep}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PastelMutedText,
                        )
                    }
                }
            }
        }

        // Adaptive recalibration suggestion (user-approved, never lowers calories after missed days)
        state.adaptiveSuggestion?.let { suggestion ->
            item {
                ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Refresh Your Target", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        Text(suggestion.message, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                        ReclaimPillChip(text = "Apply Recalibration", selected = false, onClick = onApplyRecalibration)
                    }
                }
            }
        }

        // Today's Focus Card
        item {
            ReclaimGlassCard(
                contentPadding = PaddingValues(14.dp),
                onClick = {
                    val item = nextFocusItem
                    if (item == null) {
                        onOpenHabits()
                    } else {
                        when (item.action) {
                            PlateCheckAction.WATER -> onAddWater(250)
                            PlateCheckAction.STEPS -> onAddSteps(1000)
                            PlateCheckAction.MEALS -> {
                                val slot = log.nextIncompleteMealSlot(mealCount)
                                if (slot != null) onToggleMeal(slot) else onOpenHealth()
                            }
                            PlateCheckAction.WORKOUT -> onToggleWorkout()
                            PlateCheckAction.SLEEP -> onOpenSleepAndCheckIn()
                            PlateCheckAction.SUGAR_FREE -> onToggleCutout(CutoutRule.ZERO_SUGAR)
                            PlateCheckAction.NO_JUNK -> onToggleCutout(CutoutRule.NO_JUNK)
                            PlateCheckAction.NO_LATE_EATING -> onToggleCutout(CutoutRule.NO_LATE_EATING)
                            PlateCheckAction.HIGH_PROTEIN -> onToggleCutout(CutoutRule.HIGH_PROTEIN)
                        }
                    }
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Today's Focus", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        Text(nextFocus, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    }
                    PastelCheckCircle(checked = done >= total)
                }
            }
        }

        // Goal Target Progress Summary
        item {
            val pct = (profile.progressFraction * 100f).toInt()
            ReclaimGlassCard(
                contentPadding = PaddingValues(14.dp),
                onClick = onOpenHealth,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                String.format(Locale.US, "Target: %.1f kg → %.1f kg", profile.startingWeightKg, profile.targetWeightKg),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = PastelPlumText,
                            )
                            Text(
                                String.format(Locale.US, "Now %.1f kg · %.1f kg left · %d mo plan", profile.currentWeightKg, profile.remainingKg, profile.durationMonths),
                                style = MaterialTheme.typography.bodySmall,
                                color = PastelSuccessGreen,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text("$pct%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = PastelPurpleEnd)
                    }
                    ReclaimPastelProgressBar(progress = profile.progressFraction, height = 7.dp)
                }
            }
        }

        // Quick Access: Workouts, Food Diary, Insights, Streaks
        item {
            ReclaimGlassCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Quick Access", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        Text(
                            "${state.streakWeeks} week streak",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PastelSuccessGreen,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReclaimPillChip(text = "Workouts", selected = false, onClick = onOpenWorkouts)
                        ReclaimPillChip(text = "Food Diary", selected = false, onClick = onOpenFoodDiary)
                        ReclaimPillChip(text = "Insights", selected = false, onClick = onOpenAnalytics)
                    }
                }
            }
        }

        // Direct Mentor Prompt Banner
        item {
            ReclaimGradientButton(
                text = "Ask Mentor Coach · Plan Remaining Plate",
                onClick = onOpenCoach,
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun LiveQuickTile(
    icon: String,
    iconBg: Color,
    value: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ReclaimGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(icon, style = MaterialTheme.typography.titleMedium)
            }
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = PastelPlumText)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PastelPurpleEnd.copy(alpha = 0.11f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(tag, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = PastelPurpleEnd)
            }
        }
    }
}

@Composable
fun CoachHabitsScreen(
    state: HealthCoachUiState,
    onAddWater: (Int) -> Unit,
    onAddSteps: (Int) -> Unit,
    onSetSteps: (Int) -> Unit,
    onToggleMeal: (Int) -> Unit,
    onToggleWorkout: () -> Unit,
    onToggleCutout: (CutoutRule) -> Unit,
    onOpenSleep: () -> Unit,
    onOpenWorkouts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile ?: return
    val log = state.todayLog
    var filter by remember { mutableStateOf("All") }
    var showStepDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PastelSectionHeader(
                title = "Daily Plate",
                subtitle = "${log.doneCount(profile)}/${log.totalCount(profile)} complete · Tap any item to log live",
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All", "Meals", "Walk", "Sleep").forEach { tab ->
                    ReclaimPillChip(
                        text = tab,
                        selected = filter == tab,
                        onClick = { filter = tab },
                    )
                }
            }
        }

        if (filter == "All" || filter == "Meals") {
            item {
                HabitActionCard(
                    icon = "💧",
                    iconBg = PastelTileWaterBg,
                    title = "Drink ${formatLiters(profile.dailyWaterMl)} Water",
                    subtitle = "${formatLiters(log.waterMl)} / ${formatLiters(profile.dailyWaterMl)} logged",
                    checked = log.waterMl >= profile.dailyWaterMl,
                    onClick = { onAddWater(250) },
                    trailingAction = "+500ml",
                    onTrailingClick = { onAddWater(500) },
                    trailingAction2 = "-250ml",
                    onTrailingClick2 = { onAddWater(-250) },
                )
            }
        }

        if (filter == "All" || filter == "Walk") {
            item {
                HabitActionCard(
                    icon = "👟",
                    iconBg = PastelTileStepsBg,
                    title = "Walk ${profile.dailyStepsTarget} Steps",
                    subtitle = "${log.stepsCount} / ${profile.dailyStepsTarget} steps today",
                    checked = log.stepsCount >= profile.dailyStepsTarget,
                    onClick = { onAddSteps(1000) },
                    trailingAction = "Set",
                    onTrailingClick = { showStepDialog = true },
                    trailingAction2 = "-1k",
                    onTrailingClick2 = { onAddSteps(-1000) },
                )
            }
            item {
                HabitActionCard(
                    icon = "🏃",
                    iconBg = Color(0xFFE5F4E6),
                    title = "Daily Cardio / Movement",
                    subtitle = if (profile.jointFilter == com.steffy.reclaim.domain.JointFilter.LOW_IMPACT) {
                        "Low-impact: flat walk, cycling or mobility (stop if pain)"
                    } else {
                        "30m brisk walk or joint-safe session (stop if pain)"
                    },
                    checked = log.workoutDone,
                    onClick = onToggleWorkout,
                )
            }
            item {
                HabitActionCard(
                    icon = "🏋️",
                    iconBg = PastelTileStepsBg,
                    title = "Open Joint-Safe Workouts",
                    subtitle = "Follow a guided routine with timer & pain-stop guidance",
                    checked = false,
                    onClick = onOpenWorkouts,
                )
            }
        }

        if (filter == "All" || filter == "Meals") {
            val mealLabels = mealSlotLabels(profile.mealPattern)
            mealLabels.forEachIndexed { idx, label ->
                val slot = idx + 1
                val done = when (slot) {
                    1 -> log.breakfastDone
                    2 -> log.lunchDone
                    else -> log.dinnerDone
                }
                item(key = "meal_$slot") {
                    HabitActionCard(
                        icon = "🥗",
                        iconBg = PastelTileMealBg,
                        title = label,
                        subtitle = "${profile.dietType.label} · ${profile.dailyProteinG}g daily protein target",
                        checked = done,
                        onClick = { onToggleMeal(slot) },
                    )
                }
            }

            profile.cutouts.forEach { rule ->
                val done = when (rule) {
                    CutoutRule.ZERO_SUGAR -> log.sugarFree
                    CutoutRule.NO_JUNK -> log.noJunk
                    CutoutRule.NO_LATE_EATING -> log.noLateEating
                    CutoutRule.HIGH_PROTEIN -> log.highProteinDone
                }
                item(key = rule.name) {
                    HabitActionCard(
                        icon = "🚫",
                        iconBg = Color(0xFFFCEAD9),
                        title = rule.label,
                        subtitle = if (rule == CutoutRule.HIGH_PROTEIN) {
                            "Hit ${profile.dailyProteinG}g protein from ${profile.dietType.proteinExamples}"
                        } else {
                            "Daily non-negotiable guardrail"
                        },
                        checked = done,
                        onClick = { onToggleCutout(rule) },
                    )
                }
            }
        }

        if (filter == "All" || filter == "Sleep") {
            item {
                HabitActionCard(
                    icon = "🌙",
                    iconBg = PastelTileSleepBg,
                    title = "Sleep ${formatHours(profile.dailySleepHours)}+",
                    subtitle = if (log.sleepHours > 0) "Logged: ${formatHours(log.sleepHours)} · Bedtime ${profile.sleepTime}" else "Tap to log last night's sleep",
                    checked = log.sleepHours >= profile.dailySleepHours,
                    onClick = onOpenSleep,
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showStepDialog) {
        var stepText by remember { mutableStateOf(log.stepsCount.toString()) }
        var stepError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showStepDialog = false },
            title = { Text("Update Today's Steps") },
            text = {
                OutlinedTextField(
                    value = stepText,
                    onValueChange = {
                        stepText = it
                        stepError = null
                    },
                    label = { Text("Steps count") },
                    singleLine = true,
                    isError = stepError != null,
                    supportingText = stepError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = stepText.trim().toIntOrNull()
                    if (parsed == null || parsed !in 0..50_000) {
                        stepError = "Enter steps from 0 to 50,000."
                    } else {
                        onSetSteps(parsed)
                        showStepDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showStepDialog = false }) { Text("Cancel") }
            },
        )
    }
}

internal fun mealSlotLabels(pattern: MealPattern): List<String> = when (pattern) {
    MealPattern.THREE_CLEAN_MEALS -> listOf("Breakfast (Clean)", "Lunch (Clean)", "Dinner (Light & Clean)")
    MealPattern.TWO_MEALS_SNACK -> listOf("Meal 1 (Clean)", "Meal 2 (Clean)", "Snack / Light Meal")
    MealPattern.IF_16_8 -> listOf("First Meal (12–4 PM)", "Second Meal (Before 8 PM)")
}

@Composable
private fun HabitActionCard(
    icon: String,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onClick: () -> Unit,
    trailingAction: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    trailingAction2: String? = null,
    onTrailingClick2: (() -> Unit)? = null,
) {
    ReclaimGlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(icon, style = MaterialTheme.typography.titleMedium)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (trailingAction != null && onTrailingClick != null) {
                    ReclaimPillChip(
                        text = trailingAction,
                        selected = false,
                        onClick = onTrailingClick,
                    )
                }
                if (trailingAction2 != null && onTrailingClick2 != null) {
                    ReclaimPillChip(
                        text = trailingAction2,
                        selected = false,
                        onClick = onTrailingClick2,
                    )
                }
                PastelCheckCircle(checked = checked)
            }
        }
    }
}

private fun formatSteps(steps: Int): String = if (steps >= 1000) {
    String.format(Locale.US, "%.1fk", steps / 1000.0)
} else {
    steps.toString()
}

private fun timeGreeting(name: String): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val prefix = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    return "$prefix, $name! 💜"
}
