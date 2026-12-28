package com.steffy.reclaim

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.steffy.reclaim.coach.HealthCoachViewModel
import com.steffy.reclaim.coach.HealthCoachViewModelFactory
import com.steffy.reclaim.data.coach.PreferencesStore
import com.steffy.reclaim.domain.CoachActivityLevel
import com.steffy.reclaim.domain.JointFilter
import com.steffy.reclaim.domain.NutritionEstimatorEngine
import com.steffy.reclaim.domain.ThemeMode
import com.steffy.reclaim.feature.analytics.AnalyticsViewModel
import com.steffy.reclaim.feature.analytics.AnalyticsViewModelFactory
import com.steffy.reclaim.feature.nutrition.NutritionViewModel
import com.steffy.reclaim.feature.nutrition.NutritionViewModelFactory
import com.steffy.reclaim.feature.settings.BackupViewModel
import com.steffy.reclaim.feature.settings.BackupViewModelFactory
import com.steffy.reclaim.feature.workouts.WorkoutViewModel
import com.steffy.reclaim.feature.workouts.WorkoutViewModelFactory
import com.steffy.reclaim.navigation.ReclaimNavGraph
import com.steffy.reclaim.navigation.Route
import com.steffy.reclaim.navigation.Screen
import com.steffy.reclaim.notifications.ReclaimReminderScheduler
import com.steffy.reclaim.notifications.ReminderKind
import com.steffy.reclaim.profile.ProfileDates
import com.steffy.reclaim.ui.theme.ReclaimTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var coachViewModelRef: HealthCoachViewModel? = null

    override fun onResume() {
        super.onResume()
        coachViewModelRef?.refreshToday()
        lifecycleScope.launch(Dispatchers.IO) {
            ReclaimReminderScheduler.recordAppOpened(applicationContext)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch(Dispatchers.IO) {
            ReclaimReminderScheduler.recordAppOpened(applicationContext)
        }

        val app = application as ReclaimApplication
        val container = app.container
        val profileProvider = { coachViewModelRef?.uiState?.value?.profile }
        val todayProvider = { coachViewModelRef?.uiState?.value?.todayEpochDay ?: ProfileDates.todayEpochDay() }

        val coachViewModel = ViewModelProvider(
            this,
            HealthCoachViewModelFactory(
                container.healthCoachRepository,
                container.coachChatRepository,
                container.analyticsRepository,
            ),
        )[HealthCoachViewModel::class.java]
        coachViewModelRef = coachViewModel

        val workoutViewModel = ViewModelProvider(
            this,
            WorkoutViewModelFactory(
                repository = container.workoutRepository,
                jointFilterProvider = { profileProvider()?.jointFilter ?: JointFilter.STANDARD },
                activityLevelProvider = { profileProvider()?.activityLevel ?: CoachActivityLevel.LIGHT },
                todayEpochDayProvider = todayProvider,
            ),
        )[WorkoutViewModel::class.java]

        val nutritionViewModel = ViewModelProvider(
            this,
            NutritionViewModelFactory(
                repository = container.nutritionRepository,
                dietPreferenceNameProvider = {
                    profileProvider()?.let { NutritionEstimatorEngine.dietFilterFor(it.dietType) }
                },
            ),
        )[NutritionViewModel::class.java]

        val analyticsViewModel = ViewModelProvider(
            this,
            AnalyticsViewModelFactory(
                analyticsRepository = container.analyticsRepository,
                coachRepository = container.healthCoachRepository,
                todayEpochDayProvider = todayProvider,
            ),
        )[AnalyticsViewModel::class.java]

        val reseedAndRefresh: () -> Unit = {
            coachViewModel.refreshToday()
            lifecycleScope.launch(Dispatchers.IO) {
                container.workoutRepository.ensureCatalogSeeded()
                container.nutritionRepository.ensureCatalogSeeded()
            }
        }

        val backupViewModel = ViewModelProvider(
            this,
            BackupViewModelFactory(container.backupRepository, reseedAndRefresh),
        )[BackupViewModel::class.java]

        setContent {
            val coachUiState by coachViewModel.uiState.collectAsStateWithLifecycle()
            val workoutState by workoutViewModel.uiState.collectAsStateWithLifecycle()
            val nutritionState by nutritionViewModel.uiState.collectAsStateWithLifecycle()
            val analyticsState by analyticsViewModel.uiState.collectAsStateWithLifecycle()
            val backupState by backupViewModel.uiState.collectAsStateWithLifecycle()
            val themePref by container.preferences.observeThemeMode()
                .collectAsStateWithLifecycle(initialValue = container.preferences.readThemeMode())

            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val initialConfig = remember { ReclaimReminderScheduler.loadConfig(this@MainActivity) }
            var remindersEnabled by remember { mutableStateOf(initialConfig.enabled) }
            var hideLockScreenText by remember { mutableStateOf(initialConfig.hideLockScreenText) }
            var pendingTestSend by remember { mutableStateOf(false) }
            var detailRoute by remember { mutableStateOf<Route?>(null) }
            var pendingExportContent by remember { mutableStateOf("") }
            var pendingImportPassphrase by remember { mutableStateOf("") }

            LaunchedEffect(Unit) {
                while (true) {
                    delay(60_000L)
                    coachViewModel.refreshToday()
                }
            }

            // Keep reminders honest: wake + 30m, sleep - 60m, CoachStyle, gated on onboarding.
            val profile = coachUiState.profile
            val submittedAt = coachUiState.todayLog.submittedAt
            LaunchedEffect(profile?.wakeTime, profile?.sleepTime, profile?.coachStyle, profile?.onboardingCompleted) {
                if (profile != null) {
                    ReclaimReminderScheduler.syncFromProfile(
                        context = applicationContext,
                        wakeTime = profile.wakeTime,
                        sleepTime = profile.sleepTime,
                        coachStyle = profile.coachStyle,
                        onboardingCompleted = profile.onboardingCompleted,
                    )
                }
            }
            LaunchedEffect(submittedAt, coachUiState.todayLog.epochDay) {
                ReclaimReminderScheduler.setDaySubmitted(
                    context = applicationContext,
                    epochDay = coachUiState.todayLog.epochDay,
                    submitted = submittedAt != null,
                )
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) {
                    ReclaimReminderScheduler.scheduleAll(this@MainActivity)
                    if (pendingTestSend) {
                        ReclaimReminderScheduler.postNotification(this@MainActivity, ReminderKind.MORNING)
                        pendingTestSend = false
                    }
                } else {
                    pendingTestSend = false
                    scope.launch {
                        snackbarHostState.showSnackbar("Notification permission denied — enable it in Android settings.")
                    }
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                val content = pendingExportContent
                scope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            val stream = contentResolver.openOutputStream(uri)
                                ?: error("Cannot open backup file")
                            stream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                        }
                    }
                    snackbarHostState.showSnackbar(
                        if (result.isSuccess) "Offline backup saved." else "Could not save backup.",
                    )
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val raw = runCatching {
                        withContext(Dispatchers.IO) {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        }
                    }.getOrNull()
                    if (raw == null) {
                        snackbarHostState.showSnackbar("Could not read that backup file.")
                    } else {
                        backupViewModel.importJson(raw, pendingImportPassphrase)
                    }
                }
            }

            val resolvedThemeMode = when (themePref) {
                PreferencesStore.THEME_EVENING_LAVENDER -> ThemeMode.EVENING_LAVENDER
                PreferencesStore.THEME_SYSTEM ->
                    if (isSystemInDarkTheme()) ThemeMode.EVENING_LAVENDER else ThemeMode.DAYLIGHT
                else -> ThemeMode.DAYLIGHT
            }

            ReclaimTheme(themeMode = resolvedThemeMode) {
                var selectedScreen by rememberSaveable { mutableStateOf(Screen.Home) }

                BackHandler(
                    enabled = detailRoute == null &&
                        ((coachUiState.isOnboardingOpen && coachUiState.profile?.onboardingCompleted == true) ||
                            (!coachUiState.isOnboardingOpen && selectedScreen != Screen.Home)),
                ) {
                    when {
                        coachUiState.isOnboardingOpen -> coachViewModel.cancelEditProfile()
                        else -> selectedScreen = Screen.Home
                    }
                }

                val startBackupExport: (Boolean, String) -> Unit = { encrypted, passphrase ->
                    val action: (Result<String>) -> Unit = { result ->
                        result.onSuccess { content ->
                            pendingExportContent = content
                            val suffix = if (encrypted) "lifeos" else "json"
                            val fileName = "lifeos-backup-${ProfileDates.formatEpochDay(ProfileDates.todayEpochDay())}.$suffix"
                            exportLauncher.launch(fileName)
                        }
                    }
                    if (encrypted) {
                        backupViewModel.prepareEncryptedExport(passphrase, action)
                    } else {
                        backupViewModel.prepareJsonExport(action)
                    }
                }

                ReclaimNavGraph(
                    selectedScreen = selectedScreen,
                    onScreenSelected = { selectedScreen = it },
                    coachUiState = coachUiState,
                    snackbarHostState = snackbarHostState,
                    remindersEnabled = remindersEnabled,
                    hideLockScreenText = hideLockScreenText,
                    onToggleHideLockScreen = { hidden ->
                        hideLockScreenText = hidden
                        ReclaimReminderScheduler.savePreferences(
                            context = this@MainActivity,
                            hideLockScreenText = hidden,
                        )
                    },
                    onToggleReminders = { enabled ->
                        remindersEnabled = enabled
                        ReclaimReminderScheduler.savePreferences(this@MainActivity, enabled = enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReclaimReminderScheduler.hasNotificationPermission(this@MainActivity)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onSendTestReminder = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReclaimReminderScheduler.hasNotificationPermission(this@MainActivity)
                        ) {
                            pendingTestSend = true
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ReclaimReminderScheduler.postNotification(this@MainActivity, ReminderKind.MORNING)
                            scope.launch {
                                snackbarHostState.showSnackbar("Test notification sent.")
                            }
                        }
                    },
                    onExportJson = { startBackupExport(false, "") },
                    onStartWelcome = coachViewModel::startOnboardingFromWelcome,
                    onDraftChange = coachViewModel::updateDraft,
                    onProceedFromBody = coachViewModel::proceedFromBodyStep,
                    onGeneratePlan = coachViewModel::generatePlanPreview,
                    onBackToStep = coachViewModel::goToStep,
                    onLockPlan = coachViewModel::lockPlanAndStart,
                    onEditProfile = coachViewModel::openEditProfile,
                    onCancelEditProfile = coachViewModel::cancelEditProfile,
                    onAddSteps = { delta ->
                        coachViewModel.addSteps(delta)
                        if (delta > 0) {
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Steps logged (+${delta}).",
                                    actionLabel = "Undo",
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    coachViewModel.addSteps(-delta)
                                }
                            }
                        }
                    },
                    onSetSteps = coachViewModel::setSteps,
                    onAddWater = { delta ->
                        coachViewModel.addWater(delta)
                        if (delta > 0) {
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Water logged (+${delta} ml).",
                                    actionLabel = "Undo",
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    coachViewModel.addWater(-delta)
                                }
                            }
                        }
                    },
                    onToggleMeal = coachViewModel::toggleMeal,
                    onSaveMealNote = coachViewModel::saveMealNote,
                    onToggleWorkout = coachViewModel::toggleWorkout,
                    onToggleCutout = coachViewModel::toggleCutout,
                    onLogSleep = coachViewModel::logSleep,
                    onLogWeight = { kg ->
                        coachViewModel.logWeightKg(kg)
                        scope.launch {
                            snackbarHostState.showSnackbar("Weight saved (${String.format(java.util.Locale.US, "%.1f kg", kg)}).")
                        }
                    },
                    onUpdateWeightEntry = { id, kg ->
                        coachViewModel.updateWeightEntry(id, kg)
                        scope.launch { snackbarHostState.showSnackbar("Weight entry corrected.") }
                    },
                    onSubmitNightCheckIn = { mood, note ->
                        coachViewModel.submitNightCheckIn(mood, note)
                        scope.launch {
                            snackbarHostState.showSnackbar("Day submitted! Weekly & Monthly targets updated.")
                        }
                    },
                    onAskCoach = coachViewModel::askCoach,
                    onClearCoachChat = coachViewModel::clearCoachChat,
                    onApplyRecalibration = {
                        coachViewModel.applyAdaptiveSuggestion()
                        scope.launch { snackbarHostState.showSnackbar("Targets refreshed from your current weight.") }
                    },
                    detailRoute = detailRoute,
                    onOpenRoute = { detailRoute = it },
                    onCloseRoute = { detailRoute = null },
                    workoutState = workoutState,
                    onSelectWorkoutCategory = workoutViewModel::selectCategory,
                    onSelectWorkoutTemplate = workoutViewModel::selectTemplate,
                    onWorkoutStartSession = workoutViewModel::startSession,
                    onWorkoutSwap = workoutViewModel::swapExercise,
                    onWorkoutCancel = workoutViewModel::cancelSession,
                    onWorkoutComplete = {
                        workoutViewModel.completeSession { coachViewModel.markWorkoutDoneIfNeeded() }
                        scope.launch { snackbarHostState.showSnackbar("Workout saved. Nice movement today!") }
                    },
                    onAddCustomWorkout = workoutViewModel::addCustomTemplate,
                    nutritionState = nutritionState,
                    onSetNutritionDay = nutritionViewModel::setDay,
                    onFoodSearch = nutritionViewModel::setSearchQuery,
                    onSelectFoodSlot = nutritionViewModel::selectMealSlot,
                    onAddFood = { food, servings -> nutritionViewModel.addFood(food, servings) },
                    onRemoveFoodEntry = nutritionViewModel::removeEntry,
                    onRepeatYesterday = nutritionViewModel::repeatYesterday,
                    onAddCustomFood = nutritionViewModel::addCustomFood,
                    analyticsState = analyticsState,
                    backupState = backupState,
                    themeChoice = themePref,
                    onExportEncrypted = { passphrase -> startBackupExport(true, passphrase) },
                    onImportRequested = { passphrase ->
                        pendingImportPassphrase = passphrase
                        importLauncher.launch(arrayOf("*/*"))
                    },
                    onWipeRequested = { backupViewModel.wipeAllData() },
                    onThemeSelected = { key -> container.preferences.setThemeMode(key) },
                )
            }
        }
    }
}
