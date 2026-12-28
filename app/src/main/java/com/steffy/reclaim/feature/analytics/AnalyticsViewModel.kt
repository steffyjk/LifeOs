package com.steffy.reclaim.feature.analytics

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.steffy.reclaim.core.common.DefaultDispatcherProvider
import com.steffy.reclaim.core.common.DispatcherProvider
import com.steffy.reclaim.data.analytic.RoomAnalyticsRepository
import com.steffy.reclaim.data.coach.HealthCoachRepository
import com.steffy.reclaim.domain.AnalyticsEngine
import com.steffy.reclaim.domain.AnalyticsReport
import com.steffy.reclaim.domain.HabitStreak
import com.steffy.reclaim.domain.HealthCoachProfile
import com.steffy.reclaim.domain.WeeklyReview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

@Immutable
data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val report: AnalyticsReport = AnalyticsReport(),
    val streaks: List<HabitStreak> = emptyList(),
    val reviews: List<WeeklyReview> = emptyList(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    analyticsRepository: RoomAnalyticsRepository,
    coachRepository: HealthCoachRepository,
    private val todayEpochDayProvider: () -> Long,
    dispatchers: DispatcherProvider = DefaultDispatcherProvider(),
) : ViewModel() {
    private val reportFlow = combine(
        coachRepository.observeProfile(),
        analyticsRepository.observeWeightSamples(),
        coachRepository.observeAllLogs(),
    ) { profile, samples, logs ->
        Triple(profile, samples, logs)
    }.distinctUntilChanged()
        .mapLatest { (profile, samples, logs) ->
            if (profile == null) {
                null
            } else {
                buildReport(samples, logs, profile)
            }
        }
        .flowOn(dispatchers.default)

    val uiState: StateFlow<AnalyticsUiState> = combine(
        reportFlow,
        analyticsRepository.observeStreaks(),
        analyticsRepository.observeReviews(),
    ) { report, streaks, reviews ->
        AnalyticsUiState(
            isLoading = false,
            report = report ?: AnalyticsReport(),
            streaks = streaks,
            reviews = reviews,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

    private fun buildReport(
        samples: List<com.steffy.reclaim.domain.WeightSample>,
        logs: List<com.steffy.reclaim.domain.DailyHealthLog>,
        profile: HealthCoachProfile,
    ): AnalyticsReport {
        val today = todayEpochDayProvider()
        return AnalyticsEngine.buildReport(samples, logs, profile, today)
    }
}

class AnalyticsViewModelFactory(
    private val analyticsRepository: RoomAnalyticsRepository,
    private val coachRepository: HealthCoachRepository,
    private val todayEpochDayProvider: () -> Long,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return AnalyticsViewModel(analyticsRepository, coachRepository, todayEpochDayProvider) as T
    }
}
