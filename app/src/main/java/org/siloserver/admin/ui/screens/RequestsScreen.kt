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
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import org.siloserver.admin.data.MediaRequestItem
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.AppDialog
import org.siloserver.admin.ui.components.AppTextField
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
import org.siloserver.admin.ui.theme.SiloBlueSoft
import org.siloserver.admin.ui.theme.SiloBorder
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloGreen
import org.siloserver.admin.ui.theme.SiloGreenSoft
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloRed
import org.siloserver.admin.ui.theme.SiloRedSoft
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun RequestsScreen(
    repository: AdminRepository,
    baseUrl: String,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: RequestsViewModel = rememberViewModel { RequestsViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var approveTarget by remember { mutableStateOf<MediaRequestItem?>(null) }
    var declineTarget by remember { mutableStateOf<MediaRequestItem?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(150)
        viewModel.clearMessage()
    }

    val filters = listOf(
        Triple<String?, String, Long?> ("needs_approval", "À traiter", state.counts?.needsApproval),
        Triple("in_progress", "En cours", state.counts?.inProgress),
        Triple("failed", "Échecs", state.counts?.failed),
        Triple("done", "Terminées", state.counts?.done),
        Triple(null, "Toutes", null),
    )

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    title = "Demandes",
                    subtitle = state.counts?.let { "${it.needsApproval} à traiter · ${it.inProgress} en cours" } ?: "Demandes de médias",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin/requests", "Demandes") },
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
                        RequestFilterPill(
                            label = if (count != null && count > 0) "$label ($count)" else label,
                            selected = state.view == value,
                            onClick = { viewModel.selectView(value) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                when {
                    state.loading -> LoadingState(label = "Chargement des demandes…")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.counts?.enabled == false) {
                            item {
                                SoftBanner(
                                    text = "Les demandes de médias sont désactivées dans les réglages du serveur. Vous pouvez les activer depuis la console.",
                                    icon = Icons.Rounded.WarningAmber,
                                    containerColor = SiloAmberSoft,
                                    contentColor = SiloAmber,
                                    actionLabel = "Console",
                                    onAction = { onOpenConsole("/admin/settings/requests", "Réglages des demandes") },
                                )
                            }
                        }
                        state.error?.let { error ->
                            item { ErrorState(message = error, onRetry = { viewModel.refresh() }) }
                        }
                        if (state.requests.isEmpty() && state.error == null) {
                            item {
                                EmptyState(
                                    icon = Icons.Rounded.Send,
                                    title = "Aucune demande",
                                    text = when (state.view) {
                                        "needs_approval" -> "Toutes les demandes ont été traitées."
                                        "failed" -> "Aucune demande en échec."
                                        "in_progress" -> "Aucune demande en cours de traitement."
                                        "done" -> "Aucune demande terminée pour le moment."
                                        else -> "Aucune demande de média n'a été enregistrée."
                                    },
                                )
                            }
                        } else {
                            items(state.requests, key = { it.id }) { request ->
                                RequestCard(
                                    request = request,
                                    baseUrl = baseUrl,
                                    busy = state.actionBusyId == request.id,
                                    onApprove = {
                                        viewModel.clearActionError()
                                        approveTarget = request
                                    },
                                    onDecline = {
                                        viewModel.clearActionError()
                                        declineTarget = request
                                    },
                                    onCancel = { viewModel.simpleAction(request, "cancel") },
                                    onRetry = { viewModel.simpleAction(request, "retry") },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    approveTarget?.let { request ->
        RequestActionDialog(
            request = request,
            approve = true,
            busy = state.actionBusyId == request.id,
            error = state.actionError,
            onDismiss = {
                if (state.actionBusyId == null) {
                    approveTarget = null
                    viewModel.clearActionError()
                }
            },
            onConfirm = { reason ->
                viewModel.dialogAction(request, "approve", reason) { approveTarget = null }
            },
        )
    }
    declineTarget?.let { request ->
        RequestActionDialog(
            request = request,
            approve = false,
            busy = state.actionBusyId == request.id,
            error = state.actionError,
            onDismiss = {
                if (state.actionBusyId == null) {
                    declineTarget = null
                    viewModel.clearActionError()
                }
            },
            onConfirm = { reason ->
                viewModel.dialogAction(request, "decline", reason) { declineTarget = null }
            },
        )
    }
}

@Composable
private fun RequestFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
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
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
        )
    }
}

private fun requestColors(request: MediaRequestItem): Pair<Color, Color> = when {
    request.isPending -> SiloAmberSoft to SiloAmber
    request.isFailed -> SiloRedSoft to SiloRed
    request.outcome == "declined" -> SiloRedSoft to SiloRed
    request.outcome == "cancelled" -> SiloSurfaceHigh to SiloMuted
    request.status == "completed" -> SiloGreenSoft to SiloGreen
    else -> SiloBlueSoft to Color(0xFFBFD0FF)
}

@Composable
private fun RequestCard(
    request: MediaRequestItem,
    baseUrl: String,
    busy: Boolean,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
) {
    val (container, content) = requestColors(request)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            PosterImage(
                url = request.posterUrl,
                baseUrl = baseUrl,
                modifier = Modifier
                    .width(60.dp)
                    .height(88.dp),
                corner = 10.dp,
                fallbackIcon = Icons.Rounded.Send,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(request.title, style = MaterialTheme.typography.titleMedium, color = SiloText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(if (request.mediaType == "series") "Série" else "Film", SiloSurfaceHigh, SiloMuted)
                    request.year?.let { Pill(it.toString(), SiloSurfaceHigh, SiloMuted) }
                    Pill(request.statusLabel, container, content)
                }
                Spacer(Modifier.height(7.dp))
                val requester = when {
                    !request.requestedByProfileId.isNullOrBlank() -> "Profil #${request.requestedByProfileId}${request.requestedByUserId?.let { " · compte #$it" } ?: ""}"
                    !request.requestedByUserId.isNullOrBlank() -> "Compte #${request.requestedByUserId}"
                    else -> "Demandeur inconnu"
                }
                Text(requester, style = MaterialTheme.typography.labelSmall, color = SiloDim)
                Spacer(Modifier.height(2.dp))
                Text("Demandée ${formatRelativeTime(request.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SiloDim)
            }
        }
        if (!request.outcomeReason.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = request.outcomeReason,
                style = MaterialTheme.typography.bodySmall,
                color = SiloMuted,
            )
        }
        if (!request.lastError.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SiloRed, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(request.lastError, style = MaterialTheme.typography.bodySmall, color = SiloRed)
            }
        }
        if (request.isPending || request.isActive || request.isFailed) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                if (request.isPending) {
                    Button(
                        onClick = onApprove,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SiloBlue, contentColor = Color.White),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                    ) {
                        Text("Approuver", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onDecline,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                    ) {
                        Text("Refuser", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (request.isActive) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                    ) {
                        if (busy) CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = SiloMuted)
                        else Text("Annuler la demande")
                    }
                }
                if (request.isFailed) {
                    Button(
                        onClick = onRetry,
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SiloBlue, contentColor = Color.White),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 18.dp),
                    ) {
                        if (busy) CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Color.White)
                        else Text("Réessayer")
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestActionDialog(
    request: MediaRequestItem,
    approve: Boolean,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    AppDialog(
        title = if (approve) "Approuver la demande" else "Refuser la demande",
        onDismiss = onDismiss,
        confirmLabel = if (approve) "Approuver" else "Refuser",
        destructive = !approve,
        busy = busy,
        error = error,
        onConfirm = { onConfirm(reason.trim().ifBlank { null }) },
    ) {
        Text(
            text = if (approve) {
                "« ${request.title} » sera envoyée au routeur de demandes et pourra être téléchargée par les intégrations configurées."
            } else {
                "« ${request.title} » sera refusée. Vous pouvez indiquer un motif au demandeur."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SiloMuted,
        )
        Spacer(Modifier.height(14.dp))
        AppTextField(
            value = reason,
            onValueChange = { reason = it },
            label = if (approve) "Note interne (facultatif)" else "Motif du refus (facultatif)",
            singleLine = false,
            minLines = 2,
            enabled = !busy,
        )
    }
}
