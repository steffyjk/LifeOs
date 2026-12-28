package com.steffy.reclaim.coach

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.steffy.reclaim.core.common.DefaultDispatcherProvider
import com.steffy.reclaim.core.common.DispatcherProvider
import com.steffy.reclaim.data.analytic.RoomAnalyticsRepository
import com.steffy.reclaim.data.coach.CoachChatMessage
import com.steffy.reclaim.data.coach.CoachChatRepository
import com.steffy.reclaim.data.coach.HealthCoachRepository
import com.steffy.reclaim.domain.AdaptiveRecalibration
import com.steffy.reclaim.domain.ComebackState
import com.steffy.reclaim.domain.CutoutRule
import com.steffy.reclaim.domain.DailyHealthLog
import com.steffy.reclaim.domain.GeneratedHealthPlan
import com.steffy.reclaim.domain.HabitIntelligenceEngine
import com.steffy.reclaim.domain.HealthCoachEngine
import com.steffy.reclaim.domain.HealthCoachProfile
import com.steffy.reclaim.domain.HealthOnboardingDraft
import com.steffy.reclaim.domain.HealthOnboardingField
import com.steffy.reclaim.domain.OfflineMentorNluEngine
import com.steffy.reclaim.domain.WeeklyStreak
import com.steffy.reclaim.profile.ProfileDates
import com.steffy.reclaim.weight.WeightEntry
import com.steffy.reclaim.domain.CoachActionChip as DomainActionChip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnboardingStep {
    WELCOME,
    BODY_AND_GOAL,
    FOOD_AND_ROUTINE,
    TARGET_PREVIEW,
}

@Immutable
data class HealthCoachUiState(
    val isLoading: Boolean = true,
    val profile: HealthCoachProfile? = null,
    val plan: GeneratedHealthPlan? = null,
    val todayEpochDay: Long = ProfileDates.todayEpochDay(),
    val todayLog: DailyHealthLog = DailyHealthLog(epochDay = ProfileDates.todayEpochDay()),
    val weekLogs: List<DailyHealthLog> = emptyList(),
    val allLogs: List<DailyHealthLog> = emptyList(),
    val weightHistory: List<WeightEntry> = emptyList(),
    val isOnboardingOpen: Boolean = false,
    val onboardingStep: OnboardingStep = OnboardingStep.WELCOME,
    val onboardingDraft: HealthOnboardingDraft = HealthOnboardingDraft(),
    val onboardingErrors: Map<HealthOnboardingField, String> = emptyMap(),
    val previewPlan: GeneratedHealthPlan? = null,
    val coachMessages: List<CoachChatMessage> = emptyList(),
    val actionChips: List<DomainActionChip> = emptyList(),
    val weeklyStreaks: List<WeeklyStreak> = emptyList(),
    val streakWeeks: Int = 0,
    val comeback: ComebackState = ComebackState(false, 0, "", ""),
    val adaptiveSuggestion: AdaptiveRecalibration? = null,
)

