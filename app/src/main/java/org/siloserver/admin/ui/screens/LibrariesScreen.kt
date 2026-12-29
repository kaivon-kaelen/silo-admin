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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.LibraryItem
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.data.libraryTypeLabel
import org.siloserver.admin.data.libraryTypes
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.AppDialog
import org.siloserver.admin.ui.components.AppTextField
import org.siloserver.admin.ui.components.ConfirmDialog
import org.siloserver.admin.ui.components.DropdownSelector
import org.siloserver.admin.ui.components.EmptyState
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.LoadingState
import org.siloserver.admin.ui.components.Pill
import org.siloserver.admin.ui.components.PosterImage
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.components.SoftBanner
import org.siloserver.admin.ui.components.ToggleRow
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
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun LibrariesScreen(
    repository: AdminRepository,
    baseUrl: String,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: LibrariesViewModel = rememberViewModel { LibrariesViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LibraryItem?>(null) }
    var deleting by remember { mutableStateOf<LibraryItem?>(null) }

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
                    title = "Bibliothèques",
                    subtitle = "${state.libraries.size} bibliothèque${if (state.libraries.size > 1) "s" else ""}",
                    onMenu = onMenu,
                    onRefresh = { viewModel.load() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/libraries", "Bibliothèques") },
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        viewModel.clearFormError()
                        showCreate = true
                    },
                    containerColor = SiloBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Nouvelle bibliothèque", fontWeight = FontWeight.SemiBold)
                }
            },
        ) { padding ->
            when {
                state.loading && state.libraries.isEmpty() -> LoadingState(
                    modifier = Modifier.padding(padding),
                    label = "Chargement des bibliothèques…",
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 106.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        SoftBanner(
                            text = "Les bibliothèques lisent vos dossiers en lecture seule. Un scan ajoute les nouveaux médias au catalogue.",
                            icon = Icons.Rounded.LibraryBooks,
                        )
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.scanAll() },
                                enabled = !state.scanningAll && state.libraries.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                if (state.scanningAll) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = SiloMuted)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                }
                                Spacer(Modifier.width(7.dp))
                                Text("Tout scanner")
                            }
                            OutlinedButton(
                                onClick = { onOpenConsole("/admin/subtitles", "Sous-titres") },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text("Sous-titres")
                            }
                        }
                    }
                    state.error?.let { error ->
                        item { ErrorState(message = error, onRetry = { viewModel.load() }) }
                    }
                    if (state.libraries.isEmpty() && state.error == null) {
                        item {
                            EmptyState(
                                icon = Icons.Rounded.LibraryBooks,
                                title = "Aucune bibliothèque",
                                text = "Créez une bibliothèque pour scanner vos films, séries, livres ou podcasts.",
                                actionLabel = "Créer une bibliothèque",
                                onAction = { showCreate = true },
                            )
                        }
                    } else {
                        items(state.libraries, key = { it.id }) { library ->
                            LibraryCard(
                                library = library,
                                baseUrl = baseUrl,
                                busy = state.actionBusyId == library.id || state.scanningAll,
                                onScan = { viewModel.scanLibrary(library) },
                                onRefreshMetadata = { viewModel.refreshMetadata(library) },
                                onEdit = {
                                    viewModel.clearFormError()
                                    editing = library
                                },
                                onDelete = {
                                    viewModel.clearDeleteError()
                                    deleting = library
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        LibraryFormDialog(
            existing = null,
            busy = state.saving,
            error = state.formError,
            onDismiss = {
                if (!state.saving) {
                    showCreate = false
                    viewModel.clearFormError()
                }
            },
            onSubmit = { name, type, paths, _, realtime ->
                viewModel.createLibrary(name, type, paths) { showCreate = false }
            },
        )
    }
    editing?.let { library ->
        LibraryFormDialog(
            existing = library,
            busy = state.saving,
            error = state.formError,
            onDismiss = {
                if (!state.saving) {
                    editing = null
                    viewModel.clearFormError()
                }
            },
            onSubmit = { name, _, paths, enabled, realtime ->
                viewModel.updateLibrary(library.id, libraryUpdateBody(name, paths, enabled, realtime)) { editing = null }
            },
        )
    }
    deleting?.let { library ->
        ConfirmDialog(
            title = "Supprimer la bibliothèque ?",
            text = "La bibliothèque « ${library.name} » sera retirée du catalogue avec ses entrées. Vos fichiers sur le disque ne sont pas supprimés.",
            confirmLabel = "Supprimer",
            onConfirm = { viewModel.deleteLibrary(library.id) { deleting = null } },
            onDismiss = {
                if (state.deletingId == null) {
                    deleting = null
                    viewModel.clearDeleteError()
                }
            },
            busy = state.deletingId != null,
            error = state.deleteError,
        )
    }
}

@Composable
private fun LibraryCard(
    library: LibraryItem,
    baseUrl: String,
    busy: Boolean,
    onScan: () -> Unit,
    onRefreshMetadata: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            PosterImage(
                url = library.posterUrl,
                baseUrl = baseUrl,
                modifier = Modifier
                    .width(72.dp)
                    .height(100.dp),
                fallbackIcon = Icons.Rounded.LibraryBooks,
            )
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(library.name, style = MaterialTheme.typography.titleMedium, color = SiloText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(libraryTypeLabel(library.type), SiloBlueSoft, Color(0xFFBFD0FF))
                    Pill(
                        if (library.enabled) "Active" else "Désactivée",
                        if (library.enabled) SiloGreenSoft else SiloSurfaceHigh,
                        if (library.enabled) SiloGreen else SiloMuted,
                    )
                }
                Spacer(Modifier.height(8.dp))
                library.paths.firstOrNull()?.let { firstPath ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = SiloDim, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (library.paths.size > 1) "$firstPath · +${library.paths.size - 1}" else firstPath,
                            style = MaterialTheme.typography.labelSmall,
                            color = SiloMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    library.lastScannedAt?.let { "Dernier scan ${formatRelativeTime(it)}" } ?: "Jamais scannée",
                    style = MaterialTheme.typography.labelSmall,
                    color = SiloDim,
                )
                if (!library.scanWarningMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SiloAmberSoft)
                            .padding(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SiloAmber, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(library.scanWarningMessage, style = MaterialTheme.typography.labelSmall, color = SiloAmber)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = onScan,
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = SiloBlueSoft, contentColor = Color(0xFFD6E0FF)),
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = SiloMuted)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("Scanner", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onRefreshMetadata,
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text("Métadonnées", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEdit, enabled = !busy, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Modifier", tint = SiloMuted, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onDelete, enabled = !busy, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = SiloRed, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun LibraryFormDialog(
    existing: LibraryItem?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (name: String, type: String, paths: List<String>, enabled: Boolean, realtime: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: "movies") }
    var pathsText by remember { mutableStateOf(existing?.paths?.joinToString("\n") ?: "") }
    var enabled by remember { mutableStateOf(existing?.enabled ?: true) }
    var realtime by remember { mutableStateOf(existing?.realtimeMonitoring ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }
    val isEdit = existing != null

    AppDialog(
        title = if (isEdit) "Modifier la bibliothèque" else "Nouvelle bibliothèque",
        onDismiss = onDismiss,
        confirmLabel = if (isEdit) "Enregistrer" else "Créer et scanner",
        busy = busy,
        error = localError ?: error,
        onConfirm = {
            val paths = pathsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            localError = when {
                name.isBlank() -> "Indiquez un nom pour la bibliothèque."
                paths.isEmpty() -> "Ajoutez au moins un dossier à scanner (un chemin par ligne)."
                else -> null
            }
            if (localError == null) onSubmit(name.trim(), type, paths, enabled, realtime)
        },
    ) {
        AppTextField(value = name, onValueChange = { name = it; localError = null }, label = "Nom", placeholder = "Films", enabled = !busy)
        Spacer(Modifier.height(12.dp))
        if (isEdit) {
            Text("Type : ${libraryTypeLabel(type)}", style = MaterialTheme.typography.labelMedium, color = SiloMuted)
        } else {
            DropdownSelector(
                label = "Type de contenu",
                selected = type,
                options = libraryTypes,
                onSelect = { type = it },
                enabled = !busy,
            )
            Spacer(Modifier.height(4.dp))
            Text("Le type détermine la façon dont Silo organise et identifie les médias.", style = MaterialTheme.typography.labelSmall, color = SiloDim)
        }
        Spacer(Modifier.height(12.dp))
        AppTextField(
            value = pathsText,
            onValueChange = { pathsText = it; localError = null },
            label = "Dossiers du serveur",
            placeholder = "/media/films",
            singleLine = false,
            minLines = 3,
            enabled = !busy,
        )
        Spacer(Modifier.height(5.dp))
        Text("Un chemin absolu par ligne, tel que le voit le serveur Silo.", style = MaterialTheme.typography.labelSmall, color = SiloDim)
        Spacer(Modifier.height(8.dp))
        ToggleRow("Bibliothèque active", enabled, { enabled = it }, enabled = !busy)
        ToggleRow(
            "Surveillance en temps réel",
            realtime,
            { realtime = it },
            enabled = !busy,
            subtitle = "Détecte les nouveaux fichiers sans attendre le scan planifié",
        )
    }
}
