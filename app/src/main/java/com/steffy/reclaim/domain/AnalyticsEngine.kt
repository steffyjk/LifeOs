package com.steffy.reclaim.domain

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Immutable
data class WeightSample(
    val epochDay: Long,
    val weightKg: Double,
)

@Immutable
data class MovingAveragePoint(
    val epochDay: Long,
    val rawKg: Double,
    val averageKg: Double,
)

@Immutable
data class CorrelationInsight(
    val title: String,
    val detail: String,
    val sampleSize: Int,
    val enoughData: Boolean,
)

@Immutable
data class AnalyticsReport(
    val movingAverage: List<MovingAveragePoint> = emptyList(),
    val latestAverageKg: Double? = null,
    val weeklyPaceKg: Double = 0.0,
    val paceAlert: String? = null,
    val sleepAdherence: CorrelationInsight = CorrelationInsight("Sleep & adherence", "Not enough days yet (need 5).", 0, false),
    val stepAdherence: CorrelationInsight = CorrelationInsight("Steps & on-plate days", "Not enough days yet (need 5).", 0, false),
    val monthlyDigest: String = "Keep logging daily to unlock your monthly digest.",
    val onPlateDays: Int = 0,
    val avgSleepHours: Double = 0.0,
    val avgSteps: Int = 0,
)

object AnalyticsEngine {
    const val MIN_CORRELATION_SAMPLES = 5

    /** 7-day trailing moving average over daily weight samples (sorted chronologically). */
    fun movingAverage(samples: List<WeightSample>): List<MovingAveragePoint> {
        val sorted = samples.sortedBy { it.epochDay }
        if (sorted.isEmpty()) return emptyList()
        // Collapse same-day entries to the last weight of that day.
        val byDay = sorted.groupBy { it.epochDay }.mapValues { (_, list) -> list.last().weightKg }
            .toSortedMap()
        val days = byDay.keys.toList()
        return days.map { day ->
            val windowStart = day - 6L
            val window = days.filter { it in windowStart..day }.mapNotNull { byDay[it] }
            val avg = window.sum() / window.size.toDouble()
            MovingAveragePoint(epochDay = day, rawKg = byDay.getValue(day), averageKg = round1(avg))
        }
    }

    /** Estimated recent weekly pace from first to last moving-average point within the last 14 days. */
    fun weeklyPaceKg(points: List<MovingAveragePoint>): Double {
        if (points.size < 2) return 0.0
        val last = points.last()
        val cutoff = last.epochDay - 14L
        val earlier = points.filter { it.epochDay <= last.epochDay - 5L && it.epochDay >= cutoff }
            .firstOrNull()
            ?: points.first()
        val daySpan = (last.epochDay - earlier.epochDay).toDouble()
        if (daySpan <= 0.0) return 0.0
        return round2((last.averageKg - earlier.averageKg) / (daySpan / 7.0))
    }

    fun sleepVsAdherence(
        logs: List<DailyHealthLog>,
        profile: HealthCoachProfile,
    ): CorrelationInsight {
        val valid = logs.filter { it.sleepHours > 0.0 && it.doneCount(profile) > 0 }
        if (valid.size < MIN_CORRELATION_SAMPLES) {
            return CorrelationInsight(
                title = "Sleep & adherence",
                detail = "Log sleep and daily habits for ${MIN_CORRELATION_SAMPLES}+ days to see this pattern.",
                sampleSize = valid.size,
                enoughData = false,
            )
        }
        val target = profile.dailySleepHours
        val goodSleepDays = valid.filter { it.sleepHours >= target }
        val shortSleepDays = valid.filter { it.sleepHours < target }
        val goodRate = if (goodSleepDays.isEmpty()) 0.0f else goodSleepDays.count { it.isOnPlateDay(profile) }.toFloat() / goodSleepDays.size
        val shortRate = if (shortSleepDays.isEmpty()) 0.0f else shortSleepDays.count { it.isOnPlateDay(profile) }.toFloat() / shortSleepDays.size
        val detail = if (goodSleepDays.isEmpty() || shortSleepDays.isEmpty()) {
            "One side of the sleep target has no days yet — keep logging to compare."
        } else {
            String.format(
                java.util.Locale.US,
                "On ${targetLabel(target)} sleep days: %d%% on-plate. On shorter sleep days: %d%% on-plate.",
                (goodRate * 100).roundToInt(),
                (shortRate * 100).roundToInt(),
            )
        }
        return CorrelationInsight("Sleep & adherence", detail, valid.size, true)
    }

