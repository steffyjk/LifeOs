package com.steffy.reclaim.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.steffy.reclaim.MainActivity
import com.steffy.reclaim.domain.MentorTone

object ReclaimReminderScheduler {
    const val CHANNEL_ID = "reclaim_reminders"
    private const val PREFS_NAME = "reclaim_reminders_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HIDE_LOCK = "hide_lock"
    private const val KEY_TONE = "tone"
    private const val KEY_LAST_OPEN = "last_open"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Check-Ins",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Morning promise, Evening Mirror, and 48h comeback nudges."
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    fun loadConfig(context: Context): ReminderConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ReminderConfig(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            hideLockScreenText = prefs.getBoolean(KEY_HIDE_LOCK, true),
        )
    }

    fun loadTone(context: Context): MentorTone {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_TONE, MentorTone.BALANCED.name)
        return MentorTone.entries.firstOrNull { it.name == raw } ?: MentorTone.BALANCED
    }

    fun savePreferences(
        context: Context,
        enabled: Boolean? = null,
        hideLockScreenText: Boolean? = null,
        tone: MentorTone? = null,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            enabled?.let { putBoolean(KEY_ENABLED, it) }
            hideLockScreenText?.let { putBoolean(KEY_HIDE_LOCK, it) }
            tone?.let { putString(KEY_TONE, it.name) }
        }.apply()
        val updated = loadConfig(context)
        if (updated.enabled) {
            scheduleAll(context, updated)
        } else {
            cancelAll(context)
        }
    }

    fun recordAppOpened(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_OPEN, nowMillis)
            .apply()
        val config = loadConfig(context)
        if (config.enabled) {
            scheduleAll(context, config, nowMillis)
        }
    }

    fun scheduleAll(
        context: Context,
        config: ReminderConfig = loadConfig(context),
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        ensureChannel(context)
        if (!config.enabled) {
            cancelAll(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        setAlarm(
            context,
            alarmManager,
            ReminderKind.MORNING,
            ReminderSchedule.nextDailyTriggerMillis(config.morningHour, config.morningMinute, config, nowMillis),
        )
        setAlarm(
            context,
            alarmManager,
            ReminderKind.EVENING_MIRROR,
            ReminderSchedule.nextDailyTriggerMillis(config.eveningHour, config.eveningMinute, config, nowMillis),
        )
        setAlarm(
            context,
            alarmManager,
            ReminderKind.ABSENCE_48H,
            ReminderSchedule.nextAbsenceTriggerMillis(config, nowMillis),
        )
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        ReminderKind.entries.forEach { kind ->
            alarmManager.cancel(pendingIntentFor(context, kind))
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun postNotification(context: Context, kind: ReminderKind) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val config = loadConfig(context)
        val tone = loadTone(context)
        val copy = ReminderSchedule.copyFor(kind, tone, config.hideLockScreenText)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            kind.notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.steffy.reclaim.R.drawable.ic_reclaim_notification)
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setVisibility(
                if (config.hideLockScreenText) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC,
            )
            .build()

        NotificationManagerCompat.from(context).notify(kind.notificationId, notification)
    }

    private fun setAlarm(
        context: Context,
        alarmManager: AlarmManager,
        kind: ReminderKind,
        triggerAtMillis: Long,
    ) {
        val pi = pendingIntentFor(context, kind)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    private fun pendingIntentFor(context: Context, kind: ReminderKind): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = kind.action
        }
        return PendingIntent.getBroadcast(
            context,
            kind.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
