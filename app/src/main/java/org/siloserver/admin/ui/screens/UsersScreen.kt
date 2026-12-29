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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.AdminUser
import org.siloserver.admin.data.UserDetail
import org.siloserver.admin.data.formatDate
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.ui.components.AppDialog
import org.siloserver.admin.ui.components.AppTextField
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.ConfirmDialog
import org.siloserver.admin.ui.components.DropdownSelector
import org.siloserver.admin.ui.components.EmptyState
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.KeyValueRow
import org.siloserver.admin.ui.components.LoadingState
import org.siloserver.admin.ui.components.Pill
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.components.SectionHeader
import org.siloserver.admin.ui.components.ToggleRow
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
fun UsersScreen(
    repository: AdminRepository,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
    onOpenUser: (userId: String) -> Unit,
) {
    val viewModel: UsersViewModel = rememberViewModel { UsersViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.load(silent = true) }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(150)
        viewModel.clearMessage()
    }

    val filtered = remember(state.users, state.query) {
        val needle = state.query.trim().lowercase()
        if (needle.isBlank()) state.users
        else state.users.filter { it.username.lowercase().contains(needle) || it.email.lowercase().contains(needle) }
    }

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    title = "Utilisateurs",
                    subtitle = "${state.users.size} compte${if (state.users.size > 1) "s" else ""}",
                    onMenu = onMenu,
                    onRefresh = { viewModel.load() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/users", "Utilisateurs") },
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        viewModel.clearCreateError()
                        showCreate = true
                    },
                    containerColor = SiloBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Créer un compte", fontWeight = FontWeight.SemiBold)
                }
            },
        ) { padding ->
            when {
                state.loading && state.users.isEmpty() -> LoadingState(
                    modifier = Modifier.padding(padding),
                    label = "Chargement des comptes…",
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    item {
                        AppTextField(
                            value = state.query,
                            onValueChange = { viewModel.setQuery(it) },
                            label = "Rechercher un compte",
                            placeholder = "Nom ou adresse e-mail",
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
                    state.error?.let { error ->
                        item { ErrorState(message = error, onRetry = { viewModel.load() }) }
                    }
                    if (filtered.isEmpty() && state.error == null) {
                        item {
                            EmptyState(
                                icon = Icons.Rounded.People,
                                title = if (state.query.isBlank()) "Aucun compte" else "Aucun résultat",
                                text = if (state.query.isBlank()) "Créez le premier compte utilisateur de ce serveur." else "Essayez avec un autre nom ou une autre adresse e-mail.",
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { user ->
                            UserCard(user = user, onClick = { onOpenUser(user.id) })
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateUserDialog(
            state = state,
            onDismiss = {
                if (!state.creating) {
                    showCreate = false
                    viewModel.clearCreateError()
                }
            },
            onClearError = { viewModel.clearCreateError() },
            onCreate = { username, email, password, role, download, requests, createProfile ->
                viewModel.createUser(username, email, password, role, download, requests, createProfile) {
                    showCreate = false
                }
            },
        )
    }
}

@Composable
private fun UserAvatar(username: String, role: String, size: Int = 46) {
    val colors = if (role == "admin") {
        listOf(Color(0xFF5B83FF), Color(0xFF1A3FD6))
    } else {
        listOf(Color(0xFF2DB9A8), Color(0xFF136A72))
    }
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = username.take(1).uppercase().ifBlank { "?" },
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun UserCard(user: AdminUser, onClick: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(user.username, user.role)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        user.username,
                        style = MaterialTheme.typography.titleMedium,
                        color = SiloText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (user.isOwner) {
                        Spacer(Modifier.width(7.dp))
                        Pill("Propriétaire", SiloAmberSoft, SiloAmber)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = SiloMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(
                        if (user.role == "admin") "Administrateur" else "Utilisateur",
                        if (user.role == "admin") SiloBlueSoft else SiloSurfaceHigh,
                        if (user.role == "admin") Color(0xFFBFD0FF) else SiloMuted,
                    )
                    Pill(
                        if (user.enabled) "Actif" else "Désactivé",
                        if (user.enabled) SiloGreenSoft else SiloRedSoft,
                        if (user.enabled) SiloGreen else SiloRed,
                    )
                    if (!user.lastActiveAt.isNullOrBlank()) {
                        Text(
                            "Vu ${formatRelativeTime(user.lastActiveAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SiloDim,
                            maxLines = 1,
                        )
                    }
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SiloDim)
        }
    }
}

@Composable
private fun CreateUserDialog(
    state: UsersUiState,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onCreate: (String, String, String, String, Boolean, Boolean, Boolean) -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("user") }
    var downloadAllowed by remember { mutableStateOf(true) }
    var requestsAllowed by remember { mutableStateOf(true) }
    var createProfile by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    AppDialog(
        title = "Nouveau compte",
        onDismiss = onDismiss,
        confirmLabel = "Créer le compte",
        onConfirm = {
            localError = when {
                username.isBlank() -> "Indiquez un identifiant."
                email.isBlank() || !email.contains("@") -> "Indiquez une adresse e-mail valide."
                password.length < 8 -> "Le mot de passe doit contenir au moins 8 caractères."
                else -> null
            }
            if (localError == null) onCreate(username, email, password, role, downloadAllowed, requestsAllowed, createProfile)
        },
        busy = state.creating,
        error = localError ?: state.createError,
    ) {
        AppTextField(value = username, onValueChange = { username = it; onClearError() }, label = "Identifiant", placeholder = "jdupont", enabled = !state.creating)
        Spacer(Modifier.height(12.dp))
        AppTextField(value = email, onValueChange = { email = it; onClearError() }, label = "Adresse e-mail", placeholder = "jean@exemple.fr", enabled = !state.creating)
        Spacer(Modifier.height(12.dp))
        AppTextField(value = password, onValueChange = { password = it; onClearError() }, label = "Mot de passe", placeholder = "8 caractères minimum", enabled = !state.creating, isPassword = true)
        Spacer(Modifier.height(14.dp))
        DropdownSelector(
            label = "Rôle",
            selected = role,
            options = listOf("user" to "Utilisateur", "admin" to "Administrateur"),
            onSelect = { role = it },
            enabled = !state.creating,
        )
        Spacer(Modifier.height(10.dp))
        ToggleRow("Téléchargements autorisés", downloadAllowed, { downloadAllowed = it }, enabled = !state.creating)
        ToggleRow("Demandes autorisées", requestsAllowed, { requestsAllowed = it }, enabled = !state.creating)
        ToggleRow("Créer un profil principal", createProfile, { createProfile = it }, enabled = !state.creating, subtitle = "Un espace personnel pour ce compte")
    }
}

@Composable
fun UserDetailScreen(
    repository: AdminRepository,
    userId: String,
    baseUrl: String,
    onBack: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
    onDeleted: () -> Unit,
) {
    val viewModel: UserDetailViewModel = rememberViewModel(key = "user-$userId") { UserDetailViewModel(repository, userId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.load(silent = true) }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(150)
        viewModel.clearMessage()
    }
    LaunchedEffect(state.resetError) {
        val message = state.resetError ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        viewModel.clearReset()
    }

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    title = state.detail?.username ?: "Compte",
                    subtitle = "Détail du compte",
                    onBack = onBack,
                    onRefresh = { viewModel.load() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/users/$userId", state.detail?.username ?: "Compte") },
                )
            },
        ) { padding ->
            when {
                state.loading && state.detail == null -> LoadingState(modifier = Modifier.padding(padding), label = "Chargement du compte…")
                state.detail == null -> Box(modifier = Modifier.padding(padding).padding(16.dp)) {
                    ErrorState(message = state.error ?: "Compte introuvable.", onRetry = { viewModel.load() })
                }
                else -> {
                    val detail = state.detail!!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatar(detail.username, detail.role, size = 56)
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(detail.username, style = MaterialTheme.typography.headlineSmall, color = SiloText)
                                        Spacer(Modifier.height(2.dp))
                                        Text(detail.email, style = MaterialTheme.typography.bodySmall, color = SiloMuted)
                                        Spacer(Modifier.height(9.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Pill(
                                                if (detail.role == "admin") "Administrateur" else "Utilisateur",
                                                if (detail.role == "admin") SiloBlueSoft else SiloSurfaceHigh,
                                                if (detail.role == "admin") Color(0xFFBFD0FF) else SiloMuted,
                                            )
                                            Pill(
                                                if (detail.enabled) "Actif" else "Désactivé",
                                                if (detail.enabled) SiloGreenSoft else SiloRedSoft,
                                                if (detail.enabled) SiloGreen else SiloRed,
                                            )
                                            if (detail.isOwner) Pill("Propriétaire", SiloAmberSoft, SiloAmber)
                                        }
                                    }
                                }
                            }
                        }
                        if (state.error != null) {
                            item { ErrorState(message = state.error ?: "", onRetry = { viewModel.load() }) }
                        }
                        item {
                            SectionHeader(title = "Politique & limites")
                            Spacer(Modifier.height(8.dp))
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                KeyValueRow("Rôle", if (detail.role == "admin") "Administrateur" else "Utilisateur")
                                KeyValueRow("Téléchargements", if (detail.downloadAllowed) "Autorisés" else "Désactivés")
                                KeyValueRow("Demandes", if (detail.requestsAllowed) "Autorisées" else "Bloquées")
                                KeyValueRow("Flux simultanés max", detail.maxStreams?.toString() ?: "Selon le groupe d'accès")
                                KeyValueRow("Transcodages max", detail.maxTranscodes?.toString() ?: "Selon le groupe d'accès")
                                KeyValueRow("Profils max", detail.maxProfiles?.toString() ?: "Selon le groupe d'accès")
                                KeyValueRow("Groupe d'accès", detail.accessGroupId?.let { "#$it" } ?: "Aucun")
                                KeyValueRow("Dernière activité", detail.lastActiveAt?.let { formatRelativeTime(it) } ?: "Jamais")
                                KeyValueRow("Créé le", formatDate(detail.createdAt))
                            }
                        }
                        item {
                            SectionHeader(title = "Permissions")
                            Spacer(Modifier.height(8.dp))
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    when {
                                        detail.role == "admin" -> "Accès administrateur complet sur ce serveur."
                                        detail.permissions.isEmpty() -> "Aucune permission spécifique. Accès utilisateur standard."
                                        else -> detail.permissions.joinToString(" · ")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SiloMuted,
                                )
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.clearSaveError()
                                        showEdit = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SiloBlue, contentColor = Color.White),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Modifier le compte")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.requestPasswordReset() },
                                    enabled = !state.resetting,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    if (state.resetting) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SiloMuted)
                                    } else {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text("Réinitialiser le mot de passe")
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.clearDeleteError()
                                        showDelete = true
                                    },
                                    enabled = !detail.isOwner,
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(17.dp), tint = if (detail.isOwner) SiloDim else SiloRed)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Supprimer ce compte", color = if (detail.isOwner) SiloDim else SiloRed)
                                }
                                if (detail.isOwner) {
                                    Text(
                                        "Le compte propriétaire est protégé et ne peut pas être supprimé ici.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SiloDim,
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                    )
                                }
                            }
                        }
                    }

                    if (showEdit) {
                        EditUserDialog(
                            detail = detail,
                            busy = state.saving,
                            error = state.saveError,
                            onDismiss = {
                                if (!state.saving) {
                                    showEdit = false
                                    viewModel.clearSaveError()
                                }
                            },
                            onSave = { body ->
                                viewModel.updateUser(body) { showEdit = false }
                            },
                        )
                    }
                    if (showDelete) {
                        ConfirmDialog(
                            title = "Supprimer le compte ?",
                            text = "Le compte « ${detail.username} » et ses profils seront supprimés définitivement. Cette action est irréversible.",
                            confirmLabel = "Supprimer",
                            onConfirm = { viewModel.deleteUser { showDelete = false; onDeleted() } },
                            onDismiss = {
                                if (!state.deleting) {
                                    showDelete = false
                                    viewModel.clearDeleteError()
                                }
                            },
                            busy = state.deleting,
                            error = state.deleteError,
                        )
                    }
                    state.resetLink?.let { link ->
                        ResetLinkDialog(link = link, onDismiss = { viewModel.clearReset() })
                    }
                }
            }
        }
    }
}

