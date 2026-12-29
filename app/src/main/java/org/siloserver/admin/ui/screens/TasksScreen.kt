package org.siloserver.admin.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.TaskItem
import org.siloserver.admin.data.formatRelativeFuture
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.EmptyState
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.LoadingState
import org.siloserver.admin.ui.components.Pill
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.components.SectionHeader
import org.siloserver.admin.ui.components.SoftBanner
import org.siloserver.admin.ui.rememberViewModel
import org.siloserver.admin.ui.theme.SiloAmber
import org.siloserver.admin.ui.theme.SiloAmberSoft
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloBlueSoft
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloGreen
import org.siloserver.admin.ui.theme.SiloGreenSoft
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloRed
import org.siloserver.admin.ui.theme.SiloRedSoft
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun TasksScreen(
    repository: AdminRepository,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: TasksViewModel = rememberViewModel { TasksViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.load(silent = true) }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(150)
        viewModel.clearMessage()
    }

    val runningCount = state.tasks.count { it.isRunning }
    val grouped = remember(state.tasks) { state.tasks.groupBy { it.category } }

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    title = "Tâches",
                    subtitle = "${state.tasks.size} tâche${if (state.tasks.size > 1) "s" else ""}${if (runningCount > 0) " · $runningCount en cours" else ""}",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/tasks", "Tâches") },
                )
            },
        ) { padding ->
            when {
                state.loading && state.tasks.isEmpty() -> LoadingState(
                    modifier = Modifier.padding(padding),
                    label = "Chargement des tâches…",
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    item {
                        SoftBanner(
                            text = "Les tâches planifiées s'exécutent sur le serveur. Vous pouvez lancer une tâche manuellement à tout moment.",
                            icon = Icons.Rounded.Schedule,
                        )
                    }
                    state.error?.let { error ->
                        item { ErrorState(message = error, onRetry = { viewModel.refresh() }) }
                    }
                    if (state.tasks.isEmpty() && state.error == null) {
                        item {
                            EmptyState(
                                icon = Icons.Rounded.Schedule,
                                title = "Aucune tâche",
                                text = "Ce serveur n'expose aucune tâche planifiée.",
                            )
                        }
                    } else {
                        grouped.forEach { (category, tasks) ->
                            item(key = "header-$category") {
                                SectionHeader(title = taskCategoryLabel(category))
                            }
                            items(tasks.size, key = { index -> tasks[index].key.ifBlank { "$category-$index" } }) { index ->
                                val task = tasks[index]
                                TaskCard(
                                    task = task,
                                    launching = state.runningKey == task.key,
                                    anyLaunching = state.runningKey != null,
                                    onRun = { viewModel.runTask(task) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun taskCategoryLabel(category: String): String = when (category.lowercase()) {
    "system", "system_tasks" -> "Système"
    "library", "libraries", "scan" -> "Bibliothèques"
    "metadata", "metadata_tasks" -> "Métadonnées"
    "maintenance" -> "Maintenance"
    "backup", "backups" -> "Sauvegardes"
    "request", "requests" -> "Demandes"
    "subtitle", "subtitles" -> "Sous-titres"
    "integration", "integrations" -> "Intégrations"
    "housekeeping", "cleanup" -> "Nettoyage"
    "general", "" -> "Général"
    else -> category.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun taskDescriptionFallback(key: String): String =
    key.replace('_', ' ').replaceFirstChar { it.uppercase() }

@Composable
private fun TaskCard(
    task: TaskItem,
    launching: Boolean,
    anyLaunching: Boolean,
    onRun: () -> Unit,
) {
    val running = task.isRunning
    val (stateContainer, stateContent, stateLabel) = when {
        running -> Triple(SiloBlueSoft, Color(0xFFBFD0FF), if (task.state == "queued") "En file" else "En cours")
        task.lastStatus == "failed" || task.state == "failed" -> Triple(SiloRedSoft, SiloRed, "Échec")
        task.manualOnly -> Triple(SiloSurfaceHigh, SiloMuted, "Manuelle")
        else -> Triple(SiloGreenSoft, SiloGreen, "Planifiée")
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SiloSurfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (task.manualOnly) Icons.Rounded.PlayArrow else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = SiloMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.name.ifBlank { taskDescriptionFallback(task.key) },
                    style = MaterialTheme.typography.titleMedium,
                    color = SiloText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(task.description, style = MaterialTheme.typography.bodySmall, color = SiloMuted)
                }
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(stateLabel, stateContainer, stateContent)
                    if (task.manualOnly) Pill("Lancement manuel", SiloSurfaceHigh, SiloMuted)
                }
            }
        }
        if (running) {
            Spacer(Modifier.height(12.dp))
            val progress = task.progress
            if (progress != null && progress > 0.0) {
                LinearProgressIndicator(
                    progress = { (progress / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = SiloBlue,
                    trackColor = SiloSurfaceHigh,
                )
                Spacer(Modifier.height(5.dp))
                Text("${progress.toInt()} %", style = MaterialTheme.typography.labelSmall, color = SiloMuted)
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = SiloBlue,
                    trackColor = SiloSurfaceHigh,
                )
            }
        }
        val scheduleLine = when {
            running && task.startedAt != null -> "Démarrée ${formatRelativeTime(task.startedAt)}"
            task.manualOnly -> "Lancement manuel uniquement"
            task.nextRunAt != null -> "Prochaine exécution ${formatRelativeFuture(task.nextRunAt)}"
            else -> null
        }
        val lastLine = when {
            task.lastCompletedAt != null && task.lastStatus != null -> {
                val statusText = when (task.lastStatus) {
                    "success", "completed", "succeeded" -> "réussie"
                    "failed", "error" -> "échouée"
                    "cancelled" -> "annulée"
                    else -> task.lastStatus
                }
                "Dernière exécution ${formatRelativeTime(task.lastCompletedAt)} · $statusText"
            }
            task.lastErrorMessage != null -> "Dernière exécution échouée"
            else -> null
        }
        if (scheduleLine != null || lastLine != null) {
            Spacer(Modifier.height(10.dp))
            scheduleLine?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = SiloDim)
                Spacer(Modifier.height(2.dp))
            }
            lastLine?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = if (task.lastStatus == "failed" || task.state == "failed") SiloRed else SiloDim)
            }
        }
        if (!task.lastErrorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SiloRedSoft)
                    .padding(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SiloRed, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(task.lastErrorMessage, style = MaterialTheme.typography.labelSmall, color = SiloRed)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onRun,
            enabled = !running && !anyLaunching,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SiloBlue,
                contentColor = Color.White,
                disabledContainerColor = SiloSurfaceHigh,
                disabledContentColor = SiloMuted,
            ),
        ) {
            if (launching || running) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(if (running) "En cours…" else "Lancement…", fontWeight = FontWeight.SemiBold)
            } else {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Lancer maintenant", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
