package com.steffy.reclaim

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steffy.reclaim.coach.HealthCoachViewModel
import com.steffy.reclaim.coach.HealthCoachViewModelFactory
import com.steffy.reclaim.domain.ThemeMode
import com.steffy.reclaim.navigation.ReclaimNavGraph
import com.steffy.reclaim.navigation.Screen
import com.steffy.reclaim.notifications.ReclaimReminderScheduler
import com.steffy.reclaim.notifications.ReminderKind
import com.steffy.reclaim.reclaim.ReclaimViewModel
import com.steffy.reclaim.reclaim.ReclaimViewModelFactory
import com.steffy.reclaim.ui.theme.ReclaimTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var coachViewModelRef: HealthCoachViewModel? = null

    override fun onResume() {
        super.onResume()
        coachViewModelRef?.refreshToday()
        ReclaimReminderScheduler.recordAppOpened(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ReclaimReminderScheduler.recordAppOpened(this)

        val app = application as ReclaimApplication
        val coachViewModel = ViewModelProvider(
            this,
            HealthCoachViewModelFactory(app.healthCoachRepository),
        )[HealthCoachViewModel::class.java]
        coachViewModelRef = coachViewModel

        val reclaimViewModel = ViewModelProvider(
            this,
            ReclaimViewModelFactory(app.reclaimRepository),
        )[ReclaimViewModel::class.java]

        setContent {
            val coachUiState by coachViewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val initialConfig = remember { ReclaimReminderScheduler.loadConfig(this@MainActivity) }
            var remindersEnabled by remember { mutableStateOf(initialConfig.enabled) }
            var pendingTestSend by remember { mutableStateOf(false) }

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
                        scope.launch {
                            val json = reclaimViewModel.exportJson()
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "LifeOs Local Backup")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            startActivity(Intent.createChooser(shareIntent, "Export LifeOs Backup"))
                        }
                    },
                    onStartWelcome = coachViewModel::startOnboardingFromWelcome,
                    onDraftChange = coachViewModel::updateDraft,
                    onProceedFromBody = coachViewModel::proceedFromBodyStep,
                    onGeneratePlan = coachViewModel::generatePlanPreview,
                    onBackToStep = coachViewModel::goToStep,
                    onLockPlan = coachViewModel::lockPlanAndStart,
                    onEditProfile = coachViewModel::openEditProfile,
                    onCancelEditProfile = coachViewModel::cancelEditProfile,
                    onAddSteps = coachViewModel::addSteps,
                    onSetSteps = coachViewModel::setSteps,
                    onAddWater = coachViewModel::addWater,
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
