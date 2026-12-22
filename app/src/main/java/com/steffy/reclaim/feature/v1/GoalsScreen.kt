package com.steffy.reclaim.feature.v1

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.core.ui.PillarPill
import com.steffy.reclaim.core.ui.ProgressRing
import com.steffy.reclaim.domain.EnergyLevel
import com.steffy.reclaim.domain.GeneratedPlan
import com.steffy.reclaim.domain.Pillar
import com.steffy.reclaim.domain.PlanEngine
import com.steffy.reclaim.domain.PlanInput
import com.steffy.reclaim.domain.PlanTemplateId
import com.steffy.reclaim.domain.ReclaimTask
import com.steffy.reclaim.domain.TaskStatus
import com.steffy.reclaim.reclaim.ReclaimUiState
import com.steffy.reclaim.ui.theme.pillarColor

@Composable
fun GoalsScreen(
    state: ReclaimUiState,
    selectedGoalId: String?,
    onSelectGoal: (String?) -> Unit,
    onApplyPlan: (GeneratedPlan, Boolean) -> Unit,
    onCompleteTask: (ReclaimTask) -> Unit,
    onUndoTask: (String) -> Unit,
    onAddTask: (goalId: String, title: String, why: String, gp: Int, delta: Double, duration: Int, energy: EnergyLevel) -> Unit,
    onLogMetric: (goalId: String, newValue: Double) -> Unit,
    onOpenWeightTracker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPillar by remember { mutableStateOf<Pillar?>(null) }
    var showPlanBuilder by remember { mutableStateOf(false) }

    val selectedStanding = remember(selectedGoalId, state.insights.goalStandings) {
        selectedGoalId?.let { id -> state.insights.goalStandings.firstOrNull { it.goal.id == id } }
    }

    if (selectedStanding != null) {
        GoalDetailView(
            standing = selectedStanding,
            linkedTasks = state.tasks.filter { it.goalId == selectedStanding.goal.id },
            allGoals = state.goals,
            onBack = { onSelectGoal(null) },
            onToggleTask = { task ->
                if (task.status == TaskStatus.DONE) onUndoTask(task.id) else onCompleteTask(task)
            },
            onAddTask = onAddTask,
            onLogMetric = { v -> onLogMetric(selectedStanding.goal.id, v) },
            onOpenWeightTracker = onOpenWeightTracker,
            modifier = modifier,
        )
    } else {
        val standings = state.insights.goalStandings.filter {
            selectedPillar == null || it.goal.pillar == selectedPillar
        }
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Goals & Plans", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "4 pillars connected live to daily tasks & GP.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(onClick = { showPlanBuilder = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Plan", modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedPillar == null,
                        onClick = { selectedPillar = null },
                        label = { Text("All") },
                    )
                    Pillar.entries.forEach { pillar ->
                        FilterChip(
                            selected = selectedPillar == pillar,
                            onClick = { selectedPillar = if (selectedPillar == pillar) null else pillar },
                            label = { Text(pillar.label) },
                        )
                    }
                }
            }

            items(standings, key = { it.goal.id }) { st ->
                val accent = pillarColor(st.goal.pillar)
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectGoal(st.goal.id) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        ProgressRing(
                            progress = st.progressFraction,
                            color = accent,
                            centerText = "${st.progressPercent}%",
                            size = 62.dp,
                            strokeWidth = 6.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${st.goal.pillar.label.uppercase()} · LV ${st.goal.level}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                                Text(
                                    text = "${st.goal.gp} GP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Text(st.goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "${st.goal.formatValue(st.goal.currentValue)} / ${st.goal.formatValue(st.goal.targetValue)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${st.status.label} · ${st.daysLeft}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showPlanBuilder) {
        PlanBuilderDialog(
            todayEpochDay = state.todayEpochDay,
            onDismiss = { showPlanBuilder = false },
            onApprove = { plan, addToday ->
                onApplyPlan(plan, addToday)
                showPlanBuilder = false
            },
        )
    }
}

@Composable
private fun GoalDetailView(
    standing: com.steffy.reclaim.domain.GoalStanding,
    linkedTasks: List<ReclaimTask>,
    allGoals: List<com.steffy.reclaim.domain.Goal>,
    onBack: () -> Unit,
    onToggleTask: (ReclaimTask) -> Unit,
    onAddTask: (goalId: String, title: String, why: String, gp: Int, delta: Double, duration: Int, energy: EnergyLevel) -> Unit,
    onLogMetric: (Double) -> Unit,
    onOpenWeightTracker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val g = standing.goal
    val accent = pillarColor(g.pillar)
    var metricText by remember(g.id, g.currentValue) { mutableStateOf(g.currentValue.toString()) }
    var showAddTask by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Goals")
                }
                Text("Goals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                PillarPill(g.pillar)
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ProgressRing(standing.progressFraction, accent, "${standing.progressPercent}%", size = 76.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(g.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text(g.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${g.gp} / ${g.targetGp} GP · ${standing.daysLeft}d left · ${standing.status.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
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
                        "LOG REAL METRIC (${g.unit.uppercase()})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = metricText,
                            onValueChange = { metricText = it },
                            singleLine = true,
                            label = { Text("Current (${g.unit})") },
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { metricText.toDoubleOrNull()?.let(onLogMetric) },
                        ) {
                            Text("Save")
                        }
                    }
                    if (g.pillar == Pillar.HEALTH) {
                        OutlinedButton(onClick = onOpenWeightTracker, modifier = Modifier.fillMaxWidth()) {
                            Text("Open Full Weight History & Chart")
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "LINKED TASKS (${linkedTasks.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { showAddTask = true }) {
                    Text("+ Add Task")
                }
            }
        }
        items(linkedTasks, key = { it.id }) { task ->
            val isDone = task.status == TaskStatus.DONE
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onToggleTask(task) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (isDone) accent else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (isDone) TextDecoration.LineThrough else null,
                        )
                    }
                    Text(
                        "+${task.gpReward} GP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }

    if (showAddTask) {
        AddTaskDialog(
            goals = allGoals,
            initialGoalId = g.id,
            onDismiss = { showAddTask = false },
            onConfirm = { gid, title, why, gp, delta, dur, energy ->
                onAddTask(gid, title, why, gp, delta, dur, energy)
                showAddTask = false
            },
        )
    }
}

@Composable
private fun PlanBuilderDialog(
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onApprove: (GeneratedPlan, Boolean) -> Unit,
) {
    var template by remember { mutableStateOf(PlanTemplateId.WEIGHT_LOSS) }
    var title by remember { mutableStateOf(PlanTemplateId.WEIGHT_LOSS.title) }
    var curText by remember { mutableStateOf("78") }
    var tgtText by remember { mutableStateOf("70") }
    var weeks by remember { mutableIntStateOf(12) }
    var dailyMinutes by remember { mutableIntStateOf(25) }
    var addToday by remember { mutableStateOf(true) }

    val preview = remember(template, title, curText, tgtText, weeks, dailyMinutes, todayEpochDay) {
        PlanEngine.preview(
            PlanInput(
                templateId = template,
                title = title,
                currentValue = curText.toDoubleOrNull() ?: 78.0,
                targetValue = tgtText.toDoubleOrNull() ?: 70.0,
                weeks = weeks,
                dailyMinutes = dailyMinutes,
            ),
            todayEpochDay = todayEpochDay,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Build Plan From Your Inputs") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlanTemplateId.entries.forEach { tpl ->
                        FilterChip(
                            selected = template == tpl,
                            onClick = {
                                template = tpl
                                title = tpl.title
                                when (tpl) {
                                    PlanTemplateId.WEIGHT_LOSS -> { curText = "78"; tgtText = "70"; weeks = 12 }
                                    PlanTemplateId.WEIGHT_GAIN -> { curText = "58"; tgtText = "64"; weeks = 14 }
                                    PlanTemplateId.EMERGENCY_BUFFER -> { curText = "0"; tgtText = "15000"; weeks = 16 }
                                    PlanTemplateId.JOB_SEARCH -> { curText = "0"; tgtText = "30"; weeks = 8 }
                                    PlanTemplateId.LIFE_RESET -> { curText = "0"; tgtText = "30"; weeks = 6 }
                                    PlanTemplateId.RELATIONSHIPS -> { curText = "0"; tgtText = "20"; weeks = 8 }
                                }
                            },
                            label = { Text(tpl.title) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = curText,
                        onValueChange = { curText = it },
                        label = { Text("Now (${template.unit})") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = tgtText,
                        onValueChange = { tgtText = it },
                        label = { Text("Target (${template.unit})") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Timeline: $weeks weeks · Pace: ${preview.paceLabel}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(
                    value = weeks.toFloat(),
                    onValueChange = { weeks = it.toInt() },
                    valueRange = 4f..32f,
                )
                preview.warning?.let { warn ->
                    Text(warn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    preview.recommendedWeeks?.let { rec ->
                        OutlinedButton(onClick = { weeks = rec }) {
                            Text("Use Safer ${rec}-Week Pace")
                        }
                    }
                }
                preview.disclaimer?.let { d ->
                    Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = addToday, onCheckedChange = { addToday = it })
                    Text("Add ${preview.starterTasks.size} starter task(s) to Today", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApprove(preview, addToday) }) {
                Text("Launch Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
