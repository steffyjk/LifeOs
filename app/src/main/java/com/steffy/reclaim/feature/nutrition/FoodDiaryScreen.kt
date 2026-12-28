package com.steffy.reclaim.feature.nutrition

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.core.ui.PastelSectionHeader
import com.steffy.reclaim.core.ui.ReclaimGlassCard
import com.steffy.reclaim.core.ui.ReclaimPastelProgressBar
import com.steffy.reclaim.core.ui.ReclaimPillChip
import com.steffy.reclaim.core.ui.WellnessDisclaimerBanner
import com.steffy.reclaim.domain.BiologicalSex
import com.steffy.reclaim.domain.CalorieStatus
import com.steffy.reclaim.domain.FoodItem
import com.steffy.reclaim.domain.NutritionEstimatorEngine
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelSuccessGreen
import com.steffy.reclaim.ui.theme.PastelWarningInk
import java.util.Locale

@Composable
fun FoodDiaryScreen(
    state: NutritionUiState,
    targetCalories: Int,
    targetProteinG: Int,
    dietaryLabel: String,
    sex: BiologicalSex,
    mealSlotLabels: List<String>,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onSelectSlot: (Int) -> Unit,
    onAddFood: (FoodItem, Double) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onRepeatYesterday: () -> Unit,
    onAddCustomFood: (
        name: String,
        category: String,
        dietType: String,
        servingLabel: String,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var servings by remember { mutableStateOf("1") }
    var showCustom by remember { mutableStateOf(false) }
    val slotIndex = state.selectedMealSlot.coerceIn(1, mealSlotLabels.size.coerceAtLeast(1))

    LaunchedEffect(state.message) {
        if (state.message != null) onSearch(state.searchQuery)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PastelSectionHeader(
                    title = "Food Diary",
                    subtitle = "$dietaryLabel · local portion estimator (approximate ~kcal / ~g protein)",
                )
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }

        item { WellnessDisclaimerBanner() }

        item {
            ReclaimGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val totals = state.totals
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            String.format(Locale.US, "~%,d / %,d kcal", totals.calories, targetCalories),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = PastelPlumText,
                        )
                        Text(
                            String.format(Locale.US, "~%.1f / %dg protein", totals.proteinG, targetProteinG),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PastelSuccessGreen,
                        )
                    }
                    ReclaimPastelProgressBar(progress = NutritionEstimatorEngine.progressFraction(totals.calories.toDouble(), targetCalories.toDouble()))
                    ReclaimPastelProgressBar(progress = NutritionEstimatorEngine.progressFraction(totals.proteinG, targetProteinG.toDouble()))
                    val status = NutritionEstimatorEngine.calorieStatus(totals.calories, targetCalories, sex)
                    Text(
                        text = NutritionEstimatorEngine.calmCalorieMessage(status, totals.calories, sex),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status == CalorieStatus.BELOW_FLOOR) PastelWarningInk else PastelMutedText,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRepeatYesterday, modifier = Modifier.weight(1f)) {
                            Text("Repeat Yesterday")
                        }
                        OutlinedButton(onClick = { showCustom = true }, modifier = Modifier.weight(1f)) {
                            Text("+ Custom Food")
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                mealSlotLabels.forEachIndexed { idx, label ->
                    ReclaimPillChip(
                        text = label.take(12),
                        selected = slotIndex == idx + 1,
                        onClick = { onSelectSlot(idx + 1) },
                    )
                }
            }
        }

        items(state.slotSummaries, key = { it.slot }) { summary ->
            if (summary.entries.isNotEmpty()) {
                ReclaimGlassCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${mealSlotLabels.getOrElse(summary.slot - 1) { "Meal ${summary.slot}" }} · ~${summary.totals.calories} kcal · ~${summary.totals.proteinG}g protein",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = PastelPlumText,
                        )
                        summary.entries.forEach { entry ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${entry.foodName} × ${String.format(Locale.US, "%.2f", entry.servings)} (${entry.servingLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PastelPlumText,
                                    )
                                    Text(
                                        String.format(Locale.US, "~%d kcal · ~%.1fg protein", entry.calories, entry.proteinG),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PastelMutedText,
                                    )
                                }
                                TextButton(onClick = { onRemoveEntry(entry.id) }) { Text("Remove") }
                            }
                        }
                    }
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Add to ${mealSlotLabels.getOrElse(slotIndex - 1) { "Meal $slotIndex" }}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = PastelPlumText,
                    )
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearch,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search roti, dal, paneer, chicken, oats...") },
                        singleLine = true,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Servings:", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                        listOf("0.5", "1", "1.5", "2").forEach { value ->
                            ReclaimPillChip(text = value, selected = servings == value, onClick = { servings = value })
                        }
                    }
                }
            }
        }

        items(state.searchResults.take(40), key = { it.id }) { food ->
            ReclaimGlassCard(
                contentPadding = PaddingValues(12.dp),
                onClick = {
                    val s = servings.toDoubleOrNull() ?: 1.0
                    onAddFood(food, s)
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(food.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PastelPlumText)
                        Text("~${food.calories} kcal", style = MaterialTheme.typography.labelMedium, color = PastelPurpleEnd, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "${food.servingLabel} · ~${food.proteinG}g protein · ${food.dietType.replace('_', ' ')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PastelMutedText,
                    )
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("High-Protein Swap Ideas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    HorizontalDivider()
                    NutritionEstimatorEngine.highProteinSwaps(
                        dietType = when {
                            dietaryLabel.startsWith("Vegan") -> com.steffy.reclaim.domain.DietPreference.VEGAN
                            dietaryLabel.startsWith("Pure") -> com.steffy.reclaim.domain.DietPreference.PURE_VEG
                            dietaryLabel.startsWith("Egg") -> com.steffy.reclaim.domain.DietPreference.EGGETARIAN
                            else -> com.steffy.reclaim.domain.DietPreference.NON_VEG
                        },
                        environment = com.steffy.reclaim.domain.FoodEnvironment.MIXED,
                    ).forEach { swap ->
                        Text("• ${swap.from} → ${swap.to}: ${swap.reason}", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showCustom) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Custom") }
        var serving by remember { mutableStateOf("1 bowl (~150g)") }
        var cal by remember { mutableStateOf("") }
        var protein by remember { mutableStateOf("") }
        var carbs by remember { mutableStateOf("") }
        var fat by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustom = false },
            title = { Text("Add Custom Food") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Food name") }, singleLine = true)
                    OutlinedTextField(value = serving, onValueChange = { serving = it.take(40) }, label = { Text("Serving label") }, singleLine = true)
                    OutlinedTextField(value = cal, onValueChange = { cal = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("~Calories") }, singleLine = true)
                    OutlinedTextField(value = protein, onValueChange = { protein = it.take(5) }, label = { Text("~Protein (g)") }, singleLine = true)
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it.take(5) }, label = { Text("~Carbs (g)") }, singleLine = true)
                    OutlinedTextField(value = fat, onValueChange = { fat = it.take(5) }, label = { Text("~Fat (g)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddCustomFood(
                            name,
                            category,
                            "ALL",
                            serving,
                            cal.toIntOrNull() ?: 0,
                            protein.toDoubleOrNull() ?: 0.0,
                            carbs.toDoubleOrNull() ?: 0.0,
                            fat.toDoubleOrNull() ?: 0.0,
                        )
                        showCustom = false
                    }
                }) { Text("Save Food") }
            },
            dismissButton = { TextButton(onClick = { showCustom = false }) { Text("Cancel") } },
        )
    }
}
