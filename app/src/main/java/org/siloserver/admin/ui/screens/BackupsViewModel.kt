package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.BackupsState
import org.siloserver.admin.data.SessionExpiredException

data class BackupsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val data: BackupsState? = null,
    val error: String? = null,
    val message: String? = null,
    val starting: Boolean = false,
    val deletingId: String? = null,
    val deleteError: String? = null,
)

class BackupsViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(BackupsUiState())
    val state: StateFlow<BackupsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasData = _state.value.data != null
            _state.update { it.copy(loading = !hasData, refreshing = hasData && !silent, error = null) }
            val result = runCatching { repository.backups() }
            if (result.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    data = result.getOrNull() ?: current.data,
                    error = if (result.isFailure && current.data == null) {
                        result.exceptionOrNull()?.message ?: "Impossible de charger les sauvegardes."
                    } else null,
                )
            }
        }
    }

    fun refresh() = load()

    private fun reloadSilently() {
        viewModelScope.launch {
            val result = runCatching { repository.backups() }
            _state.update { current -> current.copy(data = result.getOrNull() ?: current.data) }
        }
    }

    fun startBackup() {
        if (_state.value.starting) return
        viewModelScope.launch {
            _state.update { it.copy(starting = true) }
            val result = runCatching { repository.startBackup() }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(starting = false, message = "Sauvegarde lancée.") }
                reloadSilently()
            } else {
                _state.update { it.copy(starting = false, message = error.message ?: "Impossible de lancer la sauvegarde.") }
            }
        }
    }

    fun deleteBackup(backupId: String, onDone: () -> Unit) {
        if (_state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = backupId, deleteError = null) }
            val result = runCatching { repository.deleteBackup(backupId) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(deletingId = null, deleteError = null, message = "Sauvegarde supprimée.") }
                onDone()
                reloadSilently()
            } else {
                _state.update { it.copy(deletingId = null, deleteError = error.message ?: "Suppression impossible.") }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearDeleteError() = _state.update { it.copy(deleteError = null) }
}
