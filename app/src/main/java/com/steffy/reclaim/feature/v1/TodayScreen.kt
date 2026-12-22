package com.steffy.reclaim.feature.v1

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.core.ui.EmptyStateCard
import com.steffy.reclaim.core.ui.PillarPill
import com.steffy.reclaim.core.ui.ProgressRing
import com.steffy.reclaim.domain.EnergyLevel
import com.steffy.reclaim.domain.Goal
import com.steffy.reclaim.domain.MirrorAnswer
import com.steffy.reclaim.domain.ReclaimTask
import com.steffy.reclaim.domain.TaskStatus
import com.steffy.reclaim.reclaim.ReclaimUiState
import com.steffy.reclaim.ui.theme.ReclaimRadius
import com.steffy.reclaim.ui.theme.ReclaimSpace
import com.steffy.reclaim.ui.theme.pillarColor

@Composable
fun TodayScreen(
    state: ReclaimUiState,
    onSelectEnergy: (EnergyLevel?) -> Unit,
    onCompleteTask: (ReclaimTask) -> Unit,
    onUndoTask: (String) -> Unit,
    onMarkMissed: (String) -> Unit,
    onShrinkTask: (String) -> Unit,
    onMoveTomorrow: (String) -> Unit,
    onToggleZeroDay: (Boolean) -> Unit,
    onAddTask: (goalId: String, title: String, why: String, gp: Int, delta: Double, duration: Int, energy: EnergyLevel) -> Unit,
    onSaveMirror: (MirrorAnswer, String) -> Unit,
    onResolveComeback: (reason: String, anchorTaskId: String?) -> Unit,
    onOpenGoal: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddTask by remember { mutableStateOf(false) }
    var showMirror by remember { mutableStateOf(false) }
    var showComeback by remember { mutableStateOf(false) }

    val goalById = remember(state.goals) { state.goals.associateBy { it.id } }
    val todayTasks = state.todayTasks
    val doneCount = todayTasks.count { it.status == TaskStatus.DONE }
    val totalCount = todayTasks.size
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f

    val visibleTasks = remember(todayTasks, state.selectedEnergy, state.meta.zeroDayActive, state.insights.recommendedTask) {
        if (state.meta.zeroDayActive) {
            listOfNotNull(state.insights.recommendedTask ?: todayTasks.firstOrNull { it.status == TaskStatus.PENDING } ?: todayTasks.firstOrNull())
        } else if (state.selectedEnergy != null) {
            todayTasks.filter { it.energy == state.selectedEnergy }
        } else {
            todayTasks
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(ReclaimSpace.lg),
        verticalArrangement = Arrangement.spacedBy(ReclaimSpace.md),
    ) {
        // Standing Ring Hero Card
        item {
            Card(
                shape = RoundedCornerShape(ReclaimRadius.hero),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(ReclaimSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(ReclaimSpace.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ReclaimSpace.xs)) {
                            Text(
                                text = "DAY ${state.meta.daysShownUp} · ${state.insights.rank.title.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = state.meta.mentorTone.greeting(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "+${state.insights.todayGp} GP today · $doneCount/$totalCount done",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        ProgressRing(
                            progress = progress,
                            color = if (progress >= 1f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            centerText = "${(progress * 100).toInt()}%",
                            size = 74.dp,
                            strokeWidth = 7.dp,
                            accessibilityLabel = "Today completion ${(progress * 100).toInt()} percent",
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        MiniStat("Total XP", "${state.insights.totalXp}")
                        MiniStat("Goal Pts", "${state.insights.totalGp}")
                        MiniStat("Shown Up", "${state.meta.daysShownUp}d")
                    }
                }
            }
        }

        // Absence Check-In Banner
        if (state.insights.absenceDays >= 2) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { showComeback = true },
                    shape = RoundedCornerShape(ReclaimRadius.card),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(ReclaimSpace.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AWAY ${state.insights.absenceDays} DAYS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = "Where have you been?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Earned XP is safe. Tap for a shame-free restart.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = { showComeback = true }, shape = RoundedCornerShape(ReclaimRadius.button)) {
                            Text("Check in")
                        }
                    }
                }
            }
        }

        // Capacity Buffer Meter
        item {
            val cap = state.insights.capacity
            Card(
                shape = RoundedCornerShape(ReclaimRadius.card),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(ReclaimSpace.lg), verticalArrangement = Arrangement.spacedBy(ReclaimSpace.xs)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "Daily capacity (${state.meta.bufferPercent}% buffer)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${cap.plannedMin}m / ${cap.usableMin}m",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (cap.overloaded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { cap.loadFraction },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(ReclaimRadius.pill)),
                        color = if (cap.overloaded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round,
                    )
                    Text(
                        text = state.insights.headlineReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Energy filter + Add Task / Zero-day row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(ReclaimSpace.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.meta.zeroDayActive) "ZERO-DAY RESCUE (1 TASK)" else "CONNECTED TASKS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(ReclaimSpace.sm), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onToggleZeroDay(!state.meta.zeroDayActive) }) {
                            Text(if (state.meta.zeroDayActive) "Show all" else "Zero day?")
                        }
                        if (state.goals.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showAddTask = true },
                                shape = RoundedCornerShape(ReclaimRadius.button),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Task", modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }
                if (!state.meta.zeroDayActive) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ReclaimSpace.sm),
                    ) {
                        FilterChip(
                            selected = state.selectedEnergy == null,
                            onClick = { onSelectEnergy(null) },
                            label = { Text("All") },
                        )
                        EnergyLevel.entries.forEach { lvl ->
                            FilterChip(
                                selected = state.selectedEnergy == lvl,
                                onClick = { onSelectEnergy(if (state.selectedEnergy == lvl) null else lvl) },
                                label = { Text(lvl.label) },
                            )
                        }
                    }
                }
            }
        }

        // Tasks List
        if (visibleTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No tasks in this view",
                    subtitle = "Clear the energy filter or add a small step linked to one of your goals.",
                    actionLabel = if (state.selectedEnergy != null) "Show All Tasks" else null,
                    onAction = if (state.selectedEnergy != null) ({ onSelectEnergy(null) }) else null,
                )
            }
        } else {
            items(visibleTasks, key = { it.id }) { task ->
                val goal = goalById[task.goalId]
                ConnectedTaskCard(
                    task = task,
                    goal = goal,
                    onToggleDone = {
                        if (task.status == TaskStatus.DONE) onUndoTask(task.id) else onCompleteTask(task)
                    },
                    onOpenGoal = { goal?.let { onOpenGoal(it.id) } },
                    onShrink = { onShrinkTask(task.id) },
                    onTomorrow = { onMoveTomorrow(task.id) },
                    onMissed = { onMarkMissed(task.id) },
                )
            }
        }

        // Evening Mirror Card
        item {
            val mirror = state.todayMirror
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { showMirror = true },
                shape = RoundedCornerShape(ReclaimRadius.card),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(ReclaimSpace.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (mirror != null) "EVENING MIRROR · SAVED" else "EVENING MIRROR · +15 XP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (mirror != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (mirror != null) {
                                "Today: ${mirror.answer.label}${if (mirror.note.isNotBlank()) " — ${mirror.note}" else ""}"
                            } else {
                                state.meta.mentorTone.mirrorPrompt()
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(onClick = { showMirror = true }) {
                        Text(if (mirror != null) "Edit" else "Reflect")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(ReclaimSpace.lg)) }
    }

    if (showAddTask && state.goals.isNotEmpty()) {
        AddTaskDialog(
            goals = state.goals,
            initialGoalId = state.goals.first().id,
            onDismiss = { showAddTask = false },
            onConfirm = { gid, title, why, gp, delta, dur, energy ->
                onAddTask(gid, title, why, gp, delta, dur, energy)
                showAddTask = false
            },
        )
    }

    if (showMirror) {
        EveningMirrorDialog(
            prompt = state.meta.mentorTone.mirrorPrompt(),
            initialAnswer = state.todayMirror?.answer ?: MirrorAnswer.YES,
            initialNote = state.todayMirror?.note.orEmpty(),
            onDismiss = { showMirror = false },
            onSave = { ans, note ->
                onSaveMirror(ans, note)
                showMirror = false
            },
        )
    }

    if (showComeback) {
        ComebackDialog(
            daysAway = state.insights.absenceDays.coerceAtLeast(2),
            message = state.meta.mentorTone.absenceMessage(state.insights.absenceDays.coerceAtLeast(2)),
            totalXp = state.insights.totalXp,
            pendingTasks = todayTasks.filter { it.status == TaskStatus.PENDING },
            onDismiss = { showComeback = false },
            onResolve = { reason, anchorId ->
                onResolveComeback(reason, anchorId)
                showComeback = false
            },
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ConnectedTaskCard(
    task: ReclaimTask,
    goal: Goal?,
    onToggleDone: () -> Unit,
    onOpenGoal: () -> Unit,
    onShrink: () -> Unit,
    onTomorrow: () -> Unit,
    onMissed: () -> Unit,
) {
    val isDone = task.status == TaskStatus.DONE
    val isMissed = task.status == TaskStatus.MISSED
    val accent = goal?.let { pillarColor(it.pillar) } ?: MaterialTheme.colorScheme.primary

    Card(
        shape = RoundedCornerShape(ReclaimRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(ReclaimSpace.lg), verticalArrangement = Arrangement.spacedBy(ReclaimSpace.sm)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(ReclaimSpace.md)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Checkbox) { onToggleDone() }
                        .semantics {
                            contentDescription = if (isDone) "Undo ${task.title}" else "Complete ${task.title}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isDone) accent else MaterialTheme.colorScheme.surface)
                            .border(2.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isDone) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Text(
                            text = task.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (isDone) TextDecoration.LineThrough else null,
                        )
                        Text(
                            text = "+${task.gpReward} GP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = ReclaimSpace.sm),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(ReclaimSpace.sm), verticalAlignment = Alignment.CenterVertically) {
                        if (goal != null) {
                            PillarPill(goal.pillar, modifier = Modifier.clickable(role = Role.Button) { onOpenGoal() })
                        }
                        if (task.metricDelta > 0.0 && goal != null) {
                            Text(
                                text = "→ +${task.metricDelta.toLong()} ${goal.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${task.durationMin}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (!isDone) {
                Text(
                    text = if (isMissed) "Logged honestly (0 lost)" else task.why,
                    modifier = Modifier.padding(start = 52.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMissed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!isMissed) {
                    Row(
                        modifier = Modifier.padding(start = 44.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TextButton(onClick = onShrink, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("Shrink 10m", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = onTomorrow, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("Tomorrow", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = onMissed, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("Missed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddTaskDialog(
    goals: List<Goal>,
    initialGoalId: String,
    onDismiss: () -> Unit,
    onConfirm: (goalId: String, title: String, why: String, gp: Int, delta: Double, duration: Int, energy: EnergyLevel) -> Unit,
) {
    var selectedGoalId by remember { mutableStateOf(initialGoalId) }
    var title by remember { mutableStateOf("") }
    var gp by remember { mutableIntStateOf(20) }
    var duration by remember { mutableIntStateOf(20) }
    var deltaText by remember { mutableStateOf("1") }
    val deltaParsed = deltaText.trim().toDoubleOrNull()
    val deltaValid = deltaText.isBlank() || (deltaParsed != null && deltaParsed >= 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Connected Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Concrete action") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Linked Goal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    goals.forEach { g ->
                        FilterChip(
                            selected = selectedGoalId == g.id,
                            onClick = { selectedGoalId = g.id },
                            label = { Text("${g.pillar.label}: ${g.title.take(14)}") },
                        )
                    }
                }
                Text("Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 15, 25, 45).forEach { mins ->
                        FilterChip(
                            selected = duration == mins,
                            onClick = { duration = mins },
                            label = { Text("${mins}m") },
                        )
                    }
                }
                Text("Goal Points (GP)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 20, 35).forEach { pts ->
                        FilterChip(
                            selected = gp == pts,
                            onClick = { gp = pts },
                            label = { Text("+$pts GP") },
                        )
                    }
                }
                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { deltaText = it },
                    label = { Text("Metric step on complete (0 = GP only)") },
                    singleLine = true,
                    isError = !deltaValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = if (!deltaValid) ({ Text("Enter 0 or a positive number.") }) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val delta = deltaParsed?.coerceAtLeast(0.0) ?: 0.0
                    val energy = when {
                        duration <= 15 -> EnergyLevel.LOW
                        duration <= 30 -> EnergyLevel.STEADY
                        else -> EnergyLevel.DEEP
                    }
                    onConfirm(selectedGoalId, title, "", gp, delta, duration, energy)
                },
                enabled = title.isNotBlank() && deltaValid,
            ) {
                Text("Link Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EveningMirrorDialog(
    prompt: String,
    initialAnswer: MirrorAnswer,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (MirrorAnswer, String) -> Unit,
) {
    var answer by remember { mutableStateOf(initialAnswer) }
    var note by remember { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Evening Mirror") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(prompt, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MirrorAnswer.entries.forEach { opt ->
                        FilterChip(
                            selected = answer == opt,
                            onClick = { answer = opt },
                            label = { Text(opt.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("One honest line (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(answer, note) }) {
                Text("Save (+15 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun ComebackDialog(
    daysAway: Long,
    message: String,
    totalXp: Int,
    pendingTasks: List<ReclaimTask>,
    onDismiss: () -> Unit,
    onResolve: (reason: String, anchorTaskId: String?) -> Unit,
) {
    var reason by remember { mutableStateOf("Lost motivation") }
    var anchorId by remember { mutableStateOf(pendingTasks.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Where have you been? (${daysAway}d)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(message, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Earned XP ($totalXp) stays 100% intact. Zero penalty.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                )
                Text("What got in the way?", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Lost motivation", "Low energy", "Overwhelmed", "Avoided it").forEach { opt ->
                        FilterChip(
                            selected = reason == opt,
                            onClick = { reason = opt },
                            label = { Text(opt) },
                        )
                    }
                }
                if (pendingTasks.isNotEmpty()) {
                    Text("Pick 1 restart step (shrunk to 15m):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    pendingTasks.take(3).forEach { task ->
                        FilterChip(
                            selected = anchorId == task.id,
                            onClick = { anchorId = task.id },
                            label = { Text(task.title.take(28)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onResolve(reason, anchorId) }) {
                Text("Restart Gently (+10 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Later") }
        },
    )
}
