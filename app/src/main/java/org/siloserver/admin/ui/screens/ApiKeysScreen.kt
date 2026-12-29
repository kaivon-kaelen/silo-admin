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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.ApiKeyCapabilities
import org.siloserver.admin.data.ApiKeyItem
import org.siloserver.admin.data.CreatedApiKey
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
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.components.SoftBanner
import org.siloserver.admin.ui.components.ToggleRow
import org.siloserver.admin.ui.rememberViewModel
import org.siloserver.admin.ui.theme.SiloAmber
import org.siloserver.admin.ui.theme.SiloAmberSoft
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloBlueSoft
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloRed
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloTeal
import org.siloserver.admin.ui.theme.SiloTealSoft
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun ApiKeysScreen(
    repository: AdminRepository,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: ApiKeysViewModel = rememberViewModel { ApiKeysViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ApiKeyItem?>(null) }
    val caps = state.capabilities
    val keysAvailable = caps == null || (caps.available && caps.allowed)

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
                    title = "Clés API",
                    subtitle = "${state.keys.size} clé${if (state.keys.size > 1) "s" else ""}",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/api-keys", "Clés API") },
                )
            },
            floatingActionButton = {
                if (keysAvailable) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            viewModel.clearCreateError()
                            showCreate = true
                        },
                        containerColor = SiloBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Nouvelle clé", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
        ) { padding ->
            when {
                state.loading && state.keys.isEmpty() -> LoadingState(
                    modifier = Modifier.padding(padding),
                    label = "Chargement des clés API…",
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 106.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    item {
                        SoftBanner(
                            text = "Les clés API permettent à des intégrations externes d'accéder à Silo sans mot de passe. La clé complète n'est affichée qu'une seule fois.",
                            icon = Icons.Rounded.Key,
                        )
                    }
                    if (caps != null && (!caps.available || !caps.allowed)) {
                        item {
                            SoftBanner(
                                text = if (!caps.available) "Les clés API ne sont pas activées sur ce serveur." else "Votre compte n'est pas autorisé à gérer les clés API.",
                                icon = Icons.Rounded.WarningAmber,
                                containerColor = SiloAmberSoft,
                                contentColor = SiloAmber,
                            )
                        }
                    }
                    state.error?.let { error ->
                        item { ErrorState(message = error, onRetry = { viewModel.refresh() }) }
                    }
                    if (state.keys.isEmpty() && state.error == null) {
                        item {
                            EmptyState(
                                icon = Icons.Rounded.Key,
                                title = "Aucune clé API",
                                text = if (keysAvailable) "Créez une clé pour connecter une intégration externe à ce serveur." else "Aucune clé API n'existe sur ce serveur.",
                                actionLabel = if (keysAvailable) "Créer une clé" else null,
                                onAction = if (keysAvailable) {
                                    {
                                        viewModel.clearCreateError()
                                        showCreate = true
                                    }
                                } else null,
                            )
                        }
                    } else {
                        items(state.keys, key = { it.id }) { key ->
                            ApiKeyCard(
                                key = key,
                                deleting = state.deletingId == key.id,
                                onDelete = {
                                    viewModel.clearDeleteError()
                                    deleteTarget = key
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateApiKeyDialog(
            capabilities = caps,
            busy = state.creating,
            error = state.createError,
            onDismiss = {
                if (!state.creating) {
                    showCreate = false
                    viewModel.clearCreateError()
                }
            },
            onCreate = { label, scopes ->
                viewModel.createApiKey(label, scopes) { showCreate = false }
            },
        )
    }

    state.created?.let { created ->
        CreatedKeyDialog(created = created, onDismiss = { viewModel.clearCreated() })
    }

    deleteTarget?.let { key ->
        ConfirmDialog(
            title = "Révoquer la clé API ?",
            text = "La clé « ${key.label} » (${key.keyPrefix}…) cessera de fonctionner immédiatement pour toutes les intégrations qui l'utilisent.",
            confirmLabel = "Révoquer",
            onConfirm = { viewModel.deleteApiKey(key.id) { deleteTarget = null } },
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
private fun ApiKeyCard(
    key: ApiKeyItem,
    deleting: Boolean,
    onDelete: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SiloTealSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = SiloTeal, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(key.label, style = MaterialTheme.typography.titleMedium, color = SiloText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text("${key.keyPrefix}…", style = MaterialTheme.typography.labelSmall, color = SiloTeal, fontFamily = FontFamily.Monospace)
            }
            IconButton(onClick = onDelete, enabled = !deleting, modifier = Modifier.size(38.dp)) {
                if (deleting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SiloMuted)
                } else {
                    Icon(Icons.Rounded.Delete, contentDescription = "Révoquer", tint = SiloRed, modifier = Modifier.size(19.dp))
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (key.username.isNotBlank()) Pill("@${key.username}", SiloBlueSoft, Color(0xFFBFD0FF))
            Pill(key.rateTier, SiloSurfaceHigh, SiloMuted)
            if (key.scopes.isEmpty()) Pill("Portées par défaut", SiloSurfaceHigh, SiloMuted)
        }
        if (key.scopes.isNotEmpty()) {
            Spacer(Modifier.height(7.dp))
            Text(key.scopes.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = SiloMuted)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            buildString {
                append("Créée ${formatRelativeTime(key.createdAt)}")
                append(" · ")
                append(key.lastUsedAt?.let { "Utilisée ${formatRelativeTime(it)}" } ?: "Jamais utilisée")
            },
            style = MaterialTheme.typography.labelSmall,
            color = SiloDim,
        )
    }
}

@Composable
private fun CreateApiKeyDialog(
    capabilities: ApiKeyCapabilities?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var selectedScopes by remember { mutableStateOf(setOf<String>()) }
    var localError by remember { mutableStateOf<String?>(null) }
    val scopes = capabilities?.scopes.orEmpty()

    AppDialog(
        title = "Nouvelle clé API",
        onDismiss = onDismiss,
        confirmLabel = "Créer la clé",
        busy = busy,
        error = localError ?: error,
        onConfirm = {
            localError = if (label.isBlank()) "Indiquez un nom pour identifier cette clé." else null
            if (localError == null) onCreate(label.trim(), selectedScopes.toList())
        },
    ) {
        AppTextField(
            value = label,
            onValueChange = { label = it; localError = null },
            label = "Nom de la clé",
            placeholder = "Home Assistant, script de sauvegarde…",
            enabled = !busy,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Choisissez les permissions de cette clé. Sans sélection, la clé reçoit les permissions par défaut prévues par le serveur.",
            style = MaterialTheme.typography.labelSmall,
            color = SiloDim,
        )
        if (scopes.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Portées", style = MaterialTheme.typography.titleSmall, color = SiloText)
                Row {
                    androidx.compose.material3.TextButton(
                        onClick = { selectedScopes = scopes.map { it.name }.toSet() },
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) { Text("Tout cocher", style = MaterialTheme.typography.labelSmall) }
                    androidx.compose.material3.TextButton(
                        onClick = { selectedScopes = emptySet() },
                        enabled = !busy && selectedScopes.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) { Text("Aucune", style = MaterialTheme.typography.labelSmall) }
                }
            }
            Spacer(Modifier.height(4.dp))
            scopes.forEach { scope ->
                ToggleRow(
                    title = scope.name,
                    subtitle = listOf(scope.description, "Public : ${scope.audience}").filter { it.isNotBlank() }.joinToString(" · "),
                    checked = scope.name in selectedScopes,
                    onCheckedChange = { checked ->
                        selectedScopes = if (checked) selectedScopes + scope.name else selectedScopes - scope.name
                    },
                    enabled = !busy,
                )
            }
        }
    }
}

@Composable
private fun CreatedKeyDialog(created: CreatedApiKey, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    AppDialog(
        title = "Clé API créée",
        onDismiss = onDismiss,
        confirmLabel = "Copier la clé",
        dismissLabel = "Fermer",
        onConfirm = {
            clipboard.setText(AnnotatedString(created.key))
            Toast.makeText(context, "Clé copiée.", Toast.LENGTH_SHORT).show()
        },
    ) {
        Text(
            "Copiez cette clé maintenant. Elle ne sera plus jamais affichée en entier.",
            style = MaterialTheme.typography.bodyMedium,
            color = SiloMuted,
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SiloSurfaceHigh)
                .padding(12.dp),
        ) {
            Text(created.key, style = MaterialTheme.typography.bodySmall, color = SiloTeal, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = SiloDim, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text("Nom : ${created.label}", style = MaterialTheme.typography.labelSmall, color = SiloDim)
        }
    }
}