private data class OnboardingLocalState(
    val isEditing: Boolean = false,
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val draft: HealthOnboardingDraft = HealthOnboardingDraft(),
    val errors: Map<HealthOnboardingField, String> = emptyMap(),
    val preview: GeneratedHealthPlan? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HealthCoachViewModel(
    private val repository: HealthCoachRepository,
    private val chatRepository: CoachChatRepository? = null,
    private val analyticsRepository: RoomAnalyticsRepository? = null,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider(),
) : ViewModel() {
    private val todayFlow = MutableStateFlow(ProfileDates.todayEpochDay())
    private val onboardingState = MutableStateFlow(OnboardingLocalState())
    private val actionChips = MutableStateFlow<List<DomainActionChip>>(emptyList())
    private val loadedInitial = MutableStateFlow(false)

    // Memoized plan calculation on Default dispatcher — never recomputed on unrelated taps.
    private val planFlow: Flow<GeneratedHealthPlan?> = repository.observeProfile()
        .distinctUntilChanged()
        .mapLatest { profile -> profile?.let { HealthCoachEngine.buildPlan(it.toOnboardingInput()) } }
        .flowOn(dispatchers.default)

    private val chatMessagesFlow: Flow<List<CoachChatMessage>> =
        chatRepository?.observeMessages() ?: flowOf(emptyList())

    init {
        viewModelScope.launch {
            repository.observeProfile().collect { p ->
                if (!loadedInitial.value) {
                    loadedInitial.value = true
                    if (p != null && p.onboardingCompleted) {
                        seedWelcomeMessage(p)
                    }
                }
            }
        }
    }

    private suspend fun seedWelcomeMessage(profile: HealthCoachProfile) {
        val chat = chatRepository ?: return
        // Only seed when there is no persisted history yet.
        val existing = runCatching { chat.observeMessages().first() }.getOrDefault(emptyList())
        if (existing.isEmpty()) {
            chat.appendCoachMessage(
                "Hey ${profile.name}! Ready for today's plate (${profile.dailyStepsTarget} steps · " +
                    "${profile.dailyWaterMl / 1000.0}L water). Tap a prompt below or ask me anything.",
                "WELCOME",
            )
        }
    }

    val uiState: StateFlow<HealthCoachUiState> = combine(
        loadedInitial,
        repository.observeProfile(),
        planFlow,
        todayFlow.flatMapLatest { day -> repository.observeTodayLog(day) },
        todayFlow.flatMapLatest { day -> repository.observeRecentLogs(day - 6L) },
        repository.observeWeightHistory(),
        onboardingState,
        chatMessagesFlow,
        repository.observeAllLogs(),
        actionChips,
    ) { values ->
        val ready = values[0] as Boolean
        val profile = values[1] as HealthCoachProfile?
        val generatedPlan = values[2] as GeneratedHealthPlan?
        val todayLog = values[3] as DailyHealthLog
        @Suppress("UNCHECKED_CAST")
        val weekLogs = values[4] as List<DailyHealthLog>
        @Suppress("UNCHECKED_CAST")
        val weights = values[5] as List<WeightEntry>
        val local = values[6] as OnboardingLocalState
        @Suppress("UNCHECKED_CAST")
        val msgs = values[7] as List<CoachChatMessage>
        @Suppress("UNCHECKED_CAST")
        val allLogs = values[8] as List<DailyHealthLog>
        @Suppress("UNCHECKED_CAST")
        val chips = values[9] as List<DomainActionChip>

        val needsOnboarding = ready && (profile == null || !profile.onboardingCompleted)
        val todayDay = todayLog.epochDay
        val streaks = if (profile != null) {
            HabitIntelligenceEngine.weeklyStreaks(allLogs, profile, todayDay)
        } else {
            emptyList()
        }
        val comeback = HabitIntelligenceEngine.comebackState(todayDay, allLogs)
        val missedDays = if (profile != null) {
            (7 - weekLogs.count { it.isOnPlateDay(profile) }).coerceAtLeast(0)
        } else {
            0
        }
        val adaptive = if (profile != null && HabitIntelligenceEngine.shouldRecalibrate(profile)) {
            HabitIntelligenceEngine.adaptiveRecalibration(profile, profile.currentWeightKg, missedDays)
        } else {
            null
        }
        HealthCoachUiState(
            isLoading = !ready,
            profile = profile,
            plan = generatedPlan,
            todayEpochDay = todayDay,
            todayLog = todayLog,
            weekLogs = weekLogs,
            allLogs = allLogs,
            weightHistory = weights,
            isOnboardingOpen = needsOnboarding || local.isEditing,
            onboardingStep = local.step,
            onboardingDraft = local.draft,
            onboardingErrors = local.errors,
            previewPlan = local.preview,
            coachMessages = msgs,
            actionChips = chips.ifEmpty { defaultChips() },
            weeklyStreaks = streaks,
            streakWeeks = HabitIntelligenceEngine.resilientStreakWeeks(streaks),
            comeback = comeback,
            adaptiveSuggestion = adaptive,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HealthCoachUiState(),
    )

    fun refreshToday(day: Long = ProfileDates.todayEpochDay()) {
        todayFlow.value = day
    }

    fun startOnboardingFromWelcome() {
        onboardingState.update { it.copy(step = OnboardingStep.BODY_AND_GOAL, errors = emptyMap()) }
    }

    fun updateDraft(draft: HealthOnboardingDraft) {
        onboardingState.update { it.copy(draft = draft, errors = emptyMap()) }
    }

    fun goToStep(step: OnboardingStep) {
        onboardingState.update { it.copy(step = step, errors = emptyMap()) }
    }

    fun proceedFromBodyStep() {
        val draft = onboardingState.value.draft
        val errors = HealthCoachEngine.validateBodyStep(draft)
        if (errors.isNotEmpty()) {
            onboardingState.update { it.copy(errors = errors) }
            return
        }
        onboardingState.update { it.copy(step = OnboardingStep.FOOD_AND_ROUTINE, errors = emptyMap()) }
    }

    fun generatePlanPreview() {
        val draft = onboardingState.value.draft
        val input = HealthCoachEngine.toValidInput(draft)
        if (input == null) {
            onboardingState.update {
                it.copy(
                    step = OnboardingStep.BODY_AND_GOAL,
                    errors = HealthCoachEngine.validateBodyStep(draft),
                )
            }
            return
        }
        val plan = HealthCoachEngine.buildPlan(input)
        onboardingState.update {
            it.copy(step = OnboardingStep.TARGET_PREVIEW, preview = plan, errors = emptyMap())
        }
    }

    fun lockPlanAndStart() {
        val plan = onboardingState.value.preview ?: run {
            val input = HealthCoachEngine.toValidInput(onboardingState.value.draft) ?: return
            HealthCoachEngine.buildPlan(input)
        }
        val day = todayFlow.value
        viewModelScope.launch {
            repository.saveGeneratedPlan(plan, day)
            onboardingState.value = OnboardingLocalState(isEditing = false)
            chatRepository?.appendCoachMessage(
                "Plan locked, ${plan.input.name}! Daily plate: ${plan.dailyCalories} kcal · " +
                    "${plan.dailyProteinG}g protein · ${plan.dailyStepsTarget} steps · " +
                    "${plan.dailyWaterMl / 1000.0}L water.",
                "PLAN_LOCKED",
            )
        }
    }

    fun openEditProfile() {
        val profile = uiState.value.profile ?: return
        val draft = HealthOnboardingDraft(
            name = profile.name,
            sex = profile.sex,
            age = profile.age.toString(),
            heightCm = profile.heightCm.toInt().toString(),
            currentWeightKg = profile.currentWeightKg.toString(),
            targetWeightKg = profile.targetWeightKg.toString(),
            durationMonths = profile.durationMonths.toString(),
            dietType = profile.dietType,
            mealPattern = profile.mealPattern,
            foodEnvironment = profile.foodEnvironment,
            activityLevel = profile.activityLevel,
            jointFilter = profile.jointFilter,
            wakeTime = profile.wakeTime,
            sleepTime = profile.sleepTime,
            cutouts = profile.cutouts,
            coachStyle = profile.coachStyle,
        )
        onboardingState.value = OnboardingLocalState(
            isEditing = true,
            step = OnboardingStep.BODY_AND_GOAL,
            draft = draft,
        )
    }

    fun cancelEditProfile() {
        onboardingState.value = OnboardingLocalState(isEditing = false)
    }

    fun addWater(deltaMl: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.addWater(day, deltaMl) }
    }

    fun addSteps(deltaSteps: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.addSteps(day, deltaSteps) }
    }

    fun setSteps(steps: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.setSteps(day, steps) }
    }

    fun toggleMeal(slot: Int) {
        val day = todayFlow.value
        viewModelScope.launch { repository.toggleMeal(day, slot) }
    }

    fun saveMealNote(note: String) {
        val day = todayFlow.value
        viewModelScope.launch { repository.updateMealNotes(day, note) }
    }

    fun toggleWorkout() {
        val day = todayFlow.value
        viewModelScope.launch { repository.toggleWorkout(day) }
    }

    fun markWorkoutDoneIfNeeded() {
        if (!uiState.value.todayLog.workoutDone) {
            val day = todayFlow.value
            viewModelScope.launch { repository.toggleWorkout(day) }
        }
    }

    fun toggleCutout(rule: CutoutRule) {
        val day = todayFlow.value
        viewModelScope.launch { repository.toggleCutout(day, rule) }
    }

    fun logSleep(hours: Double) {
        val day = todayFlow.value
        viewModelScope.launch { repository.logSleep(day, hours) }
    }

    fun logWeightKg(weightKg: Double) {
        viewModelScope.launch { repository.logWeightKg(weightKg) }
    }

    fun updateWeightEntry(id: String, weightKg: Double) {
        viewModelScope.launch { repository.updateWeightEntry(id, weightKg) }
    }

    fun applyAdaptiveSuggestion() {
        val suggestion = uiState.value.adaptiveSuggestion ?: return
        val day = todayFlow.value
        viewModelScope.launch {
            repository.applyAdaptiveRecalibration(suggestion, day)
            chatRepository?.appendCoachMessage(suggestion.message, "RECALIBRATION")
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun submitNightCheckIn(moodScore: Int, note: String) {
        val day = todayFlow.value
        viewModelScope.launch {
            repository.submitNightCheckIn(day, moodScore, note)
            val analytics = analyticsRepository ?: return@launch
            val profile = uiState.value.profile ?: return@launch
            runCatching {
                analytics.snapshotWeeklyReview(
                    profile = profile,
                    todayEpochDay = day,
                    days = repository.observeAllLogs().first(),
                    weightSamples = analytics.observeWeightSamples().first(),
                )
            }
        }
    }

    fun askCoach(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val state = uiState.value
        val profile = state.profile ?: return
        val todayLog = state.todayLog
        val weekLogs = state.weekLogs
        val allLogs = state.allLogs
        val weights = state.weightHistory.sortedBy { it.recordedAt }.map { it.weightKg }
        viewModelScope.launch {
            chatRepository?.appendUserMessage(clean)
            val result = OfflineMentorNluEngine.respond(
                query = clean,
                profile = profile,
                todayLog = todayLog,
                weekLogs = weekLogs,
                upcomingWeights = weights,
            )
            if (chatRepository != null) {
                chatRepository.appendCoachMessage(result.reply, result.intent.name)
            }
            actionChips.value = result.actionChips
            @Suppress("UNUSED_VARIABLE")
            val unused = allLogs
        }
    }

    fun clearCoachChat() {
        viewModelScope.launch { chatRepository?.clearHistory() }
    }

    private fun defaultChips(): List<DomainActionChip> = listOf(
        DomainActionChip("Plan my day", "Plan my day"),
        DomainActionChip("Analyze my week", "Analyze my week"),
        DomainActionChip("Reset me", "Reset me after a slip"),
        DomainActionChip("Protein ideas", "What protein foods should I eat?"),
    )
}

class HealthCoachViewModelFactory(
    private val repository: HealthCoachRepository,
    private val chatRepository: CoachChatRepository? = null,
    private val analyticsRepository: RoomAnalyticsRepository? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(HealthCoachViewModel::class.java))
        return HealthCoachViewModel(repository, chatRepository, analyticsRepository) as T
    }
}
