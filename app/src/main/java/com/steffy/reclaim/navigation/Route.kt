package com.steffy.reclaim.navigation

/**
 * Typed navigation destinations. Top-level tabs continue to use [Screen]; nested detail
 * destinations live here and are backed by a real state-driven back stack in the host.
 */
sealed interface Route {
    data class Tabs(val tab: Screen = Screen.Home) : Route

    data class WeightHistory(val epochDay: Long = 0L) : Route

    data class WorkoutLibrary(val epochDay: Long = 0L) : Route

    data class WorkoutSession(val templateId: String, val epochDay: Long = 0L) : Route

    data class FoodDiary(val epochDay: Long = 0L, val initialSlot: Int? = null) : Route

    data class DailyPlanner(val epochDay: Long = 0L) : Route

    data class AnalyticsInsights(val epochDay: Long = 0L) : Route

    data class PrivacyBackup(val epochDay: Long = 0L) : Route
}

enum class ThemeChoice(val label: String) {
    DAYLIGHT("Daylight"),
    EVENING_LAVENDER("Evening Dark Lavender"),
    SYSTEM("Follow System"),
    ;
}
