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
import androidx.compose.material3.SnackbarHostState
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
import com.steffy.reclaim.domain.ThemeMode
import com.steffy.reclaim.navigation.ReclaimNavGraph
import com.steffy.reclaim.navigation.Screen
import com.steffy.reclaim.notifications.ReclaimReminderScheduler
import com.steffy.reclaim.notifications.ReminderKind
import com.steffy.reclaim.profile.ProfileDates
import com.steffy.reclaim.ui.theme.ReclaimTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
        val coachViewModel = ViewModelProvider(
            this,
            HealthCoachViewModelFactory(app.healthCoachRepository),
        )[HealthCoachViewModel::class.java]
        coachViewModelRef = coachViewModel

        setContent {
            val coachUiState by coachViewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val initialConfig = remember { ReclaimReminderScheduler.loadConfig(this@MainActivity) }
            var remindersEnabled by remember { mutableStateOf(initialConfig.enabled) }
            var hideLockScreenText by remember { mutableStateOf(initialConfig.hideLockScreenText) }
            var pendingTestSend by remember { mutableStateOf(false) }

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
                scope.launch {
                    val result = runCatching {
                        val json = coachViewModel.exportBackupJson()
                        with(Dispatchers.IO) {
                            val stream = contentResolver.openOutputStream(uri)
                                ?: error("Cannot open backup file")
                            stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        }
                    }
                    snackbarHostState.showSnackbar(
                        if (result.isSuccess) "Offline backup saved." else "Could not save backup.",
                    )
                }
            }

            ReclaimTheme(themeMode = ThemeMode.DAYLIGHT) {
                var selectedScreen by rememberSaveable { mutableStateOf(Screen.Home) }

                BackHandler(
                    enabled = (coachUiState.isOnboardingOpen && coachUiState.profile?.onboardingCompleted == true) ||
                        (!coachUiState.isOnboardingOpen && selectedScreen != Screen.Home),
                ) {
                    when {
                        coachUiState.isOnboardingOpen -> coachViewModel.cancelEditProfile()
                        else -> selectedScreen = Screen.Home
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
                    onExportJson = {
                        val fileName = "lifeos-backup-${ProfileDates.formatEpochDay(ProfileDates.todayEpochDay())}.json"
                        exportLauncher.launch(fileName)
                    },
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
                                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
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
                                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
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
                        scope.launch {
                            snackbarHostState.showSnackbar("Weight entry corrected.")
                        }
                    },
                    onSubmitNightCheckIn = { mood, note ->
                        coachViewModel.submitNightCheckIn(mood, note)
                        scope.launch {
                            snackbarHostState.showSnackbar("Day submitted! Weekly & Monthly targets updated.")
                        }
                    },
                    onAskCoach = coachViewModel::askCoach,
                )
            }
        }
    }
}
