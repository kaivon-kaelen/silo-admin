package org.siloserver.admin.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.IssueItem
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.AppDialog
import org.siloserver.admin.ui.components.AppTextField
import org.siloserver.admin.ui.components.ConfirmDialog
import org.siloserver.admin.ui.components.EmptyState
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.LoadingState
import org.siloserver.admin.ui.components.Pill
import org.siloserver.admin.ui.components.PosterImage
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.components.SoftBanner
import org.siloserver.admin.ui.rememberViewModel
import org.siloserver.admin.ui.theme.SiloAmber
import org.siloserver.admin.ui.theme.SiloAmberSoft
import org.siloserver.admin.ui.theme.SiloBlue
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
fun IssuesScreen(
    repository: AdminRepository,
    baseUrl: String,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: IssuesViewModel = rememberViewModel { IssuesViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var statusTarget by remember { mutableStateOf<Pair<IssueItem, String>?>(null) }
    var replyTarget by remember { mutableStateOf<IssueItem?>(null) }
    var deleteTarget by remember { mutableStateOf<IssueItem?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(150)
        viewModel.clearMessage()
    }

    val filters = listOf(
        Triple<String?, String, Long?>("open", "Ouverts", state.counts?.open),
        Triple("resolved", "Résolus", state.counts?.resolved),
        Triple("dismissed", "Rejetés", state.counts?.dismissed),
        Triple(null, "Tous", null),
    )

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    title = "Signalements",
                    subtitle = state.counts?.let { "${it.open} ouvert${if (it.open > 1) "s" else ""} · ${it.resolved} résolu${if (it.resolved > 1) "s" else ""}" } ?: "Problèmes de médias",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/issues", "Signalements") },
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filters.forEach { (value, label, count) ->
                        IssueFilterPill(
                            label = if (count != null && count > 0) "$label ($count)" else label,
                            selected = state.filter == value,
                            onClick = { viewModel.selectFilter(value) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                when {
                    state.loading -> LoadingState(label = "Chargement des signalements…")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.counts?.enabled == false) {
                            item {
                                SoftBanner(
                                    text = "Le suivi des signalements est désactivé dans les réglages du serveur.",
                                    icon = Icons.Rounded.WarningAmber,
                                    containerColor = SiloAmberSoft,
                                    contentColor = SiloAmber,
                                    actionLabel = "Console",
                                    onAction = { onOpenConsole("/admin/settings/issues", "Réglages des signalements") },
                                )
                            }
                        }
                        state.error?.let { error ->
                            item { ErrorState(message = error, onRetry = { viewModel.refresh() }) }
                        }
                        if (state.issues.isEmpty() && state.error == null) {
                            item {
                                EmptyState(
                                    icon = Icons.Rounded.Flag,
                                    title = "Aucun signalement",
                                    text = when (state.filter) {
                                        "open" -> "Aucun problème ouvert. Tout est en ordre."
                                        "resolved" -> "Aucun signalement résolu pour le moment."
                                        "dismissed" -> "Aucun signalement rejeté."
                                        else -> "Aucun signalement n'a été créé sur ce serveur."
                                    },
                                )
                            }
                        } else {
                            items(state.issues, key = { it.id }) { issue ->
                                IssueCard(
                                    issue = issue,
                                    baseUrl = baseUrl,
                                    busy = state.actionBusyId == issue.id,
                                    onResolve = {
                                        viewModel.clearActionError()
                                        statusTarget = issue to "resolved"
                                    },
                                    onDismiss = {
                                        viewModel.clearActionError()
                                        statusTarget = issue to "dismissed"
                                    },
                                    onReopen = { viewModel.quickReopen(issue) },
                                    onReply = {
                                        viewModel.clearActionError()
                                        replyTarget = issue
                                    },
                                    onDelete = {
                                        viewModel.clearDeleteError()
                                        deleteTarget = issue
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    statusTarget?.let { (issue, targetStatus) ->
        IssueStatusDialog(
            issue = issue,
            targetStatus = targetStatus,
            busy = state.actionBusyId == issue.id,
            error = state.actionError,
            onDismiss = {
                if (state.actionBusyId == null) {
                    statusTarget = null
                    viewModel.clearActionError()
                }
            },
            onConfirm = { note ->
                viewModel.updateStatus(issue, targetStatus, note) { statusTarget = null }
            },
        )
    }
    replyTarget?.let { issue ->
        IssueReplyDialog(
            issue = issue,
            busy = state.actionBusyId == issue.id,
            error = state.actionError,
            onDismiss = {
                if (state.actionBusyId == null) {
                    replyTarget = null
                    viewModel.clearActionError()
                }
            },
            onConfirm = { body ->
                viewModel.reply(issue, body) { replyTarget = null }
            },
        )
    }
    deleteTarget?.let { issue ->
        ConfirmDialog(
            title = "Supprimer le signalement ?",
            text = "Le signalement « ${issue.title} » et ses réponses seront supprimés définitivement.",
            confirmLabel = "Supprimer",
            onConfirm = { viewModel.deleteIssue(issue) { deleteTarget = null } },
            onDismiss = {
                if (state.deletingId == null) {
                    deleteTarget = null
                    viewModel.clearDeleteError()
                }
            },
            busy = state.deletingId != null,
            error = state.deleteError,
        )
    }
}

@Composable
private fun IssueFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) SiloTealSoft else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) SiloTeal else SiloBorder),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) SiloTeal else SiloMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
        )
    }
}

private fun issueCategoryLabel(category: String): String = when (category.lowercase()) {
    "video" -> "Vidéo"
    "audio" -> "Audio"
    "subtitle", "subtitles" -> "Sous-titres"
    "metadata" -> "Métadonnées"
    "playback" -> "Lecture"
    "download" -> "Téléchargement"
    "request" -> "Demande"
    "other" -> "Autre"
    else -> category.replaceFirstChar { it.uppercase() }.ifBlank { "Autre" }
}

@Composable
private fun IssueCard(
    issue: IssueItem,
    baseUrl: String,
    busy: Boolean,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
    onReopen: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
) {
    val (statusContainer, statusContent) = when (issue.status) {
        "resolved" -> SiloGreenSoft to SiloGreen
        "dismissed" -> SiloSurfaceHigh to SiloMuted
        else -> SiloAmberSoft to SiloAmber
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            PosterImage(
                url = issue.posterUrl,
                baseUrl = baseUrl,
                modifier = Modifier
                    .width(58.dp)
                    .height(84.dp),
                corner = 10.dp,
                fallbackIcon = Icons.Rounded.Flag,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(issue.title, style = MaterialTheme.typography.titleMedium, color = SiloText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(issueCategoryLabel(issue.category), SiloSurfaceHigh, SiloMuted)
                    issue.year?.let { Pill(it.toString(), SiloSurfaceHigh, SiloMuted) }
                    Pill(issue.statusLabel, statusContainer, statusContent)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${issue.reportCount} signalement${if (issue.reportCount > 1) "s" else ""} · ${formatRelativeTime(issue.updatedAt ?: issue.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SiloDim,
                )
            }
        }
        if (!issue.latestDescription.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(issue.latestDescription, style = MaterialTheme.typography.bodySmall, color = SiloMuted)
        }
        if (!issue.resolutionNote.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Note de résolution : ${issue.resolutionNote}",
                style = MaterialTheme.typography.bodySmall,
                color = SiloTeal,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (issue.status == "open") {
                Button(
                    onClick = onResolve,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SiloTeal, contentColor = Color(0xFF041E1C)),
                    contentPadding = PaddingValues(vertical = 9.dp, horizontal = 10.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Résoudre", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 9.dp, horizontal = 10.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Rejeter", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                OutlinedButton(
                    onClick = onReopen,
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 9.dp, horizontal = 14.dp),
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = SiloMuted)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Rouvrir", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.weight(1f))
            }
            TextButton(onClick = onReply, enabled = !busy, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp), tint = SiloBlue)
                Spacer(Modifier.width(5.dp))
                Text("Répondre", color = SiloBlue, style = MaterialTheme.typography.labelLarge)
            }
            IconButton(onClick = onDelete, enabled = !busy, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = SiloRed, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun IssueStatusDialog(
    issue: IssueItem,
    targetStatus: String,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var note by remember { mutableStateOf("") }
    val resolving = targetStatus == "resolved"
    AppDialog(
        title = if (resolving) "Résoudre le signalement" else "Rejeter le signalement",
        onDismiss = onDismiss,
        confirmLabel = if (resolving) "Résoudre" else "Rejeter",
        busy = busy,
        error = error,
        onConfirm = { onConfirm(note.trim().ifBlank { null }) },
    ) {
        Text(
            text = if (resolving) {
                "« ${issue.title} » sera marqué comme résolu. Ajoutez une note pour expliquer la correction."
            } else {
                "« ${issue.title} » sera rejeté. Ajoutez une note pour expliquer pourquoi aucun changement n'est nécessaire."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SiloMuted,
        )
        Spacer(Modifier.height(14.dp))
        AppTextField(
            value = note,
            onValueChange = { note = it },
            label = "Note de résolution (facultative)",
            singleLine = false,
            minLines = 3,
            enabled = !busy,
        )
    }
}

@Composable
private fun IssueReplyDialog(
    issue: IssueItem,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var body by remember { mutableStateOf("") }
    AppDialog(
        title = "Répondre au signalement",
        onDismiss = onDismiss,
        confirmLabel = "Envoyer",
        confirmEnabled = body.isNotBlank(),
        busy = busy,
        error = error,
        onConfirm = { onConfirm(body) },
    ) {
        Text(issue.title, style = MaterialTheme.typography.titleSmall, color = SiloText)
        if (!issue.latestDescription.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(issue.latestDescription, style = MaterialTheme.typography.bodySmall, color = SiloMuted)
        }
        Spacer(Modifier.height(14.dp))
        AppTextField(
            value = body,
            onValueChange = { body = it },
            label = "Message",
            placeholder = "Votre réponse sera visible dans le suivi du signalement.",
            singleLine = false,
            minLines = 4,
            enabled = !busy,
        )
    }
}
