package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.AuditLogItem
import org.siloserver.admin.data.LogItem
import org.siloserver.admin.data.SessionExpiredException

data class LogsUiState(
    val tab: String = "app",
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val logs: List<LogItem> = emptyList(),
    val audit: List<AuditLogItem> = emptyList(),
    val level: String? = null,
    val query: String = "",
    val error: String? = null,
)

class LogsViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(LogsUiState())
    val state: StateFlow<LogsUiState> = _state.asStateFlow()
    private var requestSeq = 0
    private var searchJob: Job? = null

    init {
        fetch(showLoading = true)
    }

    fun selectTab(tab: String) {
        if (_state.value.tab == tab) return
        _state.update { it.copy(tab = tab, error = null) }
        fetch(showLoading = true)
    }

    fun selectLevel(level: String?) {
        if (_state.value.level == level) return
        _state.update { it.copy(level = level) }
        fetch(showLoading = true)
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(450)
            fetch(showLoading = false)
        }
    }

    fun refresh() {
        fetch(showLoading = false)
    }

    private fun fetch(showLoading: Boolean) {
        val tab = _state.value.tab
        val seq = ++requestSeq
        viewModelScope.launch {
            val hasData = if (tab == "app") _state.value.logs.isNotEmpty() else _state.value.audit.isNotEmpty()
            _state.update {
                it.copy(
                    loading = showLoading,
                    refreshing = hasData && !showLoading,
                    error = null,
                )
            }
            if (tab == "app") {
                val result = runCatching { repository.appLogs(_state.value.level, _state.value.query) }
                if (seq != requestSeq) return@launch
                if (result.exceptionOrNull() is SessionExpiredException) return@launch
                _state.update { current ->
                    current.copy(
                        loading = false,
                        refreshing = false,
                        logs = result.getOrNull() ?: current.logs,
                        error = if (result.isFailure) result.exceptionOrNull()?.message ?: "Impossible de charger les journaux." else null,
                    )
                }
            } else {
                val result = runCatching { repository.auditLogs() }
                if (seq != requestSeq) return@launch
                if (result.exceptionOrNull() is SessionExpiredException) return@launch
                _state.update { current ->
                    current.copy(
                        loading = false,
                        refreshing = false,
                        audit = result.getOrNull() ?: current.audit,
                        error = if (result.isFailure) result.exceptionOrNull()?.message ?: "Impossible de charger le journal d'audit." else null,
                    )
                }
            }
        }
    }
}
