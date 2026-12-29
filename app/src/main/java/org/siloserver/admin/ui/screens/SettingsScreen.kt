package org.siloserver.admin.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.SettingsSnapshot
import org.siloserver.admin.data.humanizeKey
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.AppDialog
import org.siloserver.admin.ui.components.AppTextField
import org.siloserver.admin.ui.components.EmptyState
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.LoadingState
import org.siloserver.admin.ui.components.Pill
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.components.SectionHeader
import org.siloserver.admin.ui.components.SoftBanner
import org.siloserver.admin.ui.components.ToggleRow
import org.siloserver.admin.ui.rememberViewModel
import org.siloserver.admin.ui.theme.SiloAmber
import org.siloserver.admin.ui.theme.SiloAmberSoft
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloBorder
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloTeal
import org.siloserver.admin.ui.theme.SiloTealSoft
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun SettingsScreen(
    repository: AdminRepository,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: SettingsViewModel = rememberViewModel { SettingsViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editingKey by remember { mutableStateOf<String?>(null) }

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
                    title = "Réglages",
                    subtitle = state.snapshot?.let { "${it.values.size} réglages du serveur" } ?: "Configuration du serveur",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/settings/general", "Réglages") },
                )
            },
        ) { padding ->
            when {
                state.loading && state.snapshot == null -> LoadingState(
                    modifier = Modifier.padding(padding),
                    label = "Chargement des réglages…",
                )
                state.snapshot == null -> Box(modifier = Modifier.padding(padding).padding(16.dp)) {
                    ErrorState(message = state.error ?: "Réglages indisponibles.", onRetry = { viewModel.refresh() })
                }
                else -> {
                    val snapshot = state.snapshot!!
                    val grouped = remember(snapshot.values, snapshot.configuredSecrets, snapshot.managedByEnv, state.query, state.restartKeys) {
                        buildSettingGroups(snapshot, state.query, state.restartKeys)
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        item {
                            SoftBanner(
                                text = "Ces réglages s'appliquent à tout le serveur. Certains changements ne prennent effet qu'après un redémarrage de Silo.",
                                icon = Icons.Rounded.Tune,
                            )
                        }
                        if (state.restartKeys.isNotEmpty()) {
                            item {
                                SoftBanner(
                                    text = "Redémarrage requis pour : ${state.restartKeys.sorted().joinToString(", ")}",
                                    icon = Icons.Rounded.Refresh,
                                    containerColor = SiloAmberSoft,
                                    contentColor = SiloAmber,
                                )
                            }
                        }
                        item {
                            AppTextField(
                                value = state.query,
                                onValueChange = { viewModel.setQuery(it) },
                                label = "Rechercher un réglage",
                                placeholder = "Nom, clé ou valeur",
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
                            item { ErrorState(message = error, onRetry = { viewModel.refresh() }) }
                        }
                        if (grouped.isEmpty()) {
                            item {
                                EmptyState(
                                    icon = Icons.Rounded.Settings,
                                    title = "Aucun réglage",
                                    text = if (state.query.isBlank()) "Ce serveur n'expose aucun réglage modifiable." else "Aucun réglage ne correspond à « ${state.query.trim()} ».",
                                )
                            }
                        } else {
                            grouped.forEach { (category, entries) ->
                                item(key = "category-$category") {
                                    SectionHeader(title = settingsCategoryLabel(category))
                                }
                                item(key = "card-$category") {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        entries.forEachIndexed { index, entry ->
                                            SettingRow(
                                                key = entry.key,
                                                value = entry.value,
                                                isSecret = entry.isSecret,
                                                managedByEnvVar = snapshot.managedByEnv[entry.key],
                                                restartRequired = entry.restartRequired,
                                                onClick = {
                                                    viewModel.clearSaveError()
                                                    editingKey = entry.key
                                                },
                                            )
                                            if (index < entries.lastIndex) {
                                                HorizontalDivider(color = SiloBorder.copy(alpha = 0.55f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    editingKey?.let { key ->
                        val current = snapshot.values[key]
                        val secret = key in snapshot.configuredSecrets || isSecretSettingKey(key)
                        EditSettingDialog(
                            key = key,
                            currentValue = current,
                            isSecret = secret,
                            busy = state.saving,
                            error = state.saveError,
                            onDismiss = {
                                if (!state.saving) {
                                    editingKey = null
                                    viewModel.clearSaveError()
                                }
                            },
                            onSave = { newValue ->
                                viewModel.updateSetting(key, newValue) { editingKey = null }
                            },
                        )
                    }
                }
            }
        }
    }
}

private data class SettingEntry(
    val key: String,
    val value: String,
    val isSecret: Boolean,
    val restartRequired: Boolean,
)

private fun buildSettingGroups(
    snapshot: SettingsSnapshot,
    query: String,
    restartKeys: Set<String>,
): List<Pair<String, List<SettingEntry>>> {
    val needle = query.trim().lowercase()
    val entries = snapshot.values.map { (key, value) ->
        val secret = key in snapshot.configuredSecrets || isSecretSettingKey(key)
        SettingEntry(
            key = key,
            value = value,
            isSecret = secret,
            restartRequired = key in restartKeys,
        )
    }.filter { entry ->
        if (needle.isBlank()) true
        else entry.key.lowercase().contains(needle) ||
            humanizeKey(entry.key).lowercase().contains(needle) ||
            settingsCategoryLabel(entry.key.substringBefore('.')).lowercase().contains(needle) ||
            (!entry.isSecret && entry.value.lowercase().contains(needle))
    }.sortedWith(compareBy({ it.key.substringBefore('.') }, { it.key }))

    val grouped = LinkedHashMap<String, MutableList<SettingEntry>>()
    entries.forEach { entry ->
        val category = entry.key.substringBefore('.')
        grouped.getOrPut(category) { mutableListOf() }.add(entry)
    }
    return grouped.map { it.key to it.value }
}

@Composable
private fun SettingRow(
    key: String,
    value: String,
    isSecret: Boolean,
    managedByEnvVar: String?,
    restartRequired: Boolean,
    onClick: () -> Unit,
) {
    val locked = managedByEnvVar != null
    val displayValue = when {
        locked -> "Défini par la variable $managedByEnvVar"
        isSecret -> "••••••••"
        value.isEmpty() -> "Non défini (valeur par défaut)"
        else -> value
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !locked, onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                humanizeKey(key),
                style = MaterialTheme.typography.bodyMedium,
                color = if (locked) SiloMuted else SiloText,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (restartRequired) {
                Spacer(Modifier.width(6.dp))
                Pill("Redémarrage", SiloAmberSoft, SiloAmber)
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.ChevronRight,
                contentDescription = if (locked) "Verrouillé" else "Modifier",
                tint = SiloDim,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            key,
            style = MaterialTheme.typography.labelSmall,
            color = SiloDim,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                displayValue,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    locked -> SiloAmber
                    isSecret -> SiloTeal
                    value.isEmpty() -> SiloDim
                    else -> SiloText
                },
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isSecret && !locked) {
                Pill("Secret", SiloTealSoft, SiloTeal)
            }
        }
    }
}

@Composable
private fun EditSettingDialog(
    key: String,
    currentValue: String?,
    isSecret: Boolean,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val isBoolean = !isSecret && (currentValue == "true" || currentValue == "false")
    var booleanValue by remember { mutableStateOf(currentValue == "true") }
    var textValue by remember { mutableStateOf(if (isSecret) "" else currentValue.orEmpty()) }
    var localError by remember { mutableStateOf<String?>(null) }

    AppDialog(
        title = humanizeKey(key),
        onDismiss = onDismiss,
        confirmLabel = "Enregistrer",
        busy = busy,
        error = localError ?: error,
        onConfirm = {
            if (isBoolean) {
                onSave(booleanValue.toString())
            } else {
                localError = if (isSecret && textValue.isBlank()) "Saisissez une nouvelle valeur." else null
                if (localError == null) onSave(textValue)
            }
        },
    ) {
        Text(
            key,
            style = MaterialTheme.typography.labelSmall,
            color = SiloDim,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(10.dp))
        if (isBoolean) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SiloTealSoft.copy(alpha = 0.35f))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                ToggleRow(
                    title = if (booleanValue) "Activé" else "Désactivé",
                    checked = booleanValue,
                    onCheckedChange = { booleanValue = it },
                    enabled = !busy,
                )
            }
        } else {
            AppTextField(
                value = textValue,
                onValueChange = { textValue = it; localError = null },
                label = if (isSecret) "Nouvelle valeur" else "Valeur",
                placeholder = when {
                    isSecret && !currentValue.isNullOrBlank() -> "Valeur enregistrée — saisissez une nouvelle valeur"
                    isSecret -> "Saisissez la valeur secrète"
                    else -> "Valeur du réglage"
                },
                singleLine = false,
                minLines = 2,
                enabled = !busy,
                isPassword = isSecret,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    isSecret -> "La valeur actuelle n'est jamais renvoyée par le serveur. Enregistrez une nouvelle valeur pour la remplacer."
                    else -> "Laissez vide pour utiliser la valeur par défaut du serveur, si ce réglage le permet."
                },
                style = MaterialTheme.typography.labelSmall,
                color = SiloDim,
            )
        }
    }
}