@Composable
private fun EditUserDialog(
    detail: UserDetail,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (JsonObject) -> Unit,
) {
    var email by remember { mutableStateOf(detail.email) }
    var role by remember { mutableStateOf(detail.role) }
    var enabled by remember { mutableStateOf(detail.enabled) }
    var downloadAllowed by remember { mutableStateOf(detail.downloadAllowed) }
    var requestsAllowed by remember { mutableStateOf(detail.requestsAllowed) }
    var maxStreams by remember { mutableStateOf(detail.maxStreams?.toString() ?: "") }
    var maxTranscodes by remember { mutableStateOf(detail.maxTranscodes?.toString() ?: "") }
    var localError by remember { mutableStateOf<String?>(null) }

    AppDialog(
        title = "Modifier ${detail.username}",
        onDismiss = onDismiss,
        confirmLabel = "Enregistrer",
        confirmEnabled = true,
        busy = busy,
        error = localError ?: error,
        onConfirm = {
            val streams = maxStreams.trim().toLongOrNull()
            val transcodes = maxTranscodes.trim().toLongOrNull()
            localError = when {
                email.isBlank() || !email.contains("@") -> "Indiquez une adresse e-mail valide."
                maxStreams.isNotBlank() && (streams == null || streams < 0) -> "Le nombre de flux doit être un entier positif ou vide."
                maxTranscodes.isNotBlank() && (transcodes == null || transcodes < 0) -> "Le nombre de transcodages doit être un entier positif ou vide."
                else -> null
            }
            if (localError == null) {
                val body = buildJsonObject {
                    put("email", email.trim())
                    if (!detail.isOwner) put("role", role)
                    put("enabled", enabled)
                    put("download_allowed", downloadAllowed)
                    put("requests_allowed", requestsAllowed)
                    if (maxStreams.isBlank()) put("max_streams", JsonNull) else put("max_streams", streams!!)
                    if (maxTranscodes.isBlank()) put("max_transcodes", JsonNull) else put("max_transcodes", transcodes!!)
                }
                onSave(body)
            }
        },
    ) {
        AppTextField(value = email, onValueChange = { email = it; localError = null }, label = "Adresse e-mail", enabled = !busy)
        Spacer(Modifier.height(12.dp))
        DropdownSelector(
            label = if (detail.isOwner) "Rôle (propriétaire non modifiable)" else "Rôle",
            selected = role,
            options = listOf("user" to "Utilisateur", "admin" to "Administrateur"),
            onSelect = { role = it },
            enabled = !busy && !detail.isOwner,
        )
        Spacer(Modifier.height(8.dp))
        ToggleRow("Compte activé", enabled, { enabled = it }, enabled = !busy, subtitle = "Désactiver déconnecte ce compte partout")
        ToggleRow("Téléchargements autorisés", downloadAllowed, { downloadAllowed = it }, enabled = !busy)
        ToggleRow("Demandes autorisées", requestsAllowed, { requestsAllowed = it }, enabled = !busy)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTextField(
                value = maxStreams,
                onValueChange = { maxStreams = it.filter { ch -> ch.isDigit() }.take(6) },
                label = "Flux max",
                placeholder = "Hérite",
                enabled = !busy,
                modifier = Modifier.weight(1f),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
            )
            AppTextField(
                value = maxTranscodes,
                onValueChange = { maxTranscodes = it.filter { ch -> ch.isDigit() }.take(6) },
                label = "Transcodes max",
                placeholder = "Hérite",
                enabled = !busy,
                modifier = Modifier.weight(1f),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("Laissez vide pour hériter des limites du groupe d'accès.", style = MaterialTheme.typography.labelSmall, color = SiloDim)
    }
}

@Composable
private fun ResetLinkDialog(link: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    AppDialog(
        title = "Lien de réinitialisation",
        onDismiss = onDismiss,
        confirmLabel = "Copier le lien",
        dismissLabel = "Fermer",
        onConfirm = {
            clipboard.setText(AnnotatedString(link))
            Toast.makeText(context, "Lien copié.", Toast.LENGTH_SHORT).show()
        },
    ) {
        Text(
            "Partagez ce lien avec l'utilisateur. Il permet de choisir un nouveau mot de passe et expire rapidement.",
            style = MaterialTheme.typography.bodySmall,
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
            Text(link, style = MaterialTheme.typography.bodySmall, color = SiloTeal, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = SiloDim, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text("Le lien n'est affiché qu'une seule fois.", style = MaterialTheme.typography.labelSmall, color = SiloDim)
        }
    }
}
