package org.siloserver.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.siloserver.admin.data.AdminRepository
import org.siloserver.admin.data.DownloadsStats
import org.siloserver.admin.data.LibraryItem
import org.siloserver.admin.data.ServerStatus
import org.siloserver.admin.data.Timeseries
import org.siloserver.admin.data.TimeseriesPoint
import org.siloserver.admin.data.formatBytes
import org.siloserver.admin.data.formatCount
import org.siloserver.admin.data.formatDurationCompact
import org.siloserver.admin.data.formatRelativeTime
import org.siloserver.admin.data.libraryTypeLabel
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.components.LoadingState
import org.siloserver.admin.ui.components.Pill
import org.siloserver.admin.ui.components.PosterImage
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.components.SectionHeader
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
import org.siloserver.admin.ui.theme.SiloSurface
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloTeal
import org.siloserver.admin.ui.theme.SiloTealSoft
import org.siloserver.admin.ui.theme.SiloText
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    repository: AdminRepository,
    baseUrl: String,
    onMenu: () -> Unit,
    onOpenConsole: (path: String, title: String) -> Unit,
    onOpenUsers: () -> Unit,
    onOpenLibraries: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenRequests: () -> Unit,
    onOpenIssues: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenBackups: () -> Unit,
    onOpenApiKeys: () -> Unit,
) {
    val viewModel: DashboardViewModel = org.siloserver.admin.ui.rememberViewModel { DashboardViewModel(repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val host = baseUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')

    val context = LocalContext.current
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
                    title = "Tableau de bord",
                    subtitle = host,
                    onMenu = onMenu,
                    onRefresh = { viewModel.load(refresh = true) },
                    refreshing = state.refreshing,
                    onOpenConsole = { onOpenConsole("/admin", "Tableau de bord") },
                )
            },
        ) { innerPadding ->
            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = { viewModel.load(refresh = true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (state.loading && state.stats == null) {
                    LoadingState(label = "Chargement du serveur…")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (state.error != null) {
                            item {
                                ErrorState(
                                    message = state.error ?: "",
                                    onRetry = { viewModel.load(refresh = false) },
                                )
                            }
                        }
                        item {
                            HeroStatusCard(
                                status = state.status,
                                build = state.build,
                                host = host,
                                scanning = state.scanningAll,
                                onScanAll = { viewModel.scanAllLibraries() },
                                onOpenConsole = { onOpenConsole("/admin/settings/general", "Réglages du serveur") },
                            )
                        }
                        item {
                            val stats = state.stats
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    StatCard(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.Movie,
                                        accent = SiloBlue,
                                        label = "Titres",
                                        value = formatCount(stats?.totalItems ?: 0),
                                        hint = "${formatCount(stats?.totalMovies ?: 0)} films · ${formatCount(stats?.totalShows ?: 0)} séries",
                                        onClick = onOpenLibraries,
                                    )
                                    StatCard(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.People,
                                        accent = SiloTeal,
                                        label = "Comptes",
                                        value = formatCount(stats?.totalUsers ?: 0),
                                        hint = "Comptes du serveur",
                                        onClick = onOpenUsers,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    StatCard(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.PlayCircle,
                                        accent = SiloAmber,
                                        label = "Flux actifs",
                                        value = formatCount(stats?.activeStreams ?: 0),
                                        hint = "Lectures en cours",
                                        onClick = onOpenSessions,
                                    )
                                    StatCard(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.Storage,
                                        accent = Color(0xFFB18CFF),
                                        label = "Stockage",
                                        value = formatBytes(stats?.totalStorageBytes ?: 0),
                                        hint = "${formatCount(stats?.totalFiles ?: 0)} fichiers",
                                        onClick = { onOpenConsole("/admin/settings/storage", "Stockage") },
                                    )
                                }
                            }
                        }
                        item {
                            StreamsChartCard(
                                timeseries = state.timeseries,
                                hours = state.rangeHours,
                                loading = state.chartLoading,
                                onRangeChange = { viewModel.setRange(it) },
                            )
                        }
                        item {
                            LiveNowCard(
                                sessions = state.sessions,
                                baseUrl = baseUrl,
                                onSeeAll = onOpenSessions,
                            )
                        }
                        item {
                            TopTitlesCard(
                                titles = state.top?.titles ?: emptyList(),
                                profiles = state.top?.profiles ?: emptyList(),
                            )
                        }
                        item {
                            DownloadsMiniCard(
                                downloads = state.downloads,
                                onOpen = { onOpenConsole("/admin/downloads", "Téléchargements") },
                            )
                        }
                        item {
                            LibrariesOverview(
                                libraries = state.libraries,
                                baseUrl = baseUrl,
                                onManage = onOpenLibraries,
                            )
                        }
                        item {
                            SectionHeader(title = "Raccourcis")
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ShortcutCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Send,
                                    label = "Demandes",
                                    onClick = onOpenRequests,
                                )
                                ShortcutCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Flag,
                                    label = "Signalements",
                                    onClick = onOpenIssues,
                                )
                                ShortcutCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Schedule,
                                    label = "Tâches",
                                    onClick = onOpenTasks,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ShortcutCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Article,
                                    label = "Journal",
                                    onClick = onOpenLogs,
                                )
                                ShortcutCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Backup,
                                    label = "Sauvegardes",
                                    onClick = onOpenBackups,
                                )
                                ShortcutCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.VpnKey,
                                    label = "Clés API",
                                    onClick = onOpenApiKeys,
                                )
                            }
                        }
                        item {
                            FullConsoleCard(onOpen = { onOpenConsole("/admin", "Console Silo") })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatusCard(
    status: ServerStatus?,
    build: String?,
    host: String,
    scanning: Boolean,
    onScanAll: () -> Unit,
    onOpenConsole: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF17327F), Color(0xFF0D193D), SiloSurface),
                ),
            )
            .border(1.dp, Color(0xFF2B458F), shape)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(SiloGreen),
            )
            Spacer(Modifier.width(8.dp))
            Text("Serveur en ligne", style = MaterialTheme.typography.titleMedium, color = SiloText, modifier = Modifier.weight(1f))
            if (build != null) {
                Pill(text = build, containerColor = Color(0xFF1A2C5F), contentColor = Color(0xFFC7D6FF))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(host, style = MaterialTheme.typography.bodySmall, color = Color(0xFFA9BBE6))
        if (status != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(
                    text = if (status.restartRequired) "Redémarrage requis" else "Configuration à jour",
                    containerColor = if (status.restartRequired) SiloAmberSoft else SiloGreenSoft,
                    contentColor = if (status.restartRequired) SiloAmber else SiloGreen,
                )
                if (status.errors24h > 0 || status.warnings24h > 0) {
                    Pill(
                        text = "${formatCount(status.errors24h)} err. · ${formatCount(status.warnings24h)} avert. / 24 h",
                        containerColor = if (status.errors24h > 0) MaterialTheme.colorScheme.errorContainer else SiloAmberSoft,
                        contentColor = if (status.errors24h > 0) SiloRed else SiloAmber,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onScanAll,
                enabled = !scanning,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF4968BE)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDCE5FF)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (scanning) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(7.dp))
                Text("Tout scanner", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenConsole,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF4968BE)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDCE5FF)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text("Réglages serveur", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    hint: String,
    onClick: () -> Unit,
) {
    GlassCard(modifier = modifier.height(126.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(9.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = SiloMuted, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, color = SiloText, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(hint, style = MaterialTheme.typography.labelSmall, color = SiloDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun RangeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) SiloBlueSoft else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) SiloBlue else SiloBorder),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFFD6E0FF) else SiloMuted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun StreamsChartCard(
    timeseries: Timeseries?,
    hours: Int,
    loading: Boolean,
    onRangeChange: (Int) -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Activité des flux", style = MaterialTheme.typography.titleMedium, color = SiloText)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${formatBytes(timeseries?.egressBytes ?: 0)} transférés sur la période",
                    style = MaterialTheme.typography.bodySmall,
                    color = SiloMuted,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RangeChip("24 h", hours == 24) { onRangeChange(24) }
                RangeChip("7 j", hours == 168) { onRangeChange(168) }
                RangeChip("30 j", hours == 720) { onRangeChange(720) }
            }
        }
        Spacer(Modifier.height(16.dp))
        val points = timeseries?.points ?: emptyList()
        val hasData = points.any { it.streams > 0 || it.direct + it.remux + it.transcode > 0 }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp),
            contentAlignment = Alignment.Center,
        ) {
            StreamsChart(points = points, modifier = Modifier.fillMaxSize())
            if (loading) {
                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(24.dp), color = SiloBlue, strokeWidth = 2.5.dp)
            } else if (!hasData) {
                Text(
                    "Aucune lecture enregistrée sur la période",
                    style = MaterialTheme.typography.bodySmall,
                    color = SiloDim,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot("Direct", SiloBlue)
            LegendDot("Remux", SiloTeal)
            LegendDot("Transcode", SiloAmber)
            Spacer(Modifier.weight(1f))
            val maxStreams = points.maxOfOrNull { max(it.streams, it.direct + it.remux + it.transcode) } ?: 0
            Text("Pic : ${formatCount(maxStreams)}", style = MaterialTheme.typography.labelSmall, color = SiloDim)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = SiloMuted)
    }
}

