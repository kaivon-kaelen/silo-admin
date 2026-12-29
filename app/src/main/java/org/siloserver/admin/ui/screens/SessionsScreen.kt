package org.siloserver.admin.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.DeviceItem
import org.siloserver.admin.data.PlaybackSessionItem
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
fun SessionsScreen(
    repository: AdminRepository,
    baseUrl: String,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
) {
    val viewModel: SessionsViewModel = rememberViewModel { SessionsViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by remember { mutableStateOf("sessions") }
    var stopTarget by remember { mutableStateOf<PlaybackSessionItem?>(null) }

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
                    title = "Sessions & appareils",
                    subtitle = "${state.sessions.size} lecture${if (state.sessions.size > 1) "s" else ""} · ${state.devices.size} appareil${if (state.devices.size > 1) "s" else ""}",
                    onMenu = onMenu,
                    onRefresh = { viewModel.refresh() },
                    refreshing = state.refreshing,
                    onOpenConsole = {
                        if (tab == "sessions") onOpenConsole("/admin/sessions", "Sessions") else onOpenConsole("/admin/devices", "Appareils")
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
                    SessionsTabButton("Sessions en direct (${state.sessions.size})", tab == "sessions", Modifier.weight(1f)) { tab = "sessions" }
                    SessionsTabButton("Appareils (${state.devices.size})", tab == "devices", Modifier.weight(1f)) { tab = "devices" }
                }
                Spacer(Modifier.height(8.dp))
                when {
                    state.loading && state.sessions.isEmpty() && state.devices.isEmpty() ->
                        LoadingState(label = "Chargement des sessions…")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        state.error?.let { error ->
                            item { ErrorState(message = error, onRetry = { viewModel.refresh() }) }
                        }
                        if (tab == "sessions") {
                            if (state.sessions.isEmpty() && state.error == null) {
                                item {
                                    EmptyState(
                                        icon = Icons.Rounded.LiveTv,
                                        title = "Aucune lecture en cours",
                                        text = "Les sessions de lecture actives apparaîtront ici en temps réel.",
                                    )
                                }
                            } else {
                                items(state.sessions, key = { it.sessionId }) { session ->
                                    SessionCard(
                                        session = session,
                                        baseUrl = baseUrl,
                                        busy = state.terminatingId == session.sessionId,
                                        onStop = {
                                            viewModel.clearTerminateError()
                                            stopTarget = session
                                        },
                                    )
                                }
                            }
                        } else {
                            if (state.devices.isEmpty() && state.error == null) {
                                item {
                                    EmptyState(
                                        icon = Icons.Rounded.Devices,
                                        title = "Aucun appareil",
                                        text = "Les appareils connectés à ce serveur Silo apparaîtront ici.",
                                    )
                                }
                            } else {
                                items(state.devices.size, key = { index -> "${state.devices[index].userId}-${state.devices[index].deviceId}-$index" }) { index ->
                                    DeviceCard(state.devices[index])
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    stopTarget?.let { session ->
        StopSessionDialog(
            session = session,
            busy = state.terminatingId == session.sessionId,
            error = state.terminateError,
            onDismiss = {
                if (state.terminatingId == null) {
                    stopTarget = null
                    viewModel.clearTerminateError()
                }
            },
            onConfirm = { reason ->
                viewModel.terminateSession(session, reason) { stopTarget = null }
            },
        )
    }
}

@Composable
private fun SessionsTabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) SiloBlueSoft else SiloSurfaceHigh,
        border = BorderStroke(1.dp, if (selected) SiloBlue else SiloBorder),
    ) {
        Box(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color(0xFFD6E0FF) else SiloMuted,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

private fun clock(seconds: Long): String {
    if (seconds < 0) return "0:00"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

private fun playMethodLabel(method: String): Pair<String, Pair<Color, Color>> {
    val normalized = method.lowercase()
    return when {
        normalized.contains("transcode") -> "Transcodage" to (SiloAmberSoft to SiloAmber)
        normalized.contains("remux") -> "Remux" to (SiloBlueSoft to Color(0xFFBFD0FF))
        normalized.contains("direct") || normalized.contains("copy") -> "Direct" to (SiloGreenSoft to SiloGreen)
        method.isBlank() -> "Lecture" to (SiloSurfaceHigh to SiloMuted)
        else -> method.replaceFirstChar { it.uppercase() } to (SiloSurfaceHigh to SiloMuted)
    }
}

@Composable
private fun SessionCard(
    session: PlaybackSessionItem,
    baseUrl: String,
    busy: Boolean,
    onStop: () -> Unit,
) {
    val (methodLabel, methodColors) = playMethodLabel(session.playMethod)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            PosterImage(
                url = session.posterUrl,
                baseUrl = baseUrl,
                modifier = Modifier
                    .width(60.dp)
                    .height(88.dp),
                corner = 10.dp,
                fallbackIcon = Icons.Rounded.LiveTv,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    session.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = SiloText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!session.seriesTitle.isNullOrBlank() && session.mediaTitle.isNotBlank() && session.mediaTitle != session.seriesTitle) {
                    Spacer(Modifier.height(2.dp))
                    Text(session.mediaTitle, style = MaterialTheme.typography.bodySmall, color = SiloMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(methodLabel, methodColors.first, methodColors.second)
                    if (session.isPaused) Pill("En pause", SiloAmberSoft, SiloAmber)
                    if (session.transcodeAudio) Pill("Audio transcodé", SiloSurfaceHigh, SiloMuted)
                }
                Spacer(Modifier.height(7.dp))
                val who = buildString {
                    append(session.username)
                    if (!session.profileName.isNullOrBlank()) append(" · ${session.profileName}")
                    if (!session.clientLabel.isNullOrBlank()) append(" · ${session.clientLabel}")
                }
                Text(who, style = MaterialTheme.typography.labelSmall, color = SiloMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                session.startedAt?.let {
                    Spacer(Modifier.height(2.dp))
                    Text("Depuis ${formatRelativeTime(it)}", style = MaterialTheme.typography.labelSmall, color = SiloDim)
                }
            }
        }
        if (session.progress > 0f) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { session.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = SiloBlue,
                trackColor = SiloSurfaceHigh,
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    clock(session.positionSeconds),
                    style = MaterialTheme.typography.labelSmall,
                    color = SiloMuted,
                    fontFamily = FontFamily.Monospace,
                )
                Spacer(Modifier.weight(1f))
                session.fileDuration?.let {
                    Text(
                        clock(it),
                        style = MaterialTheme.typography.labelSmall,
                        color = SiloDim,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onStop,
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SiloRedSoft,
                contentColor = SiloRed,
                disabledContainerColor = SiloSurfaceHigh,
                disabledContentColor = SiloMuted,
            ),
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = SiloRed)
            } else {
                Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(7.dp))
            Text("Arrêter la session", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DeviceCard(device: DeviceItem) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(SiloTealSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Devices, contentDescription = null, tint = SiloTeal, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(device.deviceName, style = MaterialTheme.typography.titleMedium, color = SiloText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                val platformAndVersion = listOf(device.devicePlatform, device.clientVersion?.let { "v$it" } ?: "").filter { it.isNotBlank() }.joinToString(" · ")
                if (platformAndVersion.isNotBlank()) {
                    Text(platformAndVersion, style = MaterialTheme.typography.bodySmall, color = SiloMuted)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (device.username.isNotBlank()) Pill("@${device.username}", SiloBlueSoft, Color(0xFFBFD0FF))
            Pill("${device.profilesCount} profil${if (device.profilesCount > 1) "s" else ""}", SiloSurfaceHigh, SiloMuted)
            if (device.overrideCount > 0) Pill("${device.overrideCount} réglage${if (device.overrideCount > 1) "s" else ""}", SiloSurfaceHigh, SiloMuted)
        }
        Spacer(Modifier.height(8.dp))
        if (device.email.isNotBlank()) {
            Text(device.email, style = MaterialTheme.typography.labelSmall, color = SiloDim)
            Spacer(Modifier.height(2.dp))
        }
        Text(
            device.lastUpdated?.let { "Dernière activité ${formatRelativeTime(it)}" } ?: "Aucune activité récente",
            style = MaterialTheme.typography.labelSmall,
            color = SiloDim,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Appareil ${device.deviceId}",
            style = MaterialTheme.typography.labelSmall,
            color = SiloDim,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StopSessionDialog(
    session: PlaybackSessionItem,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    AppDialog(
        title = "Arrêter la lecture",
        onDismiss = onDismiss,
        confirmLabel = "Arrêter",
        destructive = true,
        busy = busy,
        error = error,
        onConfirm = { onConfirm(reason.trim().ifBlank { null }) },
    ) {
        Text(
            "La lecture de « ${session.displayTitle} » pour ${session.username} sera interrompue immédiatement sur son appareil.",
            style = MaterialTheme.typography.bodyMedium,
            color = SiloMuted,
        )
        Spacer(Modifier.height(14.dp))
        AppTextField(
            value = reason,
            onValueChange = { reason = it },
            label = "Raison (facultative)",
            placeholder = "Maintenance du serveur, par exemple",
            enabled = !busy,
        )
    }
}
