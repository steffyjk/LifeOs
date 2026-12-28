package com.steffy.reclaim.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Result wrapper that never throws past a repository boundary (TD-12). */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed class AppError(val userMessage: String) {
    data class Storage(val reason: String) : AppError("Could not access local storage. Please try again.")
    data class Validation(val reason: String) : AppError(reason)
    data class Backup(val reason: String) : AppError("Could not read that backup file. Check the format and try again.")
    data class BackupDecryptionFailed(val reason: String) : AppError("Wrong passphrase or corrupted backup file.")
    data class Unknown(val reason: String) : AppError("Something went wrong. Please try again.")
}

suspend fun <T> safeSuspendCall(block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    AppResult.Failure(AppError.Storage(e.message ?: "storage error"))
}

interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

class DefaultDispatcherProvider : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}

/** Testable clock abstraction. */
interface ClockProvider {
    fun nowMillis(): Long
    fun todayEpochDay(): Long
}

class DefaultClockProvider(private val todayEpochProvider: () -> Long) : ClockProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun todayEpochDay(): Long = todayEpochProvider()
}

/**
 * Emits the current local epoch day and refreshes periodically so late-night foreground
 * sessions roll over past midnight without needing an Activity onResume hook (AUD-C05).
 */
class EpochDayTicker(
    private val clock: ClockProvider,
    private val dispatcher: DispatcherProvider,
) {
    private val _today = MutableStateFlow(clock.todayEpochDay())
    val today: StateFlow<Long> = _today.asStateFlow()

    fun refresh(): Long {
        val day = clock.todayEpochDay()
        if (_today.value != day) _today.value = day
        return day
    }

    suspend fun runForever(onChange: (Long) -> Unit): Nothing {
        while (true) {
            val before = _today.value
            val now = refresh()
            if (now != before) onChange(now)
            delay(60_000L)
        }
    }

    fun observe(): Flow<Long> = today
}