    fun stepAdherence(
        logs: List<DailyHealthLog>,
        profile: HealthCoachProfile,
    ): CorrelationInsight {
        val valid = logs.filter { it.stepsCount > 0 && it.doneCount(profile) > 0 }
        if (valid.size < MIN_CORRELATION_SAMPLES) {
            return CorrelationInsight(
                title = "Steps & on-plate days",
                detail = "Log steps for ${MIN_CORRELATION_SAMPLES}+ days to see this pattern.",
                sampleSize = valid.size,
                enoughData = false,
            )
        }
        val target = profile.dailyStepsTarget
        val hitDays = valid.filter { it.stepsCount >= target }
        val missDays = valid.filter { it.stepsCount < target }
        val hitRate = if (hitDays.isEmpty()) 0.0f else hitDays.count { it.isOnPlateDay(profile) }.toFloat() / hitDays.size
        val missRate = if (missDays.isEmpty()) 0.0f else missDays.count { it.isOnPlateDay(profile) }.toFloat() / missDays.size
        val detail = if (hitDays.isEmpty() || missDays.isEmpty()) {
            "Keep logging steps to compare target and below-target days."
        } else {
            String.format(
                java.util.Locale.US,
                "On %d+ step days: %d%% on-plate. Below target: %d%% on-plate.",
                target,
                (hitRate * 100).roundToInt(),
                (missRate * 100).roundToInt(),
            )
        }
        return CorrelationInsight("Steps & on-plate days", detail, valid.size, true)
    }

    fun buildReport(
        weightSamples: List<WeightSample>,
        logs: List<DailyHealthLog>,
        profile: HealthCoachProfile,
        todayEpochDay: Long,
    ): AnalyticsReport {
        val ma = movingAverage(weightSamples)
        val pace = weeklyPaceKg(ma)
        val weekLogs = logs.filter { it.epochDay in (todayEpochDay - 6L)..todayEpochDay }
        val onPlate = weekLogs.count { it.isOnPlateDay(profile) }
        val sleepDays = weekLogs.filter { it.sleepHours > 0.0 }
        val avgSleep = if (sleepDays.isEmpty()) 0.0 else round1(sleepDays.sumOf { it.sleepHours } / sleepDays.size)
        val avgSteps = if (weekLogs.isEmpty()) 0 else weekLogs.sumOf { it.stepsCount } / weekLogs.size
        val digest = buildString {
            append("This week: $onPlate/7 on-plate days, ")
            append("avg steps ${avgSteps}, avg sleep ${avgSleep}h. ")
            val change = (ma.lastOrNull()?.averageKg ?: profile.currentWeightKg) - profile.currentWeightKg
            if (abs(change) >= 0.05) {
                append("7-day average is ${format1(ma.lastOrNull()?.averageKg ?: profile.currentWeightKg)} kg.")
            } else {
                append("7-day average is steady at ${format1(ma.lastOrNull()?.averageKg ?: profile.currentWeightKg)} kg.")
            }
        }
        return AnalyticsReport(
            movingAverage = ma,
            latestAverageKg = ma.lastOrNull()?.averageKg,
            weeklyPaceKg = pace,
            paceAlert = HabitIntelligenceEngine.paceAlert(pace),
            sleepAdherence = sleepVsAdherence(logs, profile),
            stepAdherence = stepAdherence(logs, profile),
            monthlyDigest = digest,
            onPlateDays = onPlate,
            avgSleepHours = avgSleep,
            avgSteps = avgSteps,
        )
    }

    private fun targetLabel(hours: Double): String = "${hours}h+"

    private fun format1(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)
    private fun round1(v: Double): Double = (v * 10.0).roundToLong() / 10.0
    private fun round2(v: Double): Double = (v * 100.0).roundToLong() / 100.0
}
