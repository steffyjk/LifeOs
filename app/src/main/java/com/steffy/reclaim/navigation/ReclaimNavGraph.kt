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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.steffy.reclaim.coach.HealthCoachUiState
import com.steffy.reclaim.coach.OnboardingStep
import com.steffy.reclaim.core.ui.ReclaimPastelBackdrop
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.FoodItem
import com.steffy.reclaim.domain.HealthOnboardingDraft
import com.steffy.reclaim.domain.WorkoutCategory
import com.steffy.reclaim.domain.WorkoutTemplate
import com.steffy.reclaim.feature.analytics.AnalyticsInsightsScreen
import com.steffy.reclaim.feature.analytics.AnalyticsUiState
import com.steffy.reclaim.feature.coach.CoachHabitsScreen
import com.steffy.reclaim.feature.coach.CoachHealthScreen
import com.steffy.reclaim.feature.coach.CoachHomeScreen
import com.steffy.reclaim.feature.coach.CoachSleepAndCheckInScreen
import com.steffy.reclaim.feature.coach.CoachWeightHistoryScreen
import com.steffy.reclaim.feature.coach.HealthOnboardingFlow
import com.steffy.reclaim.feature.coach.MentorCoachChatScreen
import com.steffy.reclaim.feature.coach.mealSlotLabels
import com.steffy.reclaim.feature.nutrition.FoodDiaryScreen
import com.steffy.reclaim.feature.nutrition.NutritionUiState
import com.steffy.reclaim.feature.settings.BackupUiState
import com.steffy.reclaim.feature.settings.PrivacyBackupScreen
import com.steffy.reclaim.feature.workouts.WorkoutLibraryScreen
import com.steffy.reclaim.feature.workouts.WorkoutSessionScreen
import com.steffy.reclaim.feature.workouts.WorkoutUiState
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
    onClearCoachChat: () -> Unit,
    onApplyRecalibration: () -> Unit,
    detailRoute: Route?,
    onOpenRoute: (Route) -> Unit,
    onCloseRoute: () -> Unit,
    workoutState: WorkoutUiState,
    onSelectWorkoutCategory: (WorkoutCategory?) -> Unit,
    onSelectWorkoutTemplate: (WorkoutTemplate) -> Unit,
    onWorkoutStartSession: () -> Unit,
    onWorkoutSwap: () -> Unit,
    onWorkoutCancel: () -> Unit,
    onWorkoutComplete: () -> Unit,
    onAddCustomWorkout: (String, WorkoutCategory, Int, String) -> Unit,
    nutritionState: NutritionUiState,
    onSetNutritionDay: (Long) -> Unit,
    onFoodSearch: (String) -> Unit,
    onSelectFoodSlot: (Int) -> Unit,
    onAddFood: (FoodItem, Double) -> Unit,
    onRemoveFoodEntry: (String) -> Unit,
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
    analyticsState: AnalyticsUiState,
    backupState: BackupUiState,
    themeChoice: String,
    onExportEncrypted: (String) -> Unit,
    onImportRequested: (String) -> Unit,
    onWipeRequested: () -> Unit,
    onThemeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showBottomBar = !coachUiState.isLoading && !coachUiState.isOnboardingOpen && detailRoute == null
    BackHandler(enabled = detailRoute != null) { onCloseRoute() }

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
                detailRoute != null -> {
                    when (detailRoute) {
                        is Route.WeightHistory -> CoachWeightHistoryScreen(
                            state = coachUiState,
                            onBack = onCloseRoute,
                            onLogWeight = onLogWeight,
                            onUpdateWeightEntry = onUpdateWeightEntry,
                            modifier = Modifier.padding(contentPadding),
                        )
                        is Route.WorkoutLibrary -> WorkoutLibraryScreen(
                            state = workoutState,
                            onBack = onCloseRoute,
                            onSelectCategory = onSelectWorkoutCategory,
                            onSelectTemplate = onSelectWorkoutTemplate,
                            onStartTemplate = { template ->
                                onSelectWorkoutTemplate(template)
                                onWorkoutStartSession()
                                onOpenRoute(Route.WorkoutSession(template.id))
                            },
                            onAddCustom = onAddCustomWorkout,
                            modifier = Modifier.padding(contentPadding),
                        )
                        is Route.WorkoutSession -> {
                            val template = workoutState.templates.firstOrNull { it.id == detailRoute.templateId }
                                ?: workoutState.selectedTemplate
                            if (template != null) {
                                WorkoutSessionScreen(
                                    template = template,
                                    state = workoutState,
                                    onBack = { onWorkoutCancel(); onCloseRoute() },
                                    onStart = onWorkoutStartSession,
                                    onSwap = onWorkoutSwap,
                                    onComplete = onWorkoutComplete,
                                    modifier = Modifier.padding(contentPadding),
                                )
                            }
                        }
                        is Route.FoodDiary -> FoodDiaryScreen(
                            state = nutritionState,
                            targetCalories = coachUiState.profile?.dailyCalories ?: 1800,
                            targetProteinG = coachUiState.profile?.dailyProteinG ?: 100,
                            dietaryLabel = coachUiState.profile?.dietType?.label ?: "Balanced",
                            sex = coachUiState.profile?.sex ?: com.steffy.reclaim.domain.BiologicalSex.MALE,
                            mealSlotLabels = coachUiState.profile?.let { mealSlotLabels(it.mealPattern) }
                                ?: listOf("Meal 1", "Meal 2", "Meal 3"),
                            onBack = onCloseRoute,
                            onSearch = onFoodSearch,
                            onSelectSlot = onSelectFoodSlot,
                            onAddFood = onAddFood,
                            onRemoveEntry = onRemoveFoodEntry,
                            onRepeatYesterday = onRepeatYesterday,
                            onAddCustomFood = onAddCustomFood,
                            modifier = Modifier.padding(contentPadding),
                        )
                        is Route.AnalyticsInsights -> AnalyticsInsightsScreen(
                            state = analyticsState,
                            onBack = onCloseRoute,
                            modifier = Modifier.padding(contentPadding),
                        )
                        is Route.PrivacyBackup -> PrivacyBackupScreen(
                            state = backupState,
                            themeChoice = themeChoice,
                            onBack = onCloseRoute,
                            onExportJson = onExportJson,
                            onExportEncrypted = onExportEncrypted,
                            onImportRequested = onImportRequested,
                            onWipeRequested = onWipeRequested,
                            onThemeSelected = onThemeSelected,
                            modifier = Modifier.padding(contentPadding),
                        )
                        is Route.DailyPlanner -> onCloseRoute()
                        is Route.Tabs -> onCloseRoute()
                    }
                }
                else -> {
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
                                onOpenWorkouts = { onOpenRoute(Route.WorkoutLibrary()) },
                                onOpenFoodDiary = {
                                    onSetNutritionDay(coachUiState.todayEpochDay)
                                    onOpenRoute(Route.FoodDiary(coachUiState.todayEpochDay))
                                },
                                onOpenAnalytics = { onOpenRoute(Route.AnalyticsInsights()) },
                                onApplyRecalibration = onApplyRecalibration,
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
                                onOpenWorkouts = { onOpenRoute(Route.WorkoutLibrary()) },
                            )
                            Screen.Health -> CoachHealthScreen(
                                state = coachUiState,
                                onAddWater = onAddWater,
                                onToggleMeal = onToggleMeal,
                                onSaveMealNote = onSaveMealNote,
                                onLogWeight = onLogWeight,
                                onOpenWeightHistory = { onOpenRoute(Route.WeightHistory()) },
                                onOpenFoodDiary = {
                                    onSetNutritionDay(coachUiState.todayEpochDay)
                                    onOpenRoute(Route.FoodDiary(coachUiState.todayEpochDay))
                                },
                                onOpenAnalytics = { onOpenRoute(Route.AnalyticsInsights()) },
                                onApplyRecalibration = onApplyRecalibration,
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
                                onOpenAnalytics = { onOpenRoute(Route.AnalyticsInsights()) },
                                onOpenWorkouts = { onOpenRoute(Route.WorkoutLibrary()) },
                                onOpenFoodDiary = {
                                    onSetNutritionDay(coachUiState.todayEpochDay)
                                    onOpenRoute(Route.FoodDiary(coachUiState.todayEpochDay))
                                },
                                onOpenPrivacyBackup = { onOpenRoute(Route.PrivacyBackup()) },
                                onClearChat = onClearCoachChat,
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

