package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.MediaRequestItem
import org.siloserver.admin.data.RequestCounts
import org.siloserver.admin.data.SessionExpiredException

data class RequestsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val view: String? = "needs_approval",
    val counts: RequestCounts? = null,
    val requests: List<MediaRequestItem> = emptyList(),
    val error: String? = null,
    val message: String? = null,
    val actionBusyId: String? = null,
    val actionError: String? = null,
)

class RequestsViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(RequestsUiState())
    val state: StateFlow<RequestsUiState> = _state.asStateFlow()
    private var requestSeq = 0

    init {
        fetch("needs_approval", showLoading = true)
    }

    fun selectView(view: String?) {
        if (_state.value.view == view) return
        fetch(view, showLoading = true)
    }

    fun refresh() {
        fetch(_state.value.view, showLoading = false)
    }

    private fun fetch(view: String?, showLoading: Boolean) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _state.update {
                it.copy(
                    view = view,
                    loading = showLoading,
                    refreshing = !showLoading,
                    error = null,
                    requests = if (showLoading) emptyList() else it.requests,
                )
            }
            val countsResult = runCatching { repository.requestCounts() }
            val listResult = runCatching { repository.listRequests(view) }
            if (seq != requestSeq) return@launch
            if (listResult.exceptionOrNull() is SessionExpiredException || countsResult.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    counts = countsResult.getOrNull() ?: current.counts,
                    requests = listResult.getOrNull() ?: current.requests,
                    error = if (listResult.isFailure && current.requests.isEmpty()) {
                        listResult.exceptionOrNull()?.message ?: "Impossible de charger les demandes."
                    } else null,
                )
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearActionError() = _state.update { it.copy(actionError = null) }

    fun dialogAction(request: MediaRequestItem, action: String, reason: String?, onDone: () -> Unit) {
        if (_state.value.actionBusyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(actionBusyId = request.id, actionError = null) }
            val result = runCatching { repository.requestAction(request.id, action, reason) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        actionBusyId = null,
                        actionError = null,
                        message = when (action) {
                            "approve" -> "Demande approuvée."
                            "decline" -> "Demande refusée."
                            else -> "Demande mise à jour."
                        },
                    )
                }
                onDone()
                fetch(_state.value.view, showLoading = false)
            } else {
                _state.update { it.copy(actionBusyId = null, actionError = error.message ?: "Action impossible.") }
            }
        }
    }

    fun simpleAction(request: MediaRequestItem, action: String) {
        if (_state.value.actionBusyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(actionBusyId = request.id) }
            val result = runCatching { repository.requestAction(request.id, action) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            _state.update {
                it.copy(
                    actionBusyId = null,
                    message = result.fold(
                        onSuccess = {
                            when (action) {
                                "cancel" -> "Demande annulée."
                                "retry" -> "Demande relancée."
                                else -> "Demande mise à jour."
                            }
                        },
                        onFailure = { err -> err.message ?: "Action impossible." },
                    ),
                )
            }
            fetch(_state.value.view, showLoading = false)
        }
    }
}
