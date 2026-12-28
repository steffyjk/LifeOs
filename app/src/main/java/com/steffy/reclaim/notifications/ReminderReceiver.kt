package com.steffy.reclaim.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                ReclaimReminderScheduler.scheduleAll(context)
            }
            else -> {
                val kind = ReminderKind.entries.firstOrNull { it.action == intent.action } ?: return
                val config = ReclaimReminderScheduler.loadConfig(context)
                if (!config.enabled || !config.onboardingCompleted) return
                if (kind == ReminderKind.EVENING_MIRROR && ReclaimReminderScheduler.isTodaySubmitted(context)) {
                    ReclaimReminderScheduler.scheduleAll(context, config)
                    return
                }
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                if (!ReminderSchedule.isInQuietHours(hour, config.quietStartHour, config.quietEndHour)) {
                    ReclaimReminderScheduler.postNotification(context, kind)
                }
                // Re-arm next cycle so daily/absence reminders keep working reliably.
                ReclaimReminderScheduler.scheduleAll(context, config)
            }
        }
    }
}
