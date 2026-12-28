package com.steffy.reclaim.domain

import java.util.Locale

/** Parses and formats local clock times as "HH:mm" (24-hour). */
object TimeFormat {
    const val DEFAULT_WAKE_MINUTES = 7 * 60
    const val DEFAULT_SLEEP_MINUTES = 23 * 60

    fun parseHhMm(value: String): Int? {
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(value.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    fun formatHhMm(minutesOfDay: Int): String {
        val normalized = ((minutesOfDay % (24 * 60)) + (24 * 60)) % (24 * 60)
        return String.format(Locale.US, "%02d:%02d", normalized / 60, normalized % 60)
    }

    fun normalizeOrDefault(value: String, defaultMinutes: Int): String =
        formatHhMm(parseHhMm(value) ?: defaultMinutes)
}
