package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.Account
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.ApiException
import org.siloserver.admin.data.Profile
import org.siloserver.admin.data.SessionExpiredException
import org.siloserver.admin.data.SessionStore
import org.siloserver.admin.data.SiloApi

enum class AuthStage { LOADING, SIGNED_OUT, NEEDS_PIN, SIGNED_IN }

data class AuthUiState(
    val stage: AuthStage = AuthStage.LOADING,
    val busy: Boolean = false,
    val error: String? = null,
    val serverUrl: String = "",
    val lastUsername: String = "",
    val account: Account? = null,
    val profile: Profile? = null,
    val pendingProfile: Profile? = null,
)

class AuthViewModel(
    private val repository: AdminRepository,
    private val store: SessionStore,
    api: SiloApi,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AuthUiState(
            serverUrl = store.baseUrl,
            lastUsername = store.lastUsername,
        ),
    )
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        api.onSessionExpired = {
            _state.update {
                it.copy(
                    stage = AuthStage.SIGNED_OUT,
                    busy = false,
                    error = "Votre session a expiré. Reconnectez-vous.",
                    account = null,
                    profile = null,
                    pendingProfile = null,
                )
            }
        }
        restore()
    }

    private fun restore() {
        if (store.refreshToken.isNullOrBlank()) {
            _state.update {
                it.copy(stage = AuthStage.SIGNED_OUT, serverUrl = store.baseUrl, lastUsername = store.lastUsername)
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(stage = AuthStage.LOADING, error = null) }
            try {
                val account = repository.restoreSession()
                finishSignIn(account)
            } catch (error: SessionExpiredException) {
                _state.update {
                    it.copy(stage = AuthStage.SIGNED_OUT, busy = false, error = "Votre session a expiré. Reconnectez-vous.")
                }
            } catch (error: Exception) {
                _state.update {
                    it.copy(stage = AuthStage.SIGNED_OUT, busy = false, error = error.message ?: "Connexion au serveur impossible.")
                }
            }
        }
    }

    fun login(server: String, username: String, password: String) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, serverUrl = server) }
            try {
                val account = repository.login(server, username, password)
                finishSignIn(account)
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        stage = AuthStage.SIGNED_OUT,
                        busy = false,
                        error = error.message ?: "Connexion impossible.",
                        serverUrl = store.baseUrl.ifBlank { server },
                    )
                }
            }
        }
    }

    private suspend fun finishSignIn(account: Account) {
        val profiles = repository.fetchProfiles()
        val primary = profiles.firstOrNull { it.isPrimary }
        if (primary == null) {
            if (profiles.isEmpty()) {
                _state.update {
                    it.copy(
                        stage = AuthStage.SIGNED_IN,
                        busy = false,
                        error = null,
                        account = account,
                        profile = null,
                        pendingProfile = null,
                        serverUrl = store.baseUrl,
                        lastUsername = account.username,
                    )
                }
                return
            }
            runCatching { repository.logout() }
            throw ApiException(400, "Aucun profil principal n'est disponible pour ce compte administrateur.")
        }
        if (primary.hasPin) {
            _state.update {
                it.copy(
                    stage = AuthStage.NEEDS_PIN,
                    busy = false,
                    error = null,
                    account = account,
                    pendingProfile = primary,
                    serverUrl = store.baseUrl,
                    lastUsername = account.username,
                )
            }
        } else {
            store.saveProfile(primary, null)
            _state.update {
                it.copy(
                    stage = AuthStage.SIGNED_IN,
                    busy = false,
                    error = null,
                    account = account,
                    profile = primary,
                    pendingProfile = null,
                    serverUrl = store.baseUrl,
                    lastUsername = account.username,
                )
            }
        }
    }

    fun submitPin(pin: String) {
        val profile = _state.value.pendingProfile ?: return
        if (_state.value.busy) return
        if (pin.isBlank()) {
            _state.update { it.copy(error = "Saisissez le code PIN du profil.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            try {
                val token = repository.verifyProfilePin(profile.id, pin)
                store.saveProfile(profile, token)
                _state.update {
                    it.copy(
                        stage = AuthStage.SIGNED_IN,
                        busy = false,
                        error = null,
                        profile = profile,
                        pendingProfile = null,
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(busy = false, error = error.message ?: "Vérification impossible.") }
            }
        }
    }

    fun logout() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            repository.logout()
            _state.value = AuthUiState(
                stage = AuthStage.SIGNED_OUT,
                serverUrl = store.baseUrl,
                lastUsername = store.lastUsername,
                error = null,
            )
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
