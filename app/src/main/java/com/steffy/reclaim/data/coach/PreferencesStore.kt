package com.steffy.reclaim.data.coach

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Offline local preferences. Room v5 persists HIGH_PROTEIN per day; these SharedPreferences
 * keys cover UI preferences (theme mode, reminder toggles) and stay backward compatible with v4.
 */
class PreferencesStore(context: Context? = null) {
    private val prefs = context?.applicationContext
        ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val memory = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    private val themeFlow = MutableStateFlow(readThemeMode())

    fun observeHighProtein(epochDay: Long): Flow<Boolean> =
        memory.map { map -> map[epochDay] ?: false }

    fun isHighProteinDone(epochDay: Long): Boolean = currentMap()[epochDay] ?: false

    fun toggleHighProtein(epochDay: Long) {
        setHighProtein(epochDay, !isHighProteinDone(epochDay))
    }

    fun setHighProtein(epochDay: Long, done: Boolean) {
        memory.value = memory.value + (epochDay to done)
        prefs?.edit()?.apply {
            if (done) putBoolean(keyFor(epochDay), true) else remove(keyFor(epochDay))
        }?.apply()
    }

    /** ThemeMode name: DAYLIGHT, EVENING_LAVENDER, or SYSTEM. */
    fun observeThemeMode(): Flow<String> = themeFlow

    fun readThemeMode(): String = prefs?.getString(KEY_THEME_MODE, null) ?: THEME_DAYLIGHT

    fun setThemeMode(mode: String) {
        themeFlow.value = mode
        prefs?.edit()?.putString(KEY_THEME_MODE, mode)?.apply()
    }

    fun clearAll() {
        memory.value = emptyMap()
        prefs?.edit()?.clear()?.apply()
        themeFlow.value = THEME_DAYLIGHT
    }

    private fun currentMap(): Map<Long, Boolean> {
        val stored = prefs?.all
            ?.filterKeys { it.startsWith(KEY_PREFIX) }
            ?.mapNotNull { (key, value) ->
                val day = key.removePrefix(KEY_PREFIX).toLongOrNull() ?: return@mapNotNull null
                if (value == true) day to true else null
            }
            ?.toMap()
            .orEmpty()
        return if (stored.isEmpty()) memory.value else memory.value + stored
    }

    private fun keyFor(epochDay: Long): String = "$KEY_PREFIX$epochDay"

    companion object {
        const val PREFS_NAME = "reclaim_daily_prefs"
        const val KEY_PREFIX = "high_protein_day_"
        const val KEY_THEME_MODE = "theme_mode"
        const val THEME_DAYLIGHT = "DAYLIGHT"
        const val THEME_EVENING_LAVENDER = "EVENING_LAVENDER"
        const val THEME_SYSTEM = "SYSTEM"
    }
}
