package org.siloserver.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.AuditLogItem
import org.siloserver.admin.data.LogItem
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.data.formatTime
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.AppTextField
import org.siloserver.admin.ui.components.EmptyState
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.LoadingState
import org.siloserver.admin.ui.components.Pill
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.rememberViewModel
import org.siloserver.admin.ui.theme.SiloAmber
import org.siloserver.admin.ui.theme.SiloAmberSoft
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloBlueSoft
import org.siloserver.admin.ui.theme.SiloBorder
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloGreen
import org.siloserver.admin.ui.theme.SiloGreenSoft
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloRed
import org.siloserver.admin.ui.theme.SiloRedSoft
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloTeal
import org.siloserver.admin.ui.theme.SiloTealSoft
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun LogsScreen(
    repository: AdminRepository,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: LogsViewModel = rememberViewModel { LogsViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    title = "Journaux",
                    subtitle = if (state.tab == "app") "Journal applicatif" else "Journal d'audit",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = {
                        if (state.tab == "app") onOpenConsole("/admin/logs", "Journaux") else onOpenConsole("/admin/logs/audit", "Audit")
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LogsTabButton("Application", state.tab == "app", Modifier.weight(1f)) { viewModel.selectTab("app") }
                    LogsTabButton("Audit", state.tab == "audit", Modifier.weight(1f)) { viewModel.selectTab("audit") }
                }
                Spacer(Modifier.height(8.dp))
                if (state.tab == "app") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        AppTextField(
                            value = state.query,
                            onValueChange = { viewModel.setQuery(it) },
                            label = "Rechercher dans les journaux",
                            placeholder = "Message, composant, identifiant…",
                            leadingIcon = Icons.Rounded.Search,
                            trailingIcon = if (state.query.isNotBlank()) {
                                {
                                    IconButton(onClick = { viewModel.setQuery("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Effacer", tint = SiloMuted)
                                    }
                                }
                            } else null,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val levels = listOf(
                            null to "Tous",
                            "debug" to "Debug",
                            "info" to "Info",
                            "warn" to "Avertissement",
                            "error" to "Erreur",
                        )
                        levels.forEach { (value, label) ->
                            LevelPill(label = label, selected = state.level == value, onClick = { viewModel.selectLevel(value) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                when {
                    state.loading && ((state.tab == "app" && state.logs.isEmpty()) || (state.tab == "audit" && state.audit.isEmpty())) ->
                        LoadingState(label = "Chargement des journaux…")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        state.error?.let { error ->
                            item { ErrorState(message = error, onRetry = { viewModel.refresh() }) }
                        }
                        if (state.tab == "app") {
                            if (state.logs.isEmpty() && state.error == null) {
                                item {
                                    EmptyState(
                                        icon = Icons.Rounded.Article,
                                        title = "Aucune entrée",
                                        text = if (state.query.isNotBlank() || state.level != null) "Aucune ligne ne correspond à ces filtres." else "Le journal applicatif est vide pour le moment.",
                                    )
                                }
                            } else {
                                items(state.logs.size, key = { index -> "${state.logs[index].id}-$index" }) { index ->
                                    LogCard(state.logs[index])
                                }
                            }
                        } else {
                            if (state.audit.isEmpty() && state.error == null) {
                                item {
                                    EmptyState(
                                        icon = Icons.Rounded.History,
                                        title = "Aucune action enregistrée",
                                        text = "Les actions d'administration apparaîtront ici.",
                                    )
                                }
                            } else {
                                items(state.audit.size, key = { index -> "${state.audit[index].id}-$index" }) { index ->
                                    AuditCard(state.audit[index])
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogsTabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) SiloBlueSoft else SiloSurfaceHigh,
        border = BorderStroke(1.dp, if (selected) SiloBlue else SiloBorder),
    ) {
        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color(0xFFD6E0FF) else SiloMuted,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun LevelPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) SiloBlueSoft else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) SiloBlue else SiloBorder),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFFD6E0FF) else SiloMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun LogCard(log: LogItem) {
    val (container, content) = when (log.level) {
        "error", "fatal", "critical" -> SiloRedSoft to SiloRed
        "warn", "warning" -> SiloAmberSoft to SiloAmber
        "info" -> SiloBlueSoft to Color(0xFFBFD0FF)
        else -> SiloSurfaceHigh to SiloMuted
    }
    val levelLabel = when (log.level) {
        "error", "fatal", "critical" -> "Erreur"
        "warn", "warning" -> "Alerte"
        "info" -> "Info"
        "debug" -> "Debug"
        "trace" -> "Trace"
        else -> log.level.replaceFirstChar { it.uppercase() }
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(levelLabel, container, content)
            log.component?.takeIf { it.isNotBlank() }?.let {
                Pill(it, SiloSurfaceHigh, SiloMuted)
            }
            Spacer(Modifier.weight(1f))
            Text(
                formatTime(log.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = SiloDim,
                fontFamily = FontFamily.Monospace,
            )
        }
        Spacer(Modifier.height(8.dp))
        SelectionContainer {
            Text(
                log.message,
                style = MaterialTheme.typography.bodySmall,
                color = SiloText,
                fontFamily = FontFamily.Monospace,
            )
        }
        val meta = buildList {
            log.requestId?.takeIf { it.isNotBlank() }?.let { add("req $it") }
            log.userId?.takeIf { it.isNotBlank() }?.let { add("compte #$it") }
            if (!log.timestamp.isNullOrBlank()) add(formatRelativeTime(log.timestamp))
        }
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(7.dp))
            Text(meta.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = SiloDim)
        }
    }
}

@Composable
private fun AuditCard(item: AuditLogItem) {
    val methodColor = when (item.method.uppercase()) {
        "POST" -> SiloGreenSoft to SiloGreen
        "DELETE" -> SiloRedSoft to SiloRed
        "PUT", "PATCH" -> SiloAmberSoft to SiloAmber
        "GET" -> SiloTealSoft to SiloTeal
        else -> SiloSurfaceHigh to SiloMuted
    }
    val statusColor = when (item.statusCode) {
        null -> SiloSurfaceHigh to SiloMuted
        in 200..299 -> SiloGreenSoft to SiloGreen
        in 300..399 -> SiloBlueSoft to Color(0xFFBFD0FF)
        in 400..499 -> SiloAmberSoft to SiloAmber
        else -> SiloRedSoft to SiloRed
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(item.method.ifBlank { "?" }, methodColor.first, methodColor.second)
            item.statusCode?.let { Pill(it.toString(), statusColor.first, statusColor.second) }
            Spacer(Modifier.weight(1f))
            Text(
                formatRelativeTime(item.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = SiloDim,
            )
        }
        Spacer(Modifier.height(8.dp))
        SelectionContainer {
            Text(
                item.path.ifBlank { item.action ?: "—" },
                style = MaterialTheme.typography.bodySmall,
                color = SiloText,
                fontFamily = FontFamily.Monospace,
            )
        }
        val meta = buildList {
            item.action?.takeIf { it.isNotBlank() }?.let { add(it) }
            item.userId?.takeIf { it.isNotBlank() }?.let { add("compte #$it") }
            item.durationMs?.let { add("$it ms") }
        }
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(meta.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = SiloMuted)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            formatTime(item.timestamp),
            style = MaterialTheme.typography.labelSmall,
            color = SiloDim,
            fontFamily = FontFamily.Monospace,
        )
    }
}
