package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.ApiKeyCapabilities
import org.siloserver.admin.data.ApiKeyItem
import org.siloserver.admin.data.CreatedApiKey
import org.siloserver.admin.data.SessionExpiredException

data class ApiKeysUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val keys: List<ApiKeyItem> = emptyList(),
    val capabilities: ApiKeyCapabilities? = null,
    val error: String? = null,
    val message: String? = null,
    val creating: Boolean = false,
    val createError: String? = null,
    val created: CreatedApiKey? = null,
    val deletingId: String? = null,
    val deleteError: String? = null,
)

class ApiKeysViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(ApiKeysUiState())
    val state: StateFlow<ApiKeysUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasData = _state.value.keys.isNotEmpty() || _state.value.capabilities != null
            _state.update { it.copy(loading = !hasData, refreshing = hasData && !silent, error = null) }
            val capsResult = runCatching { repository.apiKeyCapabilities() }
            val keysResult = runCatching { repository.listApiKeys() }
            if (capsResult.exceptionOrNull() is SessionExpiredException || keysResult.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    capabilities = capsResult.getOrNull() ?: current.capabilities,
                    keys = keysResult.getOrNull() ?: current.keys,
                    error = if (keysResult.isFailure && current.keys.isEmpty()) {
                        keysResult.exceptionOrNull()?.message ?: "Impossible de charger les clés API."
                    } else null,
                )
            }
        }
    }

    fun refresh() = load()

    private fun reloadSilently() {
        viewModelScope.launch {
            val keysResult = runCatching { repository.listApiKeys() }
            val capsResult = runCatching { repository.apiKeyCapabilities() }
            _state.update { current ->
                current.copy(
                    keys = keysResult.getOrNull() ?: current.keys,
                    capabilities = capsResult.getOrNull() ?: current.capabilities,
                )
            }
        }
    }

    fun createApiKey(label: String, scopes: List<String>, onCreated: () -> Unit) {
        if (_state.value.creating) return
        viewModelScope.launch {
            _state.update { it.copy(creating = true, createError = null) }
            val result = runCatching { repository.createApiKey(label, scopes) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(creating = false, createError = null, created = result.getOrNull()) }
                onCreated()
                reloadSilently()
            } else {
                _state.update { it.copy(creating = false, createError = error.message ?: "Création impossible.") }
            }
        }
    }

    fun deleteApiKey(keyId: String, onDone: () -> Unit) {
        if (_state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = keyId, deleteError = null) }
            val result = runCatching { repository.deleteApiKey(keyId) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        deletingId = null,
                        deleteError = null,
                        keys = it.keys.filterNot { key -> key.id == keyId },
                        message = "Clé API révoquée.",
                    )
                }
                onDone()
                reloadSilently()
            } else {
                _state.update { it.copy(deletingId = null, deleteError = error.message ?: "Révocation impossible.") }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearCreateError() = _state.update { it.copy(createError = null) }
    fun clearCreated() = _state.update { it.copy(created = null) }
    fun clearDeleteError() = _state.update { it.copy(deleteError = null) }
}
