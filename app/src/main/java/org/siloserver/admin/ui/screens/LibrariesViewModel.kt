package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.LibraryItem

data class LibrariesUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val libraries: List<LibraryItem> = emptyList(),
    val error: String? = null,
    val message: String? = null,
    val saving: Boolean = false,
    val formError: String? = null,
    val deletingId: String? = null,
    val deleteError: String? = null,
    val actionBusyId: String? = null,
    val scanningAll: Boolean = false,
)

class LibrariesViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(LibrariesUiState())
    val state: StateFlow<LibrariesUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasData = _state.value.libraries.isNotEmpty()
            _state.update { it.copy(loading = !hasData, refreshing = hasData && !silent, error = null) }
            val result = runCatching { repository.listLibraries() }
            if (result.exceptionOrNull() is org.siloserver.admin.data.SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    libraries = result.getOrNull() ?: current.libraries,
                    error = if (result.isFailure && current.libraries.isEmpty()) {
                        result.exceptionOrNull()?.message ?: "Impossible de charger les bibliothèques."
                    } else null,
                )
            }
        }
    }

    private fun reloadSilently() {
        viewModelScope.launch {
            val result = runCatching { repository.listLibraries() }
            _state.update { current -> current.copy(libraries = result.getOrNull() ?: current.libraries) }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearFormError() = _state.update { it.copy(formError = null) }
    fun clearDeleteError() = _state.update { it.copy(deleteError = null) }

    fun createLibrary(name: String, type: String, paths: List<String>, onCreated: () -> Unit) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            val result = runCatching { repository.createLibrary(name, type, paths) }
            val error = result.exceptionOrNull()
            if (error is org.siloserver.admin.data.SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(saving = false, formError = null, message = "Bibliothèque créée. Le premier scan est lancé.") }
                onCreated()
                reloadSilently()
            } else {
                _state.update { it.copy(saving = false, formError = error.message ?: "Création impossible.") }
            }
        }
    }

    fun updateLibrary(libraryId: String, body: JsonObject, onUpdated: () -> Unit) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            val result = runCatching { repository.updateLibrary(libraryId, body) }
            val error = result.exceptionOrNull()
            if (error is org.siloserver.admin.data.SessionExpiredException) return@launch
            if (error == null) {
                _state.update { it.copy(saving = false, formError = null, message = "Bibliothèque mise à jour.") }
                onUpdated()
                reloadSilently()
            } else {
                _state.update { it.copy(saving = false, formError = error.message ?: "Mise à jour impossible.") }
            }
        }
    }

    fun deleteLibrary(libraryId: String, onDeleted: () -> Unit) {
        if (_state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = libraryId, deleteError = null) }
            val result = runCatching { repository.deleteLibrary(libraryId) }
            val error = result.exceptionOrNull()
            if (error is org.siloserver.admin.data.SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        deletingId = null,
                        deleteError = null,
                        libraries = it.libraries.filterNot { lib -> lib.id == libraryId },
                        message = "Suppression de la bibliothèque demandée.",
                    )
                }
                onDeleted()
            } else {
                _state.update { it.copy(deletingId = null, deleteError = error.message ?: "Suppression impossible.") }
            }
        }
    }

    fun scanLibrary(library: LibraryItem) {
        if (_state.value.actionBusyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(actionBusyId = library.id) }
            val result = runCatching { repository.scanLibrary(library.id) }
            _state.update {
                it.copy(
                    actionBusyId = null,
                    message = result.fold(
                        onSuccess = { "Scan lancé pour « ${library.name} »." },
                        onFailure = { error -> error.message ?: "Impossible de lancer le scan." },
                    ),
                )
            }
            reloadSilently()
        }
    }

    fun refreshMetadata(library: LibraryItem) {
        if (_state.value.actionBusyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(actionBusyId = library.id) }
            val result = runCatching { repository.refreshLibraryMetadata(library.id) }
            _state.update {
                it.copy(
                    actionBusyId = null,
                    message = result.fold(
                        onSuccess = { "Actualisation des métadonnées lancée pour « ${library.name} »." },
                        onFailure = { error -> error.message ?: "Impossible de lancer l'actualisation." },
                    ),
                )
            }
            reloadSilently()
        }
    }

    fun scanAll() {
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
            reloadSilently()
        }
    }
}

fun libraryPathsJson(paths: List<String>) = buildJsonArray { paths.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }

fun libraryUpdateBody(name: String, paths: List<String>, enabled: Boolean, realtime: Boolean): JsonObject = buildJsonObject {
    put("name", name.trim())
    put("paths", libraryPathsJson(paths))
    put("enabled", enabled)
    put("realtime_monitoring", realtime)
}