@Composable
private fun StreamsChart(points: List<TimeseriesPoint>, modifier: Modifier = Modifier) {
    val sampled = if (points.size > 72) {
        val step = points.size / 72
        points.filterIndexed { index, _ -> index % step == 0 }
    } else points
    val segments = sampled.map {
        val totalSplit = it.direct + it.remux + it.transcode
        if (totalSplit == 0L && it.streams > 0) Triple(it.streams, 0L, 0L) else Triple(it.direct, it.remux, it.transcode)
    }
    val maxValue = max(1L, segments.maxOfOrNull { it.first + it.second + it.third } ?: 1L)
    Canvas(modifier = modifier) {
        val gridColor = Color(0xFF22304B)
        val w = size.width
        val h = size.height
        for (i in 0..3) {
            val y = h * i / 3f
            drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1.dp.toPx())
        }
        if (segments.isEmpty()) return@Canvas
        val step = w / segments.size
        val barWidth = (step * 0.58f).coerceIn(2.dp.toPx(), 16.dp.toPx())
        val maxBarHeight = h - 4.dp.toPx()
        segments.forEachIndexed { index, (direct, remux, transcode) ->
            val x = index * step + (step - barWidth) / 2f
            var bottom = h
            fun drawSegment(value: Long, color: Color) {
                if (value <= 0L) return
                val segHeight = (value.toFloat() / maxValue.toFloat()) * maxBarHeight
                val top = (bottom - segHeight).coerceAtLeast(0f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, (bottom - top).coerceAtLeast(0.5f)),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
                bottom = top - 1.dp.toPx()
            }
            drawSegment(direct, SiloBlue)
            drawSegment(remux, SiloTeal)
            drawSegment(transcode, SiloAmber)
        }
    }
}

