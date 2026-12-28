package com.steffy.reclaim.feature.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.coach.HealthCoachUiState
import com.steffy.reclaim.coach.OnboardingStep
import com.steffy.reclaim.core.ui.MascotExpression
import com.steffy.reclaim.core.ui.ReclaimGlassCard
import com.steffy.reclaim.core.ui.ReclaimGradientButton
import com.steffy.reclaim.core.ui.ReclaimMascotSprite
import com.steffy.reclaim.core.ui.ReclaimPastelBackdrop
import com.steffy.reclaim.core.ui.ReclaimPillChip
import com.steffy.reclaim.core.ui.WellnessDisclaimerBanner
import com.steffy.reclaim.domain.BiologicalSex
import com.steffy.reclaim.domain.CoachActivityLevel
import com.steffy.reclaim.domain.CoachStyle
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.DietPreference
import com.steffy.reclaim.domain.FoodEnvironment
import com.steffy.reclaim.domain.GeneratedHealthPlan
import com.steffy.reclaim.domain.HealthCoachEngine
import com.steffy.reclaim.domain.HealthOnboardingDraft
import com.steffy.reclaim.domain.HealthOnboardingField
import com.steffy.reclaim.domain.JointFilter
import com.steffy.reclaim.domain.MealPattern
import com.steffy.reclaim.domain.TimeFormat
import com.steffy.reclaim.domain.formatHours
import com.steffy.reclaim.domain.formatLiters
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelSuccessGreen
import com.steffy.reclaim.ui.theme.PastelWarningBg
import com.steffy.reclaim.ui.theme.PastelWarningBgEnd
import com.steffy.reclaim.ui.theme.PastelWarningInk
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun HealthOnboardingFlow(
    state: HealthCoachUiState,
    canCancel: Boolean,
    onStartWelcome: () -> Unit,
    onDraftChange: (HealthOnboardingDraft) -> Unit,
    onProceedFromBody: () -> Unit,
    onGeneratePlan: () -> Unit,
    onBackToStep: (OnboardingStep) -> Unit,
    onLockPlan: () -> Unit,
    onCancelEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReclaimPastelBackdrop(modifier = modifier) {
        when (state.onboardingStep) {
            OnboardingStep.WELCOME -> WelcomeStep(onStart = onStartWelcome)
            OnboardingStep.BODY_AND_GOAL -> BodyAndGoalStep(
                draft = state.onboardingDraft,
                errors = state.onboardingErrors,
                canCancel = canCancel,
                onDraftChange = onDraftChange,
                onNext = onProceedFromBody,
                onBack = {
                    if (canCancel) onCancelEdit() else onBackToStep(OnboardingStep.WELCOME)
                },
            )
            OnboardingStep.FOOD_AND_ROUTINE -> FoodAndRoutineStep(
                draft = state.onboardingDraft,
                onDraftChange = onDraftChange,
                onBack = { onBackToStep(OnboardingStep.BODY_AND_GOAL) },
                onGenerate = onGeneratePlan,
            )
            OnboardingStep.TARGET_PREVIEW -> {
                val plan = state.previewPlan ?: HealthCoachEngine.toValidInput(state.onboardingDraft)?.let {
                    HealthCoachEngine.buildPlan(it)
                }
                if (plan != null) {
                    TargetPreviewStep(
                        plan = plan,
                        onBack = { onBackToStep(OnboardingStep.FOOD_AND_ROUTINE) },
                        onLock = onLockPlan,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "LifeOs ✦",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = PastelPurpleEnd,
            )
            Text(
                text = "Lose weight on one clear plate.\nDaily mentor coaching, zero fluff.",
                style = MaterialTheme.typography.bodyLarge,
                color = PastelMutedText,
                textAlign = TextAlign.Center,
            )
        }

        ReclaimMascotSprite(
            expression = MascotExpression.HAPPY,
            size = 216.dp,
        )

        ReclaimGlassCard(
            strong = true,
            contentPadding = PaddingValues(20.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Small Steps for Better Health",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = PastelPlumText,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Set your weight goal in months and food choices once — get Daily, Weekly & Monthly targets ready offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PastelMutedText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                ReclaimGradientButton(
                    text = "Get Started →",
                    onClick = onStart,
                )
            }
        }
        WellnessDisclaimerBanner()
    }
}

@Composable
private fun BodyAndGoalStep(
    draft: HealthOnboardingDraft,
    errors: Map<HealthOnboardingField, String>,
    canCancel: Boolean,
    onDraftChange: (HealthOnboardingDraft) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    val cur = draft.currentWeightKg.toDoubleOrNull()
    val tgt = draft.targetWeightKg.toDoubleOrNull()
    val hCm = draft.heightCm.toDoubleOrNull()
    val months = draft.durationMonths.toIntOrNull()
    val weeks = months?.let { (it * 4.33).roundToInt().coerceAtLeast(4) }
    val delta = if (cur != null && tgt != null) abs(cur - tgt) else null
    val pace = if (delta != null && weeks != null && weeks > 0) delta / weeks else null
    val startBmi = if (cur != null && hCm != null && hCm >= 120.0) HealthCoachEngine.bmi(cur, hCm) else null
    val targetBmi = if (tgt != null && hCm != null && hCm >= 120.0) HealthCoachEngine.bmi(tgt, hCm) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (canCancel) "Cancel" else "Back")
            }
            Text("Step 1 of 3 · Body & Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
            Spacer(Modifier.size(48.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Your Starting Point", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                Text("Exact metrics calculate calories, protein, hydration & weekly pace.", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
            }
            ReclaimMascotSprite(expression = MascotExpression.FOCUSED, size = 76.dp, tiltDegrees = -5f)
        }

        ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PastelField(
                    label = "Your Name",
                    value = draft.name,
                    error = errors[HealthOnboardingField.NAME],
                    onValueChange = { onDraftChange(draft.copy(name = it)) },
                )

                Text("Biological Sex (for BMR math)", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BiologicalSex.entries.forEach { sex ->
                        ReclaimPillChip(
                            text = sex.label,
                            selected = draft.sex == sex,
                            onClick = { onDraftChange(draft.copy(sex = sex)) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PastelField(
                        label = "Age (16–80)",
                        value = draft.age,
                        error = errors[HealthOnboardingField.AGE],
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                        onValueChange = { onDraftChange(draft.copy(age = it)) },
                    )
                    PastelField(
                        label = "Height (cm)",
                        value = draft.heightCm,
                        error = errors[HealthOnboardingField.HEIGHT_CM],
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        onValueChange = { onDraftChange(draft.copy(heightCm = it)) },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PastelField(
                        label = "Current (kg)",
                        value = draft.currentWeightKg,
                        error = errors[HealthOnboardingField.CURRENT_WEIGHT_KG],
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        onValueChange = { onDraftChange(draft.copy(currentWeightKg = it)) },
                    )
                    PastelField(
                        label = "Target (kg)",
                        value = draft.targetWeightKg,
                        error = errors[HealthOnboardingField.TARGET_WEIGHT_KG],
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        onValueChange = { onDraftChange(draft.copy(targetWeightKg = it)) },
                    )
                }

                PastelField(
                    label = "Timeline (Months, 1–12)",
                    value = draft.durationMonths,
                    error = errors[HealthOnboardingField.DURATION_MONTHS],
                    keyboardType = KeyboardType.Number,
                    onValueChange = { onDraftChange(draft.copy(durationMonths = it)) },
                )
            }
        }

        if (delta != null && pace != null && weeks != null) {
            val isLoss = (tgt ?: 0.0) <= (cur ?: 0.0)
            val sign = if (isLoss) "-" else "+"
            ReclaimGlassCard(strong = true, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Live Calculation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                        Text(
                            String.format(Locale.US, "%s%.1f kg (%s%.2f kg/wk)", sign, delta, sign, pace),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = PastelPurpleEnd,
                        )
                    }
                    if (startBmi != null && targetBmi != null) {
                        Text(
                            String.format(Locale.US, "BMI %.1f → Target %.1f · %d weeks", startBmi, targetBmi, weeks),
                            style = MaterialTheme.typography.bodySmall,
                            color = PastelMutedText,
                        )
                    }
                    if (isLoss && pace > HealthCoachEngine.CAUTION_PACE_KG_PER_WEEK) {
                        val strong = pace > HealthCoachEngine.STRONG_NOTICE_PACE_KG_PER_WEEK
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(PastelWarningBg, PastelWarningBgEnd)))
                                .padding(10.dp),
                        ) {
                            Text(
                                text = if (strong) {
                                    "⚠️ Ambitious pace (> 1.0 kg/wk). Coach locks a safe calorie floor, protein target & 7.5h sleep. Aim for 0.5–0.75 kg/wk."
                                } else {
                                    "⚠️ Fast pace (> 0.75 kg/wk). Slightly above the gentle guide — keep your calorie floor and protein target."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = PastelWarningInk,
                            )
                        }
                    }
                }
            }
        }

        ReclaimGradientButton(
            text = "Next: Food & Routine →",
            onClick = onNext,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodAndRoutineStep(
    draft: HealthOnboardingDraft,
    onDraftChange: (HealthOnboardingDraft) -> Unit,
    onBack: () -> Unit,
    onGenerate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Step 2 of 3 · Food & Routine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
            Spacer(Modifier.size(48.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Food Choices & Daily Life", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                Text("So every daily rule fits your kitchen, schedule & joints.", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
            }
            ReclaimMascotSprite(expression = MascotExpression.COACH, size = 76.dp, tiltDegrees = 5f)
        }

        ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("DIET PREFERENCE", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DietPreference.entries.forEach { diet ->
                        ReclaimPillChip(
                            text = diet.label,
                            selected = draft.dietType == diet,
                            onClick = { onDraftChange(draft.copy(dietType = diet)) },
                        )
                    }
                }

                Text("MEAL PATTERN", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealPattern.entries.forEach { pattern ->
                        ReclaimPillChip(
                            text = pattern.label,
                            selected = draft.mealPattern == pattern,
                            onClick = { onDraftChange(draft.copy(mealPattern = pattern)) },
                        )
                    }
                }

                Text("FOOD ENVIRONMENT", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FoodEnvironment.entries.forEach { env ->
                        ReclaimPillChip(
                            text = env.label,
                            selected = draft.foodEnvironment == env,
                            onClick = { onDraftChange(draft.copy(foodEnvironment = env)) },
                        )
                    }
                }
            }
        }

        ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CURRENT ACTIVITY & JOINTS", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoachActivityLevel.entries.forEach { lvl ->
                        ReclaimPillChip(
                            text = "${lvl.label} (${lvl.startingSteps / 1000.0}k)",
                            selected = draft.activityLevel == lvl,
                            onClick = { onDraftChange(draft.copy(activityLevel = lvl)) },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    JointFilter.entries.forEach { jf ->
                        ReclaimPillChip(
                            text = jf.label,
                            selected = draft.jointFilter == jf,
                            onClick = { onDraftChange(draft.copy(jointFilter = jf)) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeField(
                        label = "Wake Time",
                        value = draft.wakeTime,
                        modifier = Modifier.weight(1f),
                        onChange = { onDraftChange(draft.copy(wakeTime = it)) },
                    )
                    TimeField(
                        label = "Sleep Time",
                        value = draft.sleepTime,
                        modifier = Modifier.weight(1f),
                        onChange = { onDraftChange(draft.copy(sleepTime = it)) },
                    )
                }
                Text(
                    "Reminders follow these times: morning is wake + 30 min, evening is bedtime - 60 min.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PastelMutedText,
                )
            }
        }

        ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("DAILY CUTOUTS (MULTI-SELECT)", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CutoutRule.entries.forEach { rule ->
                        val active = rule in draft.cutouts
                        ReclaimPillChip(
                            text = rule.label,
                            selected = active,
                            onClick = {
                                val next = if (active) draft.cutouts - rule else draft.cutouts + rule
                                onDraftChange(draft.copy(cutouts = next))
                            },
                        )
                    }
                }

                Text("MENTOR COACH STYLE", style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoachStyle.entries.forEach { style ->
                        ReclaimPillChip(
                            text = style.label,
                            selected = draft.coachStyle == style,
                            onClick = { onDraftChange(draft.copy(coachStyle = style)) },
                        )
                    }
                }
            }
        }

        ReclaimGradientButton(
            text = "Build My Plate →",
            onClick = onGenerate,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TargetPreviewStep(
    plan: GeneratedHealthPlan,
    onBack: () -> Unit,
    onLock: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Daily, 1 = Weekly, 2 = Monthly

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Step 3 of 3 · Your Plate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
            Spacer(Modifier.size(48.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Plan Ready, ${plan.input.name}!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = PastelPlumText)
                Text(
                    String.format(
                        Locale.US,
                        "%.1f → %.1f kg in %d months (%s)",
                        plan.input.currentWeightKg,
                        plan.input.targetWeightKg,
                        plan.input.durationMonths,
                        plan.expectedWeeklyRangeLabel,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = PastelMutedText,
                )
            }
            ReclaimMascotSprite(expression = MascotExpression.PROUD, size = 84.dp, peekTopCrop = true)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "Monthly").forEachIndexed { idx, title ->
                ReclaimPillChip(
                    text = title,
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                )
            }
        }

        if (plan.paceGuardrailWarning != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(PastelWarningBg, PastelWarningBgEnd)))
                    .padding(12.dp),
            ) {
                Text(
                    text = plan.paceGuardrailWarning,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = PastelWarningInk,
                )
            }
        }

        when (selectedTab) {
            0 -> {
                PlanRowCard("🍽️ Food Target", "${plan.dailyCalories} kcal · ${plan.dailyProteinG}g protein", "${plan.input.mealPattern.mealCount} clean ${plan.input.dietType.label.lowercase()} meals · ${plan.proteinFoodTip}")
                PlanRowCard("💧 Hydration", formatLiters(plan.dailyWaterMl) + " daily", "Auto-scaled to your body weight")
                PlanRowCard("👟 Movement", "${plan.dailyStepsTarget} steps / day", if (plan.input.jointFilter == JointFilter.LOW_IMPACT) "Low-impact flat walk / cycling" else "30 min brisk walk + daily steps")
                PlanRowCard("🌙 Sleep & Cutoffs", "${formatHours(plan.dailySleepHours)} sleep (by ${plan.input.sleepTime})", plan.input.cutouts.joinToString(" · ") { it.label }.ifBlank { "No extra cutouts" })
            }
            1 -> {
                PlanRowCard("✅ Weekly Consistency", "${plan.weeklyOnPlateDays} / 7 On-Plate Days", "Days >= 75% daily plate completion")
                PlanRowCard("👟 Weekly Step Volume", "%,d steps".format(Locale.US, plan.weeklyStepVolume), "Steady daily movement builds calorie burn")
                PlanRowCard("📉 Expected Fat-Loss Pace", plan.expectedWeeklyRangeLabel, "Includes Week 1 water drop + steady fat loss")
                PlanRowCard("⚖️ Sunday Weigh-In", "Fasted morning check", "Auto-updates your monthly trajectory & coach note")
            }
            else -> {
                plan.monthlyRoadmap.forEach { m ->
                    val sign = if (m.deltaKg <= 0) "" else "+"
                    PlanRowCard(
                        title = "Month ${m.monthNumber} · Target ${m.targetWeightKg} kg",
                        value = "$sign${m.deltaKg} kg",
                        detail = "${m.focusTitle}: ${m.focusDetail}",
                        valueColor = PastelSuccessGreen,
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        WellnessDisclaimerBanner()
        ReclaimGradientButton(
            text = "Lock Plan & Start Day 1 →",
            onClick = onLock,
        )
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Adjust Food or Target", color = PastelMutedText)
        }
    }
}

@Composable
private fun PlanRowCard(
    title: String,
    value: String,
    detail: String,
    valueColor: Color = PastelPurpleEnd,
) {
    ReclaimGlassCard(contentPadding = PaddingValues(13.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    val normalized = TimeFormat.normalizeOrDefault(value, TimeFormat.DEFAULT_WAKE_MINUTES)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = PastelMutedText)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.62f))
                .border(1.dp, Color(0xFFDCD0F2), RoundedCornerShape(14.dp))
                .clickable { showPicker = true }
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Text(normalized, style = MaterialTheme.typography.bodyLarge, color = PastelPlumText)
        }
    }
    if (showPicker) {
        val minutes = TimeFormat.parseHhMm(normalized) ?: TimeFormat.DEFAULT_WAKE_MINUTES
        val pickerState = rememberTimePickerState(
            initialHour = minutes / 60,
            initialMinute = minutes % 60,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(label) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(onClick = {
                    onChange(TimeFormat.formatHhMm(pickerState.hour * 60 + pickerState.minute))
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PastelField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PastelPurpleEnd,
            unfocusedBorderColor = Color(0xFFDCD0F2),
            focusedContainerColor = Color.White.copy(alpha = 0.72f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.54f),
        ),
    )
}
