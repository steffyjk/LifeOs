package com.steffy.reclaim.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.core.ui.PastelSectionHeader
import com.steffy.reclaim.core.ui.ReclaimGlassCard
import com.steffy.reclaim.core.ui.ReclaimPillChip
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPlumText

@Composable
fun PrivacyBackupScreen(
    state: BackupUiState,
    themeChoice: String,
    onBack: () -> Unit,
    onExportJson: () -> Unit,
    onExportEncrypted: (passphrase: String) -> Unit,
    onImportRequested: (passphrase: String) -> Unit,
    onWipeRequested: () -> Unit,
    onThemeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PastelSectionHeader(
                    title = "Privacy & Backup",
                    subtitle = "Your data stays on this device — no account, no cloud, no internet permission",
                )
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            com.steffy.reclaim.data.coach.PreferencesStore.THEME_DAYLIGHT to "Daylight",
                            com.steffy.reclaim.data.coach.PreferencesStore.THEME_EVENING_LAVENDER to "Evening Lavender",
                            com.steffy.reclaim.data.coach.PreferencesStore.THEME_SYSTEM to "System",
                        ).forEach { (key, label) ->
                            ReclaimPillChip(text = label, selected = themeChoice == key, onClick = { onThemeSelected(key) })
                        }
                    }
                    Text(
                        "Evening Dark Lavender dims the backdrop for comfortable night check-ins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PastelMutedText,
                    )
                }
            }
        }

        if (state.statusMessage != null) {
            item {
                ReclaimGlassCard(contentPadding = PaddingValues(12.dp)) {
                    Text(
                        state.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.statusIsError) com.steffy.reclaim.ui.theme.PastelWarningInk else com.steffy.reclaim.ui.theme.PastelSuccessGreen,
                    )
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Text(
                        "Exports every active table (profile, daily logs, weights, workouts, meals, streaks, coach chat) as versioned JSON v7.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PastelMutedText,
                    )
                    Button(onClick = onExportJson, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) {
                        Text("Export Backup JSON")
                    }
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it.take(64) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Optional passphrase (6+ chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    Button(
                        onClick = { onExportEncrypted(passphrase) },
                        enabled = !state.isBusy && passphrase.length >= 6,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Export Encrypted .lifeos")
                    }
                    Text(
                        "Your passphrase is never stored. If you forget it, the encrypted file cannot be recovered offline.",
                        style = MaterialTheme.typography.labelSmall,
                        color = PastelMutedText,
                    )
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Restore", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Text(
                        "Restore accepts LifeOs v3, v4, v5, v6 and v7 backups. Restore is transactional — if anything is invalid, your current data stays untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PastelMutedText,
                    )
                    OutlinedButton(
                        onClick = { onImportRequested(passphrase) },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Choose Backup File to Restore")
                    }
                }
            }
        }

        item {
            ReclaimGlassCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Delete Local Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = PastelPlumText)
                    Text("Removes all local rows and preferences from this device. This cannot be undone without a backup.", style = MaterialTheme.typography.bodySmall, color = PastelMutedText)
                    OutlinedButton(
                        onClick = { confirmWipe = true },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Delete All Local Data")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Delete all local data?") },
            text = { Text("This deletes your profile, logs, weights, workouts, meals, chat history and preferences on this device.") },
            confirmButton = {
                Button(onClick = {
                    confirmWipe = false
                    onWipeRequested()
                }) { Text("Delete Everything") }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancel") } },
        )
    }
}
