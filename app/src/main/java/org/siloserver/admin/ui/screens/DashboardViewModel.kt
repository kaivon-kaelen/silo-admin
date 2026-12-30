package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.DashboardStats
import org.siloserver.admin.data.DownloadsStats
import org.siloserver.admin.data.LibraryItem
import org.siloserver.admin.data.PlaybackSessionItem
import org.siloserver.admin.data.ServerStatus
import org.siloserver.admin.data.SessionExpiredException
import org.siloserver.admin.data.Timeseries
import org.siloserver.admin.data.TopActivity

data class DashboardUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val stats: DashboardStats? = null,
    val sessions: List<PlaybackSessionItem> = emptyList(),
    val libraries: List<LibraryItem> = emptyList(),
    val timeseries: Timeseries? = null,
    val top: TopActivity? = null,
    val downloads: DownloadsStats? = null,
    val status: ServerStatus? = null,
    val build: String? = null,
    val rangeHours: Int = 24,
    val chartLoading: Boolean = false,
    val scanningAll: Boolean = false,
    val message: String? = null,
)

class DashboardViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        load(refresh = false)
    }

    private var requestInFlight = false

    fun load(refresh: Boolean = false) {
        if (requestInFlight) return
        requestInFlight = true
        viewModelScope.launch {
            try {
                val firstLoad = _state.value.stats == null
                _state.update {
                    if (firstLoad) it.copy(loading = true, error = null)
                    else it.copy(refreshing = true, error = null)
                }
                val hours = _state.value.rangeHours

                val result = coroutineScope {
                    val stats = async { runCatching { repository.stats(refresh) } }
                    val sessions = async { runCatching { repository.sessions(20) } }
                    val libraries = async { runCatching { repository.listLibraries() } }
                    val timeseries = async { runCatching { repository.timeseries(hours) } }
                    val top = async { runCatching { repository.topActivity(7, 5) } }
                    val downloads = async { runCatching { repository.downloadsStats() } }
                    val status = async { runCatching { repository.serverStatus() } }
                    val build = async { runCatching { repository.buildLabel() } }
                    DashboardBundle(
                        stats = stats.await(),
                        sessions = sessions.await(),
                        libraries = libraries.await(),
                        timeseries = timeseries.await(),
                        top = top.await(),
                        downloads = downloads.await(),
                        status = status.await(),
                        build = build.await(),
                    )
                }

                val statsError = result.stats.exceptionOrNull()
                if (statsError is SessionExpiredException) return@launch
                val statsValue = result.stats.getOrNull()
                _state.update { current ->
                    current.copy(
                        loading = false,
                        refreshing = false,
                        stats = statsValue ?: current.stats,
                        sessions = result.sessions.getOrNull() ?: current.sessions,
                        libraries = result.libraries.getOrNull() ?: current.libraries,
                        timeseries = result.timeseries.getOrNull() ?: current.timeseries,
                        top = result.top.getOrNull() ?: current.top,
                        downloads = result.downloads.getOrNull() ?: current.downloads,
                        status = result.status.getOrNull() ?: current.status,
                        build = result.build.getOrNull() ?: current.build,
                        error = when {
                            statsValue != null -> null
                            current.stats != null -> null
                            statsError != null -> statsError.message ?: "Impossible de charger les statistiques."
                            else -> null
                        },
                    )
                }
            } finally {
                requestInFlight = false
            }
        }
    }

    fun setRange(hours: Int) {
        if (_state.value.rangeHours == hours) return
        _state.update { it.copy(rangeHours = hours, chartLoading = true) }
        viewModelScope.launch {
            val result = runCatching { repository.timeseries(hours) }
            if (result.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                if (current.rangeHours != hours) current
                else current.copy(
                    timeseries = result.getOrNull() ?: current.timeseries,
                    chartLoading = false,
                    message = result.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun scanAllLibraries() {
        if (_state.value.scanningAll) return
        viewModelScope.launch {
            _state.update { it.copy(scanningAll = true) }
            val result = runCatching { repository.scanAllLibraries() }
            _state.update {
                it.copy(
                    scanningAll = false,
                    message = result.fold(
                        onSuccess = { "Scan de toutes les bibliothèques lancé." },
                        onFailure = { error -> error.message ?: "Impossible de lancer le scan." },
                    ),
                )
            }
        }
    }

    fun terminateSession(sessionId: String) {
        viewModelScope.launch {
            val result = runCatching { repository.terminateSession(sessionId, "Arrêt depuis Silo Admin") }
            _state.update {
                it.copy(message = result.fold(
                    onSuccess = { "Session arrêtée." },
                    onFailure = { error -> error.message ?: "Impossible d'arrêter la session." },
                ))
            }
            load(refresh = false)
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}

private data class DashboardBundle(
    val stats: Result<DashboardStats>,
    val sessions: Result<List<PlaybackSessionItem>>,
    val libraries: Result<List<LibraryItem>>,
    val timeseries: Result<Timeseries>,
    val top: Result<TopActivity>,
    val downloads: Result<DownloadsStats>,
    val status: Result<ServerStatus>,
    val build: Result<String?>,
)
