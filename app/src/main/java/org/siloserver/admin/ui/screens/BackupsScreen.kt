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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.BackupItem
import org.siloserver.admin.data.BackupsState
import org.siloserver.admin.data.formatBytes
import org.siloserver.admin.data.formatDateTime
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.ConfirmDialog
import org.siloserver.admin.ui.components.EmptyState
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.KeyValueRow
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
fun BackupsScreen(
    repository: AdminRepository,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: BackupsViewModel = rememberViewModel { BackupsViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var deleteTarget by remember { mutableStateOf<BackupItem?>(null) }

    LaunchedEffect(Unit) { viewModel.load(silent = true) }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(150)
        viewModel.clearMessage()
    }

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    title = "Sauvegardes",
                    subtitle = state.data?.let { "${it.items.size} sauvegarde${if (it.items.size > 1) "s" else ""}" } ?: "Base de données et métadonnées",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/backups", "Sauvegardes") },
                )
            },
        ) { padding ->
            when {
                state.loading && state.data == null -> LoadingState(
                    modifier = Modifier.padding(padding),
                    label = "Chargement des sauvegardes…",
                )
                state.data == null -> Box(modifier = Modifier.padding(padding).padding(16.dp)) {
                    ErrorState(message = state.error ?: "Sauvegardes indisponibles.", onRetry = { viewModel.refresh() })
                }
                else -> {
                    val data = state.data!!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            BackupOverviewCard(
                                data = data,
                                starting = state.starting,
                                onStart = { viewModel.startBackup() },
                                onConfigure = { onOpenConsole("/admin/settings/backups", "Réglages des sauvegardes") },
                            )
                        }
                        if (state.error != null) {
                            item { ErrorState(message = state.error ?: "", onRetry = { viewModel.refresh() }) }
                        }
                        item {
                            SoftBanner(
                                text = "Les sauvegardes contiennent la base de données et les métadonnées. Elles ne contiennent pas vos fichiers médias.",
                                icon = Icons.Rounded.Info,
                            )
                        }
                        item {
                            SoftBanner(
                                text = "Pour restaurer une sauvegarde, utilisez la page de restauration de la console Silo (serveur arrêté ou mode maintenance).",
                                icon = Icons.Rounded.Backup,
                                containerColor = SiloTealSoft,
                                contentColor = SiloTeal,
                                actionLabel = "Ouvrir",
                                onAction = { onOpenConsole("/admin/backups", "Restauration") },
                            )
                        }
                        item {
                            SectionHeader(title = "Historique")
                        }
                        if (data.items.isEmpty()) {
                            item {
                                EmptyState(
                                    icon = Icons.Rounded.Backup,
                                    title = "Aucune sauvegarde",
                                    text = if (data.enabled) "Lancez une première sauvegarde maintenant ou attendez la prochaine sauvegarde planifiée." else "Activez les sauvegardes pour protéger les données de ce serveur.",
                                )
                            }
                        } else {
                            items(data.items, key = { it.id }) { backup ->
                                BackupCard(
                                    backup = backup,
                                    deleting = state.deletingId == backup.id,
                                    onDelete = {
                                        viewModel.clearDeleteError()
                                        deleteTarget = backup
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { backup ->
        ConfirmDialog(
            title = "Supprimer la sauvegarde ?",
            text = "La sauvegarde du ${formatDateTime(backup.createdAt)} (${formatBytes(backup.sizeBytes)}) sera supprimée définitivement de la destination.",
            confirmLabel = "Supprimer",
            onConfirm = { viewModel.deleteBackup(backup.id) { deleteTarget = null } },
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
private fun BackupOverviewCard(
    data: BackupsState,
    starting: Boolean,
    onStart: () -> Unit,
    onConfigure: () -> Unit,
) {
    val busy = data.busy || starting
    val canStart = data.enabled && data.destinationAvailable && !busy
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SiloBlueSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, tint = SiloBlue, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("État des sauvegardes", style = MaterialTheme.typography.titleMedium, color = SiloText)
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        if (data.enabled) "Activées" else "Désactivées",
                        if (data.enabled) SiloGreenSoft else SiloSurfaceHigh,
                        if (data.enabled) SiloGreen else SiloMuted,
                    )
                    if (busy) Pill("En cours", SiloBlueSoft, Color(0xFFBFD0FF))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        KeyValueRow("Destination", data.destination.ifBlank { "Par défaut" })
        KeyValueRow("Sauvegardes conservées", if (data.keep > 0) data.keep.toString() else "Illimitées")
        KeyValueRow("Dernière réussie", data.lastSuccessAt?.let { formatDateTime(it) } ?: "Jamais")
        KeyValueRow("Destination disponible", if (data.destinationAvailable) "Oui" else "Non")
        if (data.warnings.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            data.warnings.forEach { warning ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SiloAmberSoft)
                        .padding(9.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SiloAmber, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(warning, style = MaterialTheme.typography.labelSmall, color = SiloAmber)
                }
            }
        }
        if (!data.enabled) {
            Spacer(Modifier.height(10.dp))
            SoftBanner(
                text = "Les sauvegardes automatiques sont désactivées dans les réglages du serveur.",
                icon = Icons.Rounded.WarningAmber,
                containerColor = SiloAmberSoft,
                contentColor = SiloAmber,
                actionLabel = "Configurer",
                onAction = onConfigure,
            )
        } else if (!data.destinationAvailable) {
            Spacer(Modifier.height(10.dp))
            Text(
                "La destination de sauvegarde n'est pas accessible. Vérifiez la configuration du serveur.",
                style = MaterialTheme.typography.bodySmall,
                color = SiloAmber,
            )
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onStart,
            enabled = canStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SiloBlue, contentColor = Color.White),
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Sauvegarde en cours…", fontWeight = FontWeight.SemiBold)
            } else {
                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sauvegarder maintenant", fontWeight = FontWeight.SemiBold)
            }
        }
        if (!data.enabled) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onConfigure,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Configurer les sauvegardes")
            }
        }
    }
}

@Composable
private fun BackupCard(
    backup: BackupItem,
    deleting: Boolean,
    onDelete: () -> Unit,
) {
    val statusLabel = when (backup.status.lowercase()) {
        "completed", "complete", "success", "succeeded" -> "Terminée"
        "running", "in_progress", "started" -> "En cours"
        "failed", "error" -> "Échouée"
        "pending", "queued" -> "En attente"
        else -> backup.status.replaceFirstChar { it.uppercase() }.ifBlank { "Inconnue" }
    }
    val (container, content) = when (backup.status.lowercase()) {
        "completed", "complete", "success", "succeeded" -> SiloGreenSoft to SiloGreen
        "failed", "error" -> SiloRedSoft to SiloRed
        "running", "in_progress", "started" -> SiloBlueSoft to Color(0xFFBFD0FF)
        else -> SiloSurfaceHigh to SiloMuted
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(formatDateTime(backup.createdAt), style = MaterialTheme.typography.titleSmall, color = SiloText)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(statusLabel, container, content)
                    if (backup.encrypted) Pill("Chiffrée", SiloTealSoft, SiloTeal)
                    if (backup.clean) Pill("Saine", SiloGreenSoft, SiloGreen) else Pill("À vérifier", SiloAmberSoft, SiloAmber)
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    buildString {
                        append(formatBytes(backup.sizeBytes))
                        if (backup.objectCount > 0) append(" · ${backup.objectCount} objet${if (backup.objectCount > 1) "s" else ""}")
                        append(" · ${backup.kind}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SiloMuted,
                )
                if (backup.completedAt != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Terminée ${formatRelativeTime(backup.completedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SiloDim,
                    )
                }
            }
            IconButton(onClick = onDelete, enabled = !deleting, modifier = Modifier.size(40.dp)) {
                if (deleting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SiloMuted)
                } else {
                    Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = SiloRed, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
