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
import androidx.compose.material3.SnackbarDuration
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
import com.steffy.reclaim.navigation.ReclaimNavGraph
import com.steffy.reclaim.navigation.Screen
import com.steffy.reclaim.notifications.ReclaimReminderScheduler
import com.steffy.reclaim.notifications.ReminderKind
import com.steffy.reclaim.profile.ProfileViewModel
import com.steffy.reclaim.profile.ProfileViewModelFactory
import com.steffy.reclaim.reclaim.ReclaimViewModel
import com.steffy.reclaim.reclaim.ReclaimViewModelFactory
import com.steffy.reclaim.ui.theme.ReclaimTheme
import com.steffy.reclaim.weight.WeightTrackingViewModel
import com.steffy.reclaim.weight.WeightTrackingViewModelFactory
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var reclaimViewModelRef: ReclaimViewModel? = null

    override fun onResume() {
        super.onResume()
        reclaimViewModelRef?.refreshToday()
        ReclaimReminderScheduler.recordAppOpened(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ReclaimReminderScheduler.recordAppOpened(this)

        val reclaimApplication = application as ReclaimApplication
        val profileViewModel = ViewModelProvider(
            this,
            ProfileViewModelFactory(reclaimApplication.profileRepository),
        )[ProfileViewModel::class.java]
        val weightViewModel = ViewModelProvider(
            this,
            WeightTrackingViewModelFactory(
                reclaimApplication.weightRepository,
                profileViewModel.uiState,
            ),
        )[WeightTrackingViewModel::class.java]
        val reclaimViewModel = ViewModelProvider(
            this,
            ReclaimViewModelFactory(reclaimApplication.reclaimRepository),
        )[ReclaimViewModel::class.java]
        reclaimViewModelRef = reclaimViewModel

        setContent {
            val reclaimUiState by reclaimViewModel.uiState.collectAsStateWithLifecycle()
            val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()
            val weightUiState by weightViewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val initialConfig = remember { ReclaimReminderScheduler.loadConfig(this@MainActivity) }
            var remindersEnabled by remember { mutableStateOf(initialConfig.enabled) }
            var hideLockScreenText by remember { mutableStateOf(initialConfig.hideLockScreenText) }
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

            LaunchedEffect(weightUiState.summary.currentWeightKg) {
                reclaimViewModel.syncWeightFromTracker(weightUiState.summary.currentWeightKg)
            }

            LaunchedEffect(Unit) {
                reclaimViewModel.feedback.collect { event ->
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.undoTaskId != null) "Undo" else null,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed && event.undoTaskId != null) {
                        reclaimViewModel.undoTask(event.undoTaskId)
                    }
                }
            }

            ReclaimTheme(themeMode = reclaimUiState.meta.themeMode) {
                var selectedScreen by rememberSaveable { mutableStateOf(Screen.Today) }
                var selectedGoalId by rememberSaveable { mutableStateOf<String?>(null) }
                var isWeightTracking by rememberSaveable { mutableStateOf(false) }

                BackHandler(
                    enabled = profileUiState.draft != null ||
                        isWeightTracking ||
                        (selectedScreen == Screen.Goals && selectedGoalId != null) ||
                        selectedScreen != Screen.Today,
                ) {
                    when {
                        profileUiState.draft != null -> profileViewModel.closeEditor()
                        isWeightTracking -> isWeightTracking = false
                        selectedScreen == Screen.Goals && selectedGoalId != null -> selectedGoalId = null
                        else -> selectedScreen = Screen.Today
                    }
                }

                ReclaimNavGraph(
                    selectedScreen = selectedScreen,
                    onScreenSelected = { screen ->
                        if (profileUiState.draft != null) profileViewModel.closeEditor()
                        isWeightTracking = false
                        if (screen != Screen.Goals) selectedGoalId = null
                        selectedScreen = screen
                    },
                    reclaimUiState = reclaimUiState,
                    selectedGoalId = selectedGoalId,
                    onSelectGoal = { selectedGoalId = it },
                    snackbarHostState = snackbarHostState,
                    onSelectEnergy = reclaimViewModel::selectEnergy,
                    onCompleteTask = reclaimViewModel::completeTask,
                    onUndoTask = reclaimViewModel::undoTask,
                    onMarkMissed = reclaimViewModel::markMissed,
                    onShrinkTask = reclaimViewModel::shrinkTask,
                    onMoveTomorrow = reclaimViewModel::moveTaskToTomorrow,
                    onToggleZeroDay = reclaimViewModel::setZeroDay,
                    onAddTask = reclaimViewModel::addTask,
                    onApplyPlan = reclaimViewModel::applyPlan,
                    onLogMetric = reclaimViewModel::logGoalMetric,
                    onTogglePauseGoal = reclaimViewModel::togglePauseGoal,
                    onDeleteGoal = reclaimViewModel::deleteGoal,
                    onSaveMirror = reclaimViewModel::saveMirror,
                    onResolveComeback = reclaimViewModel::resolveComeback,
                    onSimulateAbsence = {
                        reclaimViewModel.simulateAbsence()
                        selectedScreen = Screen.Today
                    },
                    onSetTone = { tone ->
                        reclaimViewModel.setTone(tone)
                        ReclaimReminderScheduler.savePreferences(this@MainActivity, tone = tone)
                    },
                    onSetTheme = reclaimViewModel::setTheme,
                    onSetCapacity = reclaimViewModel::setCapacity,
                    remindersEnabled = remindersEnabled,
                    hideLockScreenText = hideLockScreenText,
                    onToggleReminders = { enabled ->
                        remindersEnabled = enabled
                        ReclaimReminderScheduler.savePreferences(this@MainActivity, enabled = enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReclaimReminderScheduler.hasNotificationPermission(this@MainActivity)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onToggleHideLockScreen = { hide ->
                        hideLockScreenText = hide
                        ReclaimReminderScheduler.savePreferences(this@MainActivity, hideLockScreenText = hide)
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
                                putExtra(Intent.EXTRA_SUBJECT, "RECLAIM Local Backup")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            startActivity(Intent.createChooser(shareIntent, "Export RECLAIM Backup"))
                        }
                    },
                    profileUiState = profileUiState,
                    onEditProfile = profileViewModel::openEditor,
                    onDraftChange = profileViewModel::updateDraft,
                    onSaveProfile = profileViewModel::saveDraft,
                    onCancelProfile = profileViewModel::closeEditor,
                    isWeightTracking = isWeightTracking,
                    onOpenWeightTracking = {
                        weightViewModel.prepareTodayEntry()
                        isWeightTracking = true
                    },
                    onCloseWeightTracking = { isWeightTracking = false },
                    weightUiState = weightUiState,
                    onWeightInputChange = weightViewModel::onInputChanged,
                    onSaveWeight = weightViewModel::saveWeight,
                    onEditWeightEntry = weightViewModel::editEntry,
                    onReturnToTodayWeight = weightViewModel::returnToTodayEntry,
                )
            }
        }
    }
}
