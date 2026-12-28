package com.steffy.reclaim.notifications

import com.steffy.reclaim.domain.CoachStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderScheduleTest {
    @Test
    fun quietHoursWrapCorrectlyAcrossMidnight() {
        assertTrue(ReminderSchedule.isInQuietHours(22, 22, 7))
        assertTrue(ReminderSchedule.isInQuietHours(23, 22, 7))
        assertTrue(ReminderSchedule.isInQuietHours(0, 22, 7))
        assertTrue(ReminderSchedule.isInQuietHours(6, 22, 7))
        assertFalse(ReminderSchedule.isInQuietHours(7, 22, 7))
        assertFalse(ReminderSchedule.isInQuietHours(15, 22, 7))
        assertFalse(ReminderSchedule.isInQuietHours(21, 22, 7))
    }

    @Test
    fun nextDailyTriggerAdvancesToNextDayWhenPassed() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 22, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val trigger = ReminderSchedule.nextDailyTriggerMillis(
            hour = 8,
            minute = 0,
            config = ReminderConfig(),
            nowMillis = now,
            timeZone = tz,
        )
        val cal = Calendar.getInstance(tz).apply { timeInMillis = trigger }
        assertEquals(23, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
    }

    @Test
    fun nextDailyTriggerMovesOutsideQuietHours() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 22, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val trigger = ReminderSchedule.nextDailyTriggerMillis(
            hour = 23,
            minute = 30,
            config = ReminderConfig(quietStartHour = 22, quietEndHour = 7),
            nowMillis = now,
            timeZone = tz,
        )
        val cal = Calendar.getInstance(tz).apply { timeInMillis = trigger }
        assertFalse(ReminderSchedule.isInQuietHours(cal.get(Calendar.HOUR_OF_DAY), 22, 7))
        assertEquals(7, cal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun lockScreenPrivacyHidesDetailedCopy() {
        val privateCopy = ReminderSchedule.copyFor(ReminderKind.ABSENCE_48H, CoachStyle.DIRECT, hideLockScreenText = true)
        assertEquals("LifeOs", privateCopy.title)
        assertFalse(privateCopy.body.contains("2 days"))

        val publicCopy = ReminderSchedule.copyFor(ReminderKind.ABSENCE_48H, CoachStyle.DIRECT, hideLockScreenText = false)
        assertTrue(publicCopy.title.contains("2 days"))
    }
}
