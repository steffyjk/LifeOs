package com.steffy.reclaim.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.steffy.reclaim.data.backup.RoomBackupRepository
import com.steffy.reclaim.data.backup.backupErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Immutable
data class BackupUiState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val statusIsError: Boolean = false,
)

class BackupViewModel(
    private val backupRepository: RoomBackupRepository,
    private val onDataRestored: () -> Unit = {},
) : ViewModel() {
    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState

    fun prepareJsonExport(onReady: (Result<String>) -> Unit) {
        viewModelScope.launch {
            _uiState.value = BackupUiState(isBusy = true)
            val result = runCatching { backupRepository.exportJson() }
            _uiState.value = BackupUiState(
                isBusy = false,
                statusMessage = if (result.isSuccess) "Backup ready to save." else "Could not create backup.",
                statusIsError = result.isFailure,
            )
            onReady(result)
        }
    }

    fun prepareEncryptedExport(passphrase: String, onReady: (Result<String>) -> Unit) {
        viewModelScope.launch {
            _uiState.value = BackupUiState(isBusy = true)
            val result = runCatching { backupRepository.exportEncrypted(passphrase) }
            _uiState.value = BackupUiState(
                isBusy = false,
                statusMessage = if (result.isSuccess) {
                    "Encrypted backup ready to save. Keep your passphrase safe — it cannot be recovered."
                } else {
                    result.exceptionOrNull()?.message ?: "Could not create encrypted backup."
                },
                statusIsError = result.isFailure,
            )
            onReady(result)
        }
    }

    fun importJson(raw: String, passphrase: String?) {
        viewModelScope.launch {
            _uiState.value = BackupUiState(isBusy = true)
            val result = runCatching { backupRepository.importJson(raw, passphrase) }
            if (result.isSuccess) {
                val summary = result.getOrNull()!!
                onDataRestored()
                _uiState.value = BackupUiState(
                    isBusy = false,
                    statusMessage = "Restored backup (v${summary.schemaVersion}): " +
                        "${summary.logsRestored} daily logs, ${summary.weightsRestored} weights, " +
                        "${summary.mealEntriesRestored} meals, ${summary.workoutLogsRestored} workouts.",
                    statusIsError = false,
                )
            } else {
                _uiState.value = BackupUiState(
                    isBusy = false,
                    statusMessage = backupErrorMessage(result.exceptionOrNull() ?: Exception()),
                    statusIsError = true,
                )
            }
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            _uiState.value = BackupUiState(isBusy = true)
            val result = runCatching { backupRepository.wipeAllData() }
            onDataRestored()
            _uiState.value = BackupUiState(
                isBusy = false,
                statusMessage = if (result.isSuccess) "All local data deleted." else "Could not delete local data.",
                statusIsError = result.isFailure,
            )
        }
    }

    fun clearStatus() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }
}

class BackupViewModelFactory(
    private val backupRepository: RoomBackupRepository,
    private val onDataRestored: () -> Unit = {},
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return BackupViewModel(backupRepository, onDataRestored) as T
    }
}
