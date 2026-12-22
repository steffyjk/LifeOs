package com.steffy.reclaim.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.steffy.reclaim.domain.EnergyLevel
import com.steffy.reclaim.domain.GeneratedPlan
import com.steffy.reclaim.domain.MentorTone
import com.steffy.reclaim.domain.MirrorAnswer
import com.steffy.reclaim.domain.ReclaimTask
import com.steffy.reclaim.domain.ThemeMode
import com.steffy.reclaim.feature.progress.WeightTrackingScreen
import com.steffy.reclaim.feature.settings.ProfileGoalsScreen
import com.steffy.reclaim.feature.v1.GoalsScreen
import com.steffy.reclaim.feature.v1.InsightsScreen
import com.steffy.reclaim.feature.v1.MeScreen
import com.steffy.reclaim.feature.v1.TodayScreen
import com.steffy.reclaim.profile.ProfileDraft
import com.steffy.reclaim.profile.ProfileUiState
import com.steffy.reclaim.reclaim.ReclaimUiState
import com.steffy.reclaim.weight.WeightTrackingUiState

@Composable
fun ReclaimNavGraph(
    selectedScreen: Screen,
    onScreenSelected: (Screen) -> Unit,
    reclaimUiState: ReclaimUiState,
    selectedGoalId: String?,
    onSelectGoal: (String?) -> Unit,
    snackbarHostState: SnackbarHostState,
    onSelectEnergy: (EnergyLevel?) -> Unit,
    onCompleteTask: (ReclaimTask) -> Unit,
    onUndoTask: (String) -> Unit,
    onMarkMissed: (String) -> Unit,
    onShrinkTask: (String) -> Unit,
    onMoveTomorrow: (String) -> Unit,
    onToggleZeroDay: (Boolean) -> Unit,
    onAddTask: (goalId: String, title: String, why: String, gp: Int, delta: Double, duration: Int, energy: EnergyLevel) -> Unit,
    onApplyPlan: (GeneratedPlan, Boolean) -> Unit,
    onLogMetric: (goalId: String, newValue: Double) -> Unit,
    onTogglePauseGoal: (String) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onSaveMirror: (MirrorAnswer, String) -> Unit,
    onResolveComeback: (reason: String, anchorTaskId: String?) -> Unit,
    onSimulateAbsence: () -> Unit,
    onSetTone: (MentorTone) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetCapacity: (Int, Int) -> Unit,
    remindersEnabled: Boolean,
    hideLockScreenText: Boolean,
    onToggleReminders: (Boolean) -> Unit,
    onToggleHideLockScreen: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onExportJson: () -> Unit,
    profileUiState: ProfileUiState,
    onEditProfile: () -> Unit,
    onDraftChange: (ProfileDraft) -> Unit,
    onSaveProfile: () -> Unit,
    onCancelProfile: () -> Unit,
    isWeightTracking: Boolean,
    onOpenWeightTracking: () -> Unit,
    onCloseWeightTracking: () -> Unit,
    weightUiState: WeightTrackingUiState,
    onWeightInputChange: (String) -> Unit,
    onSaveWeight: () -> Unit,
    onEditWeightEntry: (String) -> Unit,
    onReturnToTodayWeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentDestination = when {
        profileUiState.draft != null -> "profile_editor"
        isWeightTracking -> "weight_tracking"
        else -> selectedScreen.name
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (contentDestination != "profile_editor" && contentDestination != "weight_tracking") {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Screen.entries.forEach { screen ->
                        NavigationBarItem(
                            selected = selectedScreen == screen,
                            onClick = { onScreenSelected(screen) },
                            icon = {
                                Icon(
                                    imageVector = screen.icon,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(screen.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { contentPadding ->
        AnimatedContent(
            targetState = contentDestination,
            modifier = Modifier.padding(contentPadding),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "destination_transition",
        ) { destination ->
            when (destination) {
                "profile_editor" -> profileUiState.draft?.let { draft ->
                    ProfileGoalsScreen(
                        draft = draft,
                        validationIssues = profileUiState.validationIssues,
                        isSaving = profileUiState.isSaving,
                        persistenceError = profileUiState.persistenceError,
                        onDraftChange = onDraftChange,
                        onSave = onSaveProfile,
                        onCancel = onCancelProfile,
                    )
                }
                "weight_tracking" -> WeightTrackingScreen(
                    state = weightUiState,
                    onInputChange = onWeightInputChange,
                    onSave = onSaveWeight,
                    onEditEntry = onEditWeightEntry,
                    onReturnToToday = onReturnToTodayWeight,
                    onBack = onCloseWeightTracking,
                )
                Screen.Today.name -> TodayScreen(
                    state = reclaimUiState,
                    onSelectEnergy = onSelectEnergy,
                    onCompleteTask = onCompleteTask,
                    onUndoTask = onUndoTask,
                    onMarkMissed = onMarkMissed,
                    onShrinkTask = onShrinkTask,
                    onMoveTomorrow = onMoveTomorrow,
                    onToggleZeroDay = onToggleZeroDay,
                    onAddTask = onAddTask,
                    onSaveMirror = onSaveMirror,
                    onResolveComeback = onResolveComeback,
                    onOpenGoal = { goalId ->
                        onSelectGoal(goalId)
                        onScreenSelected(Screen.Goals)
                    },
                )
                Screen.Goals.name -> GoalsScreen(
                    state = reclaimUiState,
                    selectedGoalId = selectedGoalId,
                    onSelectGoal = onSelectGoal,
                    onApplyPlan = onApplyPlan,
                    onCompleteTask = onCompleteTask,
                    onUndoTask = onUndoTask,
                    onAddTask = onAddTask,
                    onLogMetric = onLogMetric,
                    onTogglePauseGoal = onTogglePauseGoal,
                    onDeleteGoal = onDeleteGoal,
                    onOpenWeightTracker = onOpenWeightTracking,
                )
                Screen.Insights.name -> InsightsScreen(state = reclaimUiState)
                Screen.Me.name -> MeScreen(
                    state = reclaimUiState,
                    remindersEnabled = remindersEnabled,
                    hideLockScreenText = hideLockScreenText,
                    onToggleReminders = onToggleReminders,
                    onToggleHideLockScreen = onToggleHideLockScreen,
                    onSendTestReminder = onSendTestReminder,
                    onSetTone = onSetTone,
                    onSetTheme = onSetTheme,
                    onSetCapacity = onSetCapacity,
                    onSimulateAbsence = onSimulateAbsence,
                    onEditWeightProfile = onEditProfile,
                    onExportJson = onExportJson,
                )
            }
        }
    }
}
