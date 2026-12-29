package org.siloserver.admin.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.SessionExpiredException
import org.siloserver.admin.data.TaskItem

data class TasksUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val tasks: List<TaskItem> = emptyList(),
    val error: String? = null,
    val message: String? = null,
    val runningKey: String? = null,
)

class TasksViewModel(private val repository: AdminRepository) : ViewModel() {
    private val _state = MutableStateFlow(TasksUiState())
    val state: StateFlow<TasksUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            val hasData = _state.value.tasks.isNotEmpty()
            _state.update { it.copy(loading = !hasData, refreshing = hasData && !silent, error = null) }
            val result = runCatching { repository.listTasks() }
            if (result.exceptionOrNull() is SessionExpiredException) return@launch
            _state.update { current ->
                current.copy(
                    loading = false,
                    refreshing = false,
                    tasks = result.getOrNull() ?: current.tasks,
                    error = if (result.isFailure && current.tasks.isEmpty()) {
                        result.exceptionOrNull()?.message ?: "Impossible de charger les tâches."
                    } else null,
                )
            }
        }
    }

    fun refresh() = load()

    private fun reloadSilently() {
        viewModelScope.launch {
            val result = runCatching { repository.listTasks() }
            _state.update { current -> current.copy(tasks = result.getOrNull() ?: current.tasks) }
        }
    }

    fun runTask(task: TaskItem) {
        if (_state.value.runningKey != null) return
        viewModelScope.launch {
            _state.update { it.copy(runningKey = task.key) }
            val result = runCatching { repository.runTask(task.key) }
            val error = result.exceptionOrNull()
            if (error is SessionExpiredException) return@launch
            if (error == null) {
                _state.update {
                    it.copy(
                        runningKey = null,
                        message = "Tâche « ${task.name} » lancée.",
                    )
                }
                delay(700)
                reloadSilently()
            } else {
                _state.update { it.copy(runningKey = null, message = error.message ?: "Impossible de lancer la tâche.") }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
