package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.SessionExpiredException
import org.siloserver.admin.data.SettingsSnapshot

data class SettingsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val snapshot: SettingsSnapshot? = null,
    val query: String = "",
    val error: String? = null,
    val message: String? = null,
    val saving: Boolean = false,
    val saveError: String? = null,
    val restartKeys: Set<String> = emptySet(),
)

class SettingsViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasData = _state.value.snapshot != null
            _state.update { it.copy(loading = !hasData, refreshing = hasData && !silent, error = null) }
            val result = runCatching { repository.getSettings() }
            if (result.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    snapshot = result.getOrNull() ?: current.snapshot,
                    error = if (result.isFailure && current.snapshot == null) {
                        result.exceptionOrNull()?.message ?: "Impossible de charger les réglages."
                    } else null,
                )
            }
        }
    }

    fun refresh() = load()

    private fun reloadSilently() {
        viewModelScope.launch {
            val result = runCatching { repository.getSettings() }
            _state.update { current -> current.copy(snapshot = result.getOrNull() ?: current.snapshot) }
        }
    }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }
    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearSaveError() = _state.update { it.copy(saveError = null) }

    fun updateSetting(key: String, value: String, onDone: () -> Unit) {
        val snapshot = _state.value.snapshot ?: return
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, saveError = null) }
            val result = runCatching { repository.updateSetting(key, value, snapshot.etag ?: "*") }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                val restart = result.getOrNull()?.restartRequired == true
                _state.update { current ->
                    val updated = current.snapshot?.let { snap ->
                        snap.copy(values = snap.values + (key to value))
                    }
                    current.copy(
                        saving = false,
                        saveError = null,
                        snapshot = updated,
                        restartKeys = if (restart) current.restartKeys + key else current.restartKeys,
                        message = if (restart) {
                            "Réglage enregistré. Un redémarrage du serveur est requis."
                        } else {
                            "Réglage enregistré."
                        },
                    )
                }
                onDone()
                reloadSilently()
            } else {
                _state.update { it.copy(saving = false, saveError = error.message ?: "Enregistrement impossible.") }
            }
        }
    }
}

fun settingsCategoryLabel(category: String): String = when (category.lowercase()) {
    "playback" -> "Lecture"
    "library", "libraries", "scanner", "scan" -> "Bibliothèques et scan"
    "subtitles", "subtitle" -> "Sous-titres"
    "requests" -> "Demandes de médias"
    "issues" -> "Signalements"
    "backups", "backup" -> "Sauvegardes"
    "notifications", "notification" -> "Notifications"
    "metadata", "providers", "provider" -> "Métadonnées et fournisseurs"
    "auth", "security", "authentication" -> "Sécurité et authentification"
    "server", "system", "general" -> "Serveur"
    "network", "http", "tls" -> "Réseau"
    "transcode", "transcoding" -> "Transcodage"
    "live" -> "TV en direct"
    "downloads", "download" -> "Téléchargements"
    "recommendations" -> "Recommandations"
    "discovery" -> "Découverte"
    "devices" -> "Appareils"
    "profiles", "profile" -> "Profils"
    "api", "api_keys" -> "API"
    "logs", "logging" -> "Journaux"
    "cache" -> "Cache"
    "email", "smtp" -> "E-mail"
    "integrations", "plugins" -> "Intégrations"
    "" -> "Général"
    else -> category.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

fun isSecretSettingKey(key: String): Boolean {
    val lower = key.lowercase()
    return lower.contains("secret") || lower.contains("password") || lower.contains("token") ||
        lower.contains("api_key") || lower.contains("apikey") || lower.contains("credential") ||
        lower.endsWith("_key") || lower.contains("private_key")
}
