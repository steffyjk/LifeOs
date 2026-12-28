package com.steffy.reclaim.data.coach

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Lightweight local preference bridge for flags that do not have a Room column yet (Room v4).
 * HIGH_PROTEIN focus is stored per epoch day here until the v5 schema adds `highProteinDone`.
 */
class PreferencesStore(context: Context? = null) {
    private val prefs = context?.applicationContext
        ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val memory = MutableStateFlow<Map<Long, Boolean>>(emptyMap())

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

    private companion object {
        const val PREFS_NAME = "reclaim_daily_prefs"
        const val KEY_PREFIX = "high_protein_day_"
    }
}
