package com.steffy.reclaim.notifications

import com.steffy.reclaim.domain.CoachStyle
import java.util.Calendar
import java.util.TimeZone

enum class ReminderKind(val notificationId: Int, val action: String) {
    MORNING(1001, "com.steffy.reclaim.REMINDER_MORNING"),
    EVENING_MIRROR(1002, "com.steffy.reclaim.REMINDER_EVENING"),
    ABSENCE_48H(1003, "com.steffy.reclaim.REMINDER_ABSENCE_48H"),
}

data class ReminderConfig(
    val enabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val morningHour: Int = 8,
    val morningMinute: Int = 0,
    val eveningHour: Int = 21,
    val eveningMinute: Int = 30,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val hideLockScreenText: Boolean = true,
)

data class ReminderCopy(
    val title: String,
    val body: String,
)

object ReminderSchedule {
    const val ABSENCE_DELAY_MILLIS = 48L * 60L * 60L * 1_000L
    const val WAKE_OFFSET_MINUTES = 30
    const val SLEEP_OFFSET_MINUTES = 60

    /** Morning reminder = wake time + 30m, evening reminder = sleep time - 60m (PDR/ADR-007). */
    fun configForTimes(
        wakeMinutes: Int,
        sleepMinutes: Int,
        onboardingCompleted: Boolean,
        enabled: Boolean = true,
        hideLockScreenText: Boolean = true,
    ): ReminderConfig {
        val wake = wakeMinutes.coerceIn(0, 23 * 60 + 59)
        val sleep = sleepMinutes.coerceIn(0, 23 * 60 + 59)
        val morning = (wake + WAKE_OFFSET_MINUTES).coerceIn(0, 23 * 60 + 59)
        val evening = (sleep - SLEEP_OFFSET_MINUTES).coerceIn(0, 23 * 60 + 59)
        return ReminderConfig(
            enabled = enabled,
            onboardingCompleted = onboardingCompleted,
            morningHour = morning / 60,
            morningMinute = morning % 60,
            eveningHour = evening / 60,
            eveningMinute = evening % 60,
            hideLockScreenText = hideLockScreenText,
        )
    }

    fun isInQuietHours(hour: Int, quietStartHour: Int, quietEndHour: Int): Boolean {
        val h = ((hour % 24) + 24) % 24
        val start = ((quietStartHour % 24) + 24) % 24
        val end = ((quietEndHour % 24) + 24) % 24
        return if (start == end) {
            false
        } else if (start < end) {
            h in start until end
        } else {
            h >= start || h < end
        }
    }

    fun nextDailyTriggerMillis(
        hour: Int,
        minute: Int,
        config: ReminderConfig,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        // Push out of quiet hours if user configured an overlapping time.
        var guard = 0
        while (isInQuietHours(cal.get(Calendar.HOUR_OF_DAY), config.quietStartHour, config.quietEndHour) && guard < 24) {
            cal.add(Calendar.HOUR_OF_DAY, 1)
            cal.set(Calendar.MINUTE, 0)
            guard += 1
        }
        return cal.timeInMillis
    }

    fun nextAbsenceTriggerMillis(
        config: ReminderConfig,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis + ABSENCE_DELAY_MILLIS
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var guard = 0
        while (isInQuietHours(cal.get(Calendar.HOUR_OF_DAY), config.quietStartHour, config.quietEndHour) && guard < 24) {
            cal.add(Calendar.HOUR_OF_DAY, 1)
            cal.set(Calendar.MINUTE, 0)
            guard += 1
        }
        return cal.timeInMillis
    }

    fun copyFor(
        kind: ReminderKind,
        style: CoachStyle,
        hideLockScreenText: Boolean,
    ): ReminderCopy {
        if (hideLockScreenText) {
            return when (kind) {
                ReminderKind.MORNING -> ReminderCopy("LifeOs", "Your morning check-in is ready.")
                ReminderKind.EVENING_MIRROR -> ReminderCopy("LifeOs", "60-second evening reflection is ready.")
                ReminderKind.ABSENCE_48H -> ReminderCopy("LifeOs", "Your goals are waiting when you're ready.")
            }
        }
        return when (kind) {
            ReminderKind.MORNING -> when (style) {
                CoachStyle.CALM -> ReminderCopy("Good morning", "Pick one small promise you can keep today.")
                CoachStyle.DIRECT -> ReminderCopy("Wake up & execute", "Move your numbers forward today.")
            }
            ReminderKind.EVENING_MIRROR -> when (style) {
                CoachStyle.CALM -> ReminderCopy("Evening Mirror", "Pause gently: how did today feel?")
                CoachStyle.DIRECT -> ReminderCopy("Face today straight", "Log your honest 60-second Evening Mirror.")
            }
            ReminderKind.ABSENCE_48H -> when (style) {
                CoachStyle.CALM -> ReminderCopy("Checking in", "It's been 2 days. Nothing earned is lost — take 1 small step.")
                CoachStyle.DIRECT -> ReminderCopy("2 days silent", "Comfort won't change your situation. Return today.")
            }
        }
    }
}
