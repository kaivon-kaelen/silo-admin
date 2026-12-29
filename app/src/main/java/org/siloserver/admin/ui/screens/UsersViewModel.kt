package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.AdminUser
import org.siloserver.admin.data.SessionExpiredException
import org.siloserver.admin.data.UserDetail

data class UsersUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val users: List<AdminUser> = emptyList(),
    val query: String = "",
    val error: String? = null,
    val creating: Boolean = false,
    val createError: String? = null,
    val message: String? = null,
)

class UsersViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(UsersUiState())
    val state: StateFlow<UsersUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.loading && _state.value.refreshing) return
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasUsers = _state.value.users.isNotEmpty()
            _state.update {
                it.copy(
                    loading = !hasUsers,
                    refreshing = hasUsers && !silent,
                    error = null,
                )
            }
            val result = runCatching { repository.listUsers() }
            if (result.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    users = result.getOrNull() ?: current.users,
                    error = if (result.isFailure && current.users.isEmpty()) {
                        result.exceptionOrNull()?.message ?: "Impossible de charger les comptes."
                    } else null,
                )
            }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun clearCreateError() {
        _state.update { it.copy(createError = null) }
    }

    fun createUser(
        username: String,
        email: String,
        password: String,
        role: String,
        downloadAllowed: Boolean,
        requestsAllowed: Boolean,
        createDefaultProfile: Boolean,
        onCreated: () -> Unit,
    ) {
        if (_state.value.creating) return
        viewModelScope.launch {
            _state.update { it.copy(creating = true, createError = null) }
            val result = runCatching {
                repository.createUser(username, email, password, role, downloadAllowed, requestsAllowed, createDefaultProfile)
            }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(creating = false, createError = null, message = "Compte créé.") }
                onCreated()
                val refreshed = runCatching { repository.listUsers() }
                _state.update { it.copy(users = refreshed.getOrNull() ?: it.users) }
            } else {
                _state.update { it.copy(creating = false, createError = error.message ?: "Création impossible.") }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}

data class UserDetailUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val detail: UserDetail? = null,
    val error: String? = null,
    val saving: Boolean = false,
    val saveError: String? = null,
    val deleting: Boolean = false,
    val deleteError: String? = null,
    val resetting: Boolean = false,
    val resetLink: String? = null,
    val resetError: String? = null,
    val message: String? = null,
)

class UserDetailViewModel(
    private val repository: AdminRepository,
    private val userId: String,
) : ViewModel() {
    private val _state = MutableStateFlow(UserDetailUiState())
    val state: StateFlow<UserDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasDetail = _state.value.detail != null
            _state.update { it.copy(loading = !hasDetail, refreshing = hasDetail && !silent, error = null) }
            val result = runCatching { repository.getUser(userId) }
            if (result.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    detail = result.getOrNull() ?: current.detail,
                    error = if (result.isFailure && current.detail == null) {
                        result.exceptionOrNull()?.message ?: "Impossible de charger ce compte."
                    } else null,
                )
            }
        }
    }

    fun updateUser(body: JsonObject, onUpdated: () -> Unit) {
        val detail = _state.value.detail ?: return
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, saveError = null) }
            val result = runCatching { repository.updateUser(detail.id, detail.etag, body) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(saving = false, saveError = null, message = "Compte mis à jour.") }
                onUpdated()
                load(silent = true)
            } else {
                _state.update { it.copy(saving = false, saveError = error.message ?: "Mise à jour impossible.") }
            }
        }
    }

    fun deleteUser(onDeleted: () -> Unit) {
        val detail = _state.value.detail ?: return
        if (_state.value.deleting) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true, deleteError = null) }
            val result = runCatching { repository.deleteUser(detail.id, detail.etag) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(deleting = false, deleteError = null) }
                onDeleted()
            } else {
                _state.update { it.copy(deleting = false, deleteError = error.message ?: "Suppression impossible.") }
            }
        }
    }

    fun requestPasswordReset() {
        val detail = _state.value.detail ?: return
        if (_state.value.resetting) return
        viewModelScope.launch {
            _state.update { it.copy(resetting = true, resetError = null, resetLink = null) }
            val result = runCatching { repository.requestPasswordReset(detail.id) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        resetting = false,
                        resetLink = result.getOrNull() ?: "Lien de réinitialisation généré. Consultez la console si aucun lien n'est affiché.",
                    )
                }
            } else {
                _state.update { it.copy(resetting = false, resetError = error.message ?: "Génération du lien impossible.") }
            }
        }
    }

    fun clearSaveError() = _state.update { it.copy(saveError = null) }
    fun clearReset() = _state.update { it.copy(resetLink = null, resetError = null) }
    fun clearDeleteError() = _state.update { it.copy(deleteError = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }
}
