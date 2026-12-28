package com.steffy.reclaim.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.steffy.reclaim.coach.HealthCoachUiState
import com.steffy.reclaim.coach.OnboardingStep
import com.steffy.reclaim.core.ui.ReclaimPastelBackdrop
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.HealthOnboardingDraft
import com.steffy.reclaim.feature.coach.CoachHabitsScreen
import com.steffy.reclaim.feature.coach.CoachHealthScreen
import com.steffy.reclaim.feature.coach.CoachHomeScreen
import com.steffy.reclaim.feature.coach.CoachSleepAndCheckInScreen
import com.steffy.reclaim.feature.coach.CoachWeightHistoryScreen
import com.steffy.reclaim.feature.coach.HealthOnboardingFlow
import com.steffy.reclaim.feature.coach.MentorCoachChatScreen
import com.steffy.reclaim.ui.theme.PastelBotNavBg
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelPurpleStart

@Composable
fun ReclaimNavGraph(
    selectedScreen: Screen,
    onScreenSelected: (Screen) -> Unit,
    coachUiState: HealthCoachUiState,
    snackbarHostState: SnackbarHostState,
    remindersEnabled: Boolean,
    hideLockScreenText: Boolean,
    onToggleHideLockScreen: (Boolean) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onExportJson: () -> Unit,
    onStartWelcome: () -> Unit,
    onDraftChange: (HealthOnboardingDraft) -> Unit,
    onProceedFromBody: () -> Unit,
    onGeneratePlan: () -> Unit,
    onBackToStep: (OnboardingStep) -> Unit,
    onLockPlan: () -> Unit,
    onEditProfile: () -> Unit,
    onCancelEditProfile: () -> Unit,
    onAddSteps: (Int) -> Unit,
    onSetSteps: (Int) -> Unit,
    onAddWater: (Int) -> Unit,
    onToggleMeal: (Int) -> Unit,
    onSaveMealNote: (String) -> Unit,
    onToggleWorkout: () -> Unit,
    onToggleCutout: (CutoutRule) -> Unit,
    onLogSleep: (Double) -> Unit,
    onLogWeight: (Double) -> Unit,
    onUpdateWeightEntry: (String, Double) -> Unit,
    onSubmitNightCheckIn: (Int, String) -> Unit,
    onAskCoach: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showBottomBar = !coachUiState.isLoading && !coachUiState.isOnboardingOpen
    var showWeightHistory by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showWeightHistory) { showWeightHistory = false }

    ReclaimPastelBackdrop(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(containerColor = PastelBotNavBg) {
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
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PastelPurpleEnd,
                                    selectedTextColor = PastelPurpleEnd,
                                    unselectedIconColor = PastelMutedText,
                                    unselectedTextColor = PastelMutedText,
                                    indicatorColor = PastelPurpleStart.copy(alpha = 0.16f),
                                ),
                            )
                        }
                    }
                }
            },
        ) { contentPadding ->
            when {
                coachUiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = PastelPurpleEnd)
                    }
                }
                coachUiState.isOnboardingOpen -> {
                    HealthOnboardingFlow(
                        state = coachUiState,
                        canCancel = coachUiState.profile?.onboardingCompleted == true,
                        onStartWelcome = onStartWelcome,
                        onDraftChange = onDraftChange,
                        onProceedFromBody = onProceedFromBody,
                        onGeneratePlan = onGeneratePlan,
                        onBackToStep = onBackToStep,
                        onLockPlan = onLockPlan,
                        onCancelEdit = onCancelEditProfile,
                        modifier = Modifier.padding(contentPadding),
                    )
                }
                else -> if (showWeightHistory) {
                    CoachWeightHistoryScreen(
                        state = coachUiState,
                        onBack = { showWeightHistory = false },
                        onLogWeight = onLogWeight,
                        onUpdateWeightEntry = onUpdateWeightEntry,
                        modifier = Modifier.padding(contentPadding),
                    )
                } else {
                    AnimatedContent(
                        targetState = selectedScreen,
                        modifier = Modifier.padding(contentPadding),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "coach_screen_transition",
                    ) { screen ->
                        when (screen) {
                            Screen.Home -> CoachHomeScreen(
                                state = coachUiState,
                                onAddSteps = onAddSteps,
                                onAddWater = onAddWater,
                                onToggleMeal = onToggleMeal,
                                onToggleWorkout = onToggleWorkout,
                                onToggleCutout = onToggleCutout,
                                onOpenHabits = { onScreenSelected(Screen.Habits) },
                                onOpenHealth = { onScreenSelected(Screen.Health) },
                                onOpenSleepAndCheckIn = { onScreenSelected(Screen.Sleep) },
                                onOpenCoach = { onScreenSelected(Screen.Coach) },
                            )
                            Screen.Habits -> CoachHabitsScreen(
                                state = coachUiState,
                                onAddWater = onAddWater,
                                onAddSteps = onAddSteps,
                                onSetSteps = onSetSteps,
                                onToggleMeal = onToggleMeal,
                                onToggleWorkout = onToggleWorkout,
                                onToggleCutout = onToggleCutout,
                                onOpenSleep = { onScreenSelected(Screen.Sleep) },
                            )
                            Screen.Health -> CoachHealthScreen(
                                state = coachUiState,
                                onAddWater = onAddWater,
                                onToggleMeal = onToggleMeal,
                                onSaveMealNote = onSaveMealNote,
                                onLogWeight = onLogWeight,
                                onOpenWeightHistory = { showWeightHistory = true },
                            )
                            Screen.Coach -> MentorCoachChatScreen(
                                state = coachUiState,
                                remindersEnabled = remindersEnabled,
                                hideLockScreenText = hideLockScreenText,
                                onAskCoach = onAskCoach,
                                onToggleReminders = onToggleReminders,
                                onToggleHideLockScreen = onToggleHideLockScreen,
                                onSendTestReminder = onSendTestReminder,
                                onEditProfile = onEditProfile,
                                onExportJson = onExportJson,
                            )
                            Screen.Sleep -> CoachSleepAndCheckInScreen(
                                state = coachUiState,
                                onLogSleep = onLogSleep,
                                onSubmitCheckIn = onSubmitNightCheckIn,
                            )
                        }
                    }
                }
            }
        }
    }
}
