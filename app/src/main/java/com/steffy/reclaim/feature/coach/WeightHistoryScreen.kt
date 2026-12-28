package com.steffy.reclaim.feature.coach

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.coach.HealthCoachUiState
import com.steffy.reclaim.core.ui.PastelSectionHeader
import com.steffy.reclaim.core.ui.ReclaimGlassCard
import com.steffy.reclaim.core.ui.ReclaimGradientButton
import com.steffy.reclaim.domain.formatHours
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.weight.WeightInputError
import com.steffy.reclaim.weight.WeightValidation
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CoachWeightHistoryScreen(
    state: HealthCoachUiState,
    onBack: () -> Unit,
    onLogWeight: (Double) -> Unit,
    onUpdateWeightEntry: (String, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile ?: return
    val history = remember(state.weightHistory) {
        state.weightHistory.sortedByDescending { it.recordedAt }
    }
    var input by remember(state.todayEpochDay) {
        mutableStateOf(String.format(Locale.US, "%.1f", profile.currentWeightKg))
    }
    var inputError by remember { mutableStateOf<String?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editInput by remember { mutableStateOf("") }
    var editError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                PastelSectionHeader(
                    title = "Weight History",
                    subtitle = "Log today or correct any past entry",
                )
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Today's Weight (${String.format(Locale.US, "%.1f", profile.currentWeightKg)} kg now)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = PastelPlumText,
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            inputError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Weight (kg)") },
                        singleLine = true,
                        isError = inputError != null,
                        supportingText = inputError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                    )
                    ReclaimGradientButton(
                        text = "Save Today's Weight",
                        onClick = {
                            when (val parsed = WeightValidation.parseKilograms(input)) {
                                is WeightValidation.Result.Invalid ->
                                    inputError = weightErrorMessage(parsed.error)
                                is WeightValidation.Result.Valid -> {
                                    if (parsed.weightKg !in 30.0..300.0) {
                                        inputError = "Enter a valid weight between 30 and 300 kg."
                                    } else {
                                        onLogWeight(parsed.weightKg)
                                        input = String.format(Locale.US, "%.1f", parsed.weightKg)
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Text(
                    "No weight entries yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PastelMutedText,
                )
            }
        } else {
            items(history, key = { it.id }) { entry ->
                ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                    .format(Date(entry.recordedAt)),
                                style = MaterialTheme.typography.bodySmall,
                                color = PastelMutedText,
                            )
                            Text(
                                String.format(Locale.US, "%.1f kg", entry.weightKg),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = PastelPlumText,
                            )
                        }
                        OutlinedButton(onClick = {
                            editingId = entry.id
                            editInput = String.format(Locale.US, "%.1f", entry.weightKg)
                            editError = null
                        }) {
                            Text("Edit", color = PastelPurpleEnd)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Healthy pace guide: 0.5–0.75 kg per week. " +
                    "Sleep goal ${formatHours(profile.dailySleepHours)}.",
                style = MaterialTheme.typography.bodySmall,
                color = PastelMutedText,
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    val editing = editingId
    if (editing != null) {
        AlertDialog(
            onDismissRequest = { editingId = null },
            title = { Text("Correct Weight Entry") },
            text = {
                OutlinedTextField(
                    value = editInput,
                    onValueChange = {
                        editInput = it
                        editError = null
                    },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    isError = editError != null,
                    supportingText = editError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
            confirmButton = {
                Button(onClick = {
                    when (val parsed = WeightValidation.parseKilograms(editInput)) {
                        is WeightValidation.Result.Invalid -> editError = weightErrorMessage(parsed.error)
                        is WeightValidation.Result.Valid -> {
                            if (parsed.weightKg !in 30.0..300.0) {
                                editError = "Enter a valid weight between 30 and 300 kg."
                            } else {
                                onUpdateWeightEntry(editing, parsed.weightKg)
                                editingId = null
                            }
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingId = null }) { Text("Cancel") }
            },
        )
    }
}

internal fun weightErrorMessage(error: WeightInputError): String = when (error) {
    WeightInputError.InvalidNumber -> "Enter a number in kg."
    WeightInputError.OutsideSupportedRange -> "Enter a weight between 30 and 300 kg."
    WeightInputError.TooPrecise -> "Use at most 1 decimal place (e.g. 72.5)."
}
