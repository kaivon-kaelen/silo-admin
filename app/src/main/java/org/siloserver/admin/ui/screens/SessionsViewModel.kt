package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.DeviceItem
import org.siloserver.admin.data.PlaybackSessionItem
import org.siloserver.admin.data.SessionExpiredException

data class SessionsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val sessions: List<PlaybackSessionItem> = emptyList(),
    val devices: List<DeviceItem> = emptyList(),
    val error: String? = null,
    val message: String? = null,
    val terminatingId: String? = null,
    val terminateError: String? = null,
)

class SessionsViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(SessionsUiState())
    val state: StateFlow<SessionsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasData = _state.value.sessions.isNotEmpty() || _state.value.devices.isNotEmpty()
            _state.update { it.copy(loading = !hasData, refreshing = hasData && !silent, error = null) }
            val sessionsResult = runCatching { repository.sessions(50) }
            val devicesResult = runCatching { repository.devices() }
            if (sessionsResult.exceptionOrNull() is SessionExpiredException || devicesResult.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                val failed = sessionsResult.isFailure && devicesResult.isFailure
                current.copy(
                    loading = false,
                    refreshing = false,
                    sessions = sessionsResult.getOrNull() ?: current.sessions,
                    devices = devicesResult.getOrNull() ?: current.devices,
                    error = if (failed) {
                        sessionsResult.exceptionOrNull()?.message ?: "Impossible de charger les sessions."
                    } else null,
                )
            }
        }
    }

    fun refresh() = load()

    private fun reloadSilently() {
        viewModelScope.launch {
            val sessionsResult = runCatching { repository.sessions(50) }
            val devicesResult = runCatching { repository.devices() }
            _state.update { current ->
                current.copy(
                    sessions = sessionsResult.getOrNull() ?: current.sessions,
                    devices = devicesResult.getOrNull() ?: current.devices,
                )
            }
        }
    }

    fun terminateSession(session: PlaybackSessionItem, reason: String?, onDone: () -> Unit) {
        if (_state.value.terminatingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(terminatingId = session.sessionId, terminateError = null) }
            val result = runCatching { repository.terminateSession(session.sessionId, reason) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        terminatingId = null,
                        terminateError = null,
                        message = "Session arrêtée.",
                    )
                }
                onDone()
                reloadSilently()
            } else {
                _state.update { it.copy(terminatingId = null, terminateError = error.message ?: "Impossible d'arrêter la session.") }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearTerminateError() = _state.update { it.copy(terminateError = null) }
}
