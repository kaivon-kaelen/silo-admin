package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.IssueCounts
import org.siloserver.admin.data.IssueItem
import org.siloserver.admin.data.SessionExpiredException

data class IssuesUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val filter: String? = "open",
    val counts: IssueCounts? = null,
    val issues: List<IssueItem> = emptyList(),
    val error: String? = null,
    val message: String? = null,
    val actionBusyId: String? = null,
    val actionError: String? = null,
    val deletingId: String? = null,
    val deleteError: String? = null,
)

class IssuesViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(IssuesUiState())
    val state: StateFlow<IssuesUiState> = _state.asStateFlow()
    private var requestSeq = 0

    init {
        fetch("open", showLoading = true)
    }

    fun selectFilter(filter: String?) {
        if (_state.value.filter == filter) return
        fetch(filter, showLoading = true)
    }

    fun refresh() {
        fetch(_state.value.filter, showLoading = false)
    }

    private fun fetch(filter: String?, showLoading: Boolean) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _state.update {
                it.copy(
                    filter = filter,
                    loading = showLoading,
                    refreshing = !showLoading,
                    error = null,
                    issues = if (showLoading) emptyList() else it.issues,
                )
            }
            val countsResult = runCatching { repository.issueCounts() }
            val listResult = runCatching { repository.listIssues(filter) }
            if (seq != requestSeq) return@launch
            if (listResult.exceptionOrNull() is SessionExpiredException || countsResult.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    counts = countsResult.getOrNull() ?: current.counts,
                    issues = listResult.getOrNull() ?: current.issues,
                    error = if (listResult.isFailure && current.issues.isEmpty()) {
                        listResult.exceptionOrNull()?.message ?: "Impossible de charger les signalements."
                    } else null,
                )
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearActionError() = _state.update { it.copy(actionError = null) }
    fun clearDeleteError() = _state.update { it.copy(deleteError = null) }

    fun updateStatus(issue: IssueItem, status: String, note: String?, onDone: () -> Unit) {
        if (_state.value.actionBusyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(actionBusyId = issue.id, actionError = null) }
            val result = runCatching { repository.updateIssue(issue.id, issue.etag, status, note) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        actionBusyId = null,
                        actionError = null,
                        message = when (status) {
                            "resolved" -> "Signalement résolu."
                            "dismissed" -> "Signalement rejeté."
                            "open" -> "Signalement rouvert."
                            else -> "Signalement mis à jour."
                        },
                    )
                }
                onDone()
                fetch(_state.value.filter, showLoading = false)
            } else {
                _state.update { it.copy(actionBusyId = null, actionError = error.message ?: "Mise à jour impossible.") }
            }
        }
    }

    fun quickReopen(issue: IssueItem) {
        if (_state.value.actionBusyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(actionBusyId = issue.id) }
            val result = runCatching { repository.updateIssue(issue.id, issue.etag, "open", null) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        actionBusyId = null,
                        issues = it.issues.filterNot { item -> item.id == issue.id },
                        message = "Signalement rouvert.",
                    )
                }
                fetch(_state.value.filter, showLoading = false)
            } else {
                _state.update { it.copy(actionBusyId = null, message = error.message ?: "Réouverture impossible.") }
            }
        }
    }

    fun reply(issue: IssueItem, body: String, onDone: () -> Unit) {
        if (_state.value.actionBusyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(actionBusyId = issue.id, actionError = null) }
            val result = runCatching { repository.replyIssue(issue.id, body) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(actionBusyId = null, actionError = null, message = "Réponse envoyée.") }
                onDone()
                fetch(_state.value.filter, showLoading = false)
            } else {
                _state.update { it.copy(actionBusyId = null, actionError = error.message ?: "Envoi impossible.") }
            }
        }
    }

    fun deleteIssue(issue: IssueItem, onDone: () -> Unit) {
        if (_state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = issue.id, deleteError = null) }
            val result = runCatching { repository.deleteIssue(issue.id, issue.etag) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        deletingId = null,
                        deleteError = null,
                        issues = it.issues.filterNot { item -> item.id == issue.id },
                        message = "Signalement supprimé.",
                    )
                }
                onDone()
                fetch(_state.value.filter, showLoading = false)
            } else {
                _state.update { it.copy(deletingId = null, deleteError = error.message ?: "Suppression impossible.") }
            }
        }
    }
}
