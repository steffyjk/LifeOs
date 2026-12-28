package com.steffy.reclaim.core.di

import android.content.Context
import com.steffy.reclaim.core.common.ClockProvider
import com.steffy.reclaim.core.common.DefaultClockProvider
import com.steffy.reclaim.core.common.DefaultDispatcherProvider
import com.steffy.reclaim.core.common.DispatcherProvider
import com.steffy.reclaim.core.common.EpochDayTicker
import com.steffy.reclaim.data.analytic.RoomAnalyticsRepository
import com.steffy.reclaim.data.backup.RoomBackupRepository
import com.steffy.reclaim.data.coach.CoachChatRepository
import com.steffy.reclaim.data.coach.HealthCoachRepository
import com.steffy.reclaim.data.coach.PreferencesStore
import com.steffy.reclaim.data.coach.RoomCoachChatRepository
import com.steffy.reclaim.data.coach.RoomHealthCoachRepository
import com.steffy.reclaim.data.nutrition.NutritionRepository
import com.steffy.reclaim.data.nutrition.RoomNutritionRepository
import com.steffy.reclaim.data.workout.RoomWorkoutRepository
import com.steffy.reclaim.data.workout.WorkoutRepository
import com.steffy.reclaim.database.ReclaimDatabase
import com.steffy.reclaim.profile.ProfileDates

/**
 * Manual offline DI root (ADR-003). Zero network, zero cloud, zero annotation processors.
 * All repositories are lazy singletons sharing the local Room database.
 */
class AppContainer(
    context: Context,
    val dispatchers: DispatcherProvider = DefaultDispatcherProvider(),
    val clock: ClockProvider = DefaultClockProvider { ProfileDates.todayEpochDay() },
) {
    private val appContext = context.applicationContext
    val database: ReclaimDatabase = ReclaimDatabase.getInstance(appContext)
    val preferences: PreferencesStore = PreferencesStore(appContext)
    val epochDayTicker: EpochDayTicker = EpochDayTicker(clock, dispatchers)

    val healthCoachRepository: HealthCoachRepository by lazy {
        RoomHealthCoachRepository(database, preferences)
    }
    val workoutRepository: WorkoutRepository by lazy {
        RoomWorkoutRepository(database, appContext)
    }
    val nutritionRepository: NutritionRepository by lazy {
        RoomNutritionRepository(database, appContext)
    }
    val analyticsRepository: RoomAnalyticsRepository by lazy {
        RoomAnalyticsRepository(database)
    }
    val coachChatRepository: CoachChatRepository by lazy {
        RoomCoachChatRepository(database)
    }
    val backupRepository: RoomBackupRepository by lazy {
        RoomBackupRepository(database, appContext, preferences)
    }
}