@Composable
private fun LiveNowCard(
    sessions: List<org.siloserver.admin.data.PlaybackSessionItem>,
    baseUrl: String,
    onSeeAll: () -> Unit,
) {
    Column {
        SectionHeader(title = "En direct", actionLabel = "Tout voir", onAction = onSeeAll)
        Spacer(Modifier.height(8.dp))
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onSeeAll) {
            if (sessions.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(SiloSurfaceHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = SiloDim)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Aucune lecture en cours", style = MaterialTheme.typography.titleSmall, color = SiloText)
                        Text("Les sessions actives apparaîtront ici.", style = MaterialTheme.typography.bodySmall, color = SiloMuted)
                    }
                }
            } else {
                sessions.take(3).forEachIndexed { index, session ->
                    if (index > 0) Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PosterImage(
                            url = session.posterUrl,
                            baseUrl = baseUrl,
                            modifier = Modifier
                                .width(42.dp)
                                .height(62.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                session.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = SiloText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                listOfNotNull(session.username, session.profileName, session.clientLabel).distinct().joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = SiloMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(7.dp))
                            LinearProgressIndicator(
                                progress = { session.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = SiloBlue,
                                trackColor = SiloSurfaceHigh,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            if (session.isPaused) {
                                Icon(Icons.Rounded.Pause, contentDescription = "En pause", tint = SiloAmber, modifier = Modifier.size(18.dp))
                            } else {
                                Pill(
                                    text = session.playMethod.ifBlank { "Lecture" }.replaceFirstChar { it.uppercase() },
                                    containerColor = SiloTealSoft,
                                    contentColor = SiloTeal,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopTitlesCard(
    titles: List<org.siloserver.admin.data.TopTitle>,
    profiles: List<org.siloserver.admin.data.TopProfile>,
) {
    Column {
        SectionHeader(title = "Top titres · 7 jours")
        Spacer(Modifier.height(8.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            if (titles.isEmpty()) {
                Text("Pas encore assez de lectures pour établir un classement.", style = MaterialTheme.typography.bodySmall, color = SiloMuted)
            } else {
                titles.forEachIndexed { index, title ->
                    if (index > 0) {
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(SiloBorder.copy(alpha = 0.5f)))
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (index == 0) SiloBlueSoft else SiloSurfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (index == 0) Color(0xFFD6E0FF) else SiloMuted,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title.title, style = MaterialTheme.typography.titleSmall, color = SiloText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${if (title.mediaType == "series" || title.mediaType == "show") "Série" else "Film"} · ${formatCount(title.plays)} lecture${if (title.plays > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SiloDim,
                            )
                        }
                        Text(formatDurationCompact(title.totalSeconds), style = MaterialTheme.typography.labelMedium, color = SiloMuted)
                    }
                }
            }
            if (profiles.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(SiloBorder.copy(alpha = 0.5f)))
                Spacer(Modifier.height(12.dp))
                Text("Profils les plus actifs", style = MaterialTheme.typography.labelMedium, color = SiloMuted)
                Spacer(Modifier.height(8.dp))
                profiles.take(3).forEach { profile ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(SiloTealSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                profile.profileName.take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = SiloTeal,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(9.dp))
                        Text(
                            listOf(profile.profileName, profile.username).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = SiloText,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${formatDurationCompact(profile.totalSeconds)} · ${profile.plays} lectures",
                            style = MaterialTheme.typography.labelSmall,
                            color = SiloDim,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadsMiniCard(downloads: DownloadsStats?, onOpen: () -> Unit) {
    if (downloads == null) return
    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SiloBlueSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Storage, contentDescription = null, tint = SiloBlue, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Téléchargements hors ligne", style = MaterialTheme.typography.titleSmall, color = SiloText)
                Text(
                    "${formatCount(downloads.activeDownloads)} actifs · ${formatCount(downloads.completed24h)} terminés aujourd'hui · ${formatBytes(downloads.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SiloMuted,
                )
            }
        }
    }
}

@Composable
private fun LibrariesOverview(
    libraries: List<LibraryItem>,
    baseUrl: String,
    onManage: () -> Unit,
) {
    Column {
        SectionHeader(title = "Bibliothèques", actionLabel = "Gérer", onAction = onManage)
        Spacer(Modifier.height(8.dp))
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onManage) {
            if (libraries.isEmpty()) {
                Text("Aucune bibliothèque configurée pour le moment.", style = MaterialTheme.typography.bodySmall, color = SiloMuted)
            } else {
                libraries.take(4).forEachIndexed { index, library ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PosterImage(
                            url = library.posterUrl,
                            baseUrl = baseUrl,
                            modifier = Modifier
                                .width(38.dp)
                                .height(50.dp),
                            corner = 8.dp,
                            fallbackIcon = Icons.Rounded.Movie,
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(library.name, style = MaterialTheme.typography.titleSmall, color = SiloText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${libraryTypeLabel(library.type)} · ${library.paths.size} dossier${if (library.paths.size > 1) "s" else ""} · ${library.lastScannedAt?.let { "scannée ${formatRelativeTime(it)}" } ?: "jamais scannée"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SiloDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Pill(
                            text = if (library.enabled) "Active" else "Désactivée",
                            containerColor = if (library.enabled) SiloGreenSoft else SiloSurfaceHigh,
                            contentColor = if (library.enabled) SiloGreen else SiloMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SiloSurface)
            .border(1.dp, SiloBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(SiloBlueSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFFBFD0FF), modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = SiloText, maxLines = 1)
    }
}

@Composable
private fun FullConsoleCard(onOpen: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Console Silo complète", style = MaterialTheme.typography.titleSmall, color = SiloText)
                Spacer(Modifier.height(3.dp))
                Text(
                    "Insights, collections, TV en direct, nœuds, plugins, politique d'accès et tous les réglages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SiloMuted,
                )
            }
            Spacer(Modifier.width(10.dp))
            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = SiloBlue, modifier = Modifier.size(26.dp))
        }
    }
}
