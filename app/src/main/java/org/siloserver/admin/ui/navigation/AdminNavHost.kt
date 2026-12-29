package org.siloserver.admin.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import kotlinx.coroutines.launch
import org.siloserver.admin.AppContainer
import org.siloserver.admin.BuildConfig
import org.siloserver.admin.data.Account
import org.siloserver.admin.data.Profile
import org.siloserver.admin.ui.components.BrandMark
import org.siloserver.admin.ui.screens.ApiKeysScreen
import org.siloserver.admin.ui.screens.BackupsScreen
import org.siloserver.admin.ui.screens.DashboardScreen
import org.siloserver.admin.ui.screens.IssuesScreen
import org.siloserver.admin.ui.screens.LibrariesScreen
import org.siloserver.admin.ui.screens.LogsScreen
import org.siloserver.admin.ui.screens.RequestsScreen
import org.siloserver.admin.ui.screens.SessionsScreen
import org.siloserver.admin.ui.screens.SettingsScreen
import org.siloserver.admin.ui.screens.TasksScreen
import org.siloserver.admin.ui.screens.UserDetailScreen
import org.siloserver.admin.ui.screens.UsersScreen
import org.siloserver.admin.ui.theme.SiloBg
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloBlueSoft
import org.siloserver.admin.ui.theme.SiloBorder
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloRed
import org.siloserver.admin.ui.theme.SiloSurface
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloTeal
import org.siloserver.admin.ui.theme.SiloText

private data class DrawerEntry(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private data class ConsoleLink(
    val title: String,
    val path: String,
)

private val monitorEntries = listOf(
    DrawerEntry("dashboard", "Tableau de bord", Icons.Rounded.Dashboard),
    DrawerEntry("sessions", "Sessions & appareils", Icons.Rounded.LiveTv),
    DrawerEntry("tasks", "Tâches", Icons.Rounded.Schedule),
    DrawerEntry("logs", "Journaux", Icons.Rounded.Article),
)

private val manageEntries = listOf(
    DrawerEntry("users", "Utilisateurs", Icons.Rounded.People),
    DrawerEntry("libraries", "Bibliothèques", Icons.Rounded.LibraryBooks),
    DrawerEntry("requests", "Demandes", Icons.Rounded.Send),
    DrawerEntry("issues", "Signalements", Icons.Rounded.Flag),
    DrawerEntry("backups", "Sauvegardes", Icons.Rounded.Backup),
    DrawerEntry("api-keys", "Clés API", Icons.Rounded.Key),
    DrawerEntry("settings", "Réglages", Icons.Rounded.Settings),
)

private val consoleLinks = listOf(
    ConsoleLink("Vue d'ensemble", "/admin"),
    ConsoleLink("Insights & activité", "/admin/insights"),
    ConsoleLink("Journaux du serveur", "/admin/logs"),
    ConsoleLink("Diagnostics clients", "/admin/diagnostics"),
    ConsoleLink("Collections", "/admin/collections"),
    ConsoleLink("Sections d'accueil", "/admin/sections"),
    ConsoleLink("Sous-titres", "/admin/subtitles"),
    ConsoleLink("Analyse automatique", "/admin/autoscan"),
    ConsoleLink("Activité d'analyse", "/admin/autoscan/activity"),
    ConsoleLink("Découverte des demandes", "/admin/requests/discover"),
    ConsoleLink("Groupes d'accès", "/admin/access-groups"),
    ConsoleLink("Appareils & profils", "/admin/devices"),
    ConsoleLink("Historique de lecture", "/admin/history"),
    ConsoleLink("Import d'historique", "/admin/history-import"),
    ConsoleLink("Marqueurs", "/admin/marker-history"),
    ConsoleLink("Nœuds de streaming", "/admin/nodes"),
    ConsoleLink("Téléchargements préparés", "/admin/downloads"),
    ConsoleLink("TV en direct", "/admin/live/channels"),
    ConsoleLink("Sources TV", "/admin/live/sources"),
    ConsoleLink("Collections TV", "/admin/live/collections"),
    ConsoleLink("Maintenance", "/admin/maintenance"),
    ConsoleLink("Politique d'accès", "/admin/policy"),
    ConsoleLink("Plugins", "/admin/plugins"),
    ConsoleLink("Recommandations", "/admin/recommendations"),
    ConsoleLink("Clés API (console)", "/admin/api-keys"),
    ConsoleLink("Sauvegardes & restauration", "/admin/backups"),
    ConsoleLink("Réglages du serveur", "/admin/settings/general"),
)

@Composable
fun AdminNavHost(
    container: AppContainer,
    account: Account,
    profile: Profile?,
    onOpenConsole: (path: String, title: String) -> Unit,
    onLogout: () -> Unit,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val baseUrl = container.store.baseUrl
    val repository = container.repository

    val openMenu: () -> Unit = { scope.launch { drawerState.open() } }

    fun openDrawerTarget(entry: DrawerEntry) {
        scope.launch {
            drawerState.close()
            if (currentRoute != entry.route) {
                navController.navigate(entry.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    fun openConsoleTarget(title: String, path: String) {
        scope.launch {
            drawerState.close()
            onOpenConsole(path, title)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SiloSurface,
                drawerContentColor = SiloText,
                drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
                modifier = Modifier.width(312.dp),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(size = 42.dp)
                        Spacer(Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Silo Admin", style = MaterialTheme.typography.titleLarge, color = SiloText)
                            Text(
                                baseUrl.removePrefix("https://").removePrefix("http://").trimEnd('/'),
                                style = MaterialTheme.typography.labelSmall,
                                color = SiloDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SiloBg)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SiloBlueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                account.username.take(1).uppercase().ifBlank { "A" },
                                color = Color(0xFFD6E0FF),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                account.username.ifBlank { "Administrateur" },
                                style = MaterialTheme.typography.titleSmall,
                                color = SiloText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = buildString {
                                append("Administrateur")
                                if (profile != null && profile.name.isNotBlank()) append(" · ${profile.name}")
                            }
                            Text(sub, style = MaterialTheme.typography.labelSmall, color = SiloMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    DrawerSectionLabel("Pilotage")
                    monitorEntries.forEach { entry ->
                        DrawerNavItem(
                            entry = entry,
                            selected = currentRoute == entry.route,
                            onClick = { openDrawerTarget(entry) },
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    DrawerSectionLabel("Gestion")
                    manageEntries.forEach { entry ->
                        val selected = currentRoute == entry.route || (entry.route == "users" && currentRoute == "users/{userId}")
                        DrawerNavItem(
                            entry = entry,
                            selected = selected,
                            onClick = { openDrawerTarget(entry) },
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    DrawerSectionLabel("Console Silo complète")
                    Text(
                        "Toutes les pages avancées du dashboard, connectées automatiquement.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SiloDim,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    consoleLinks.forEach { link ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { openConsoleTarget(link.title, link.path) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Web, contentDescription = null, tint = SiloTeal, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(link.title, style = MaterialTheme.typography.bodySmall, color = SiloMuted, modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = SiloBorder.copy(alpha = 0.7f))
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onLogout)
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, tint = SiloRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Se déconnecter", color = SiloRed, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Silo Admin v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SiloDim,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = "dashboard",
        ) {
            composable("dashboard") {
                DashboardScreen(
                    repository = repository,
                    baseUrl = baseUrl,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                    onOpenUsers = { openDrawerTarget(DrawerEntry("users", "Utilisateurs", Icons.Rounded.People)) },
                    onOpenLibraries = { openDrawerTarget(DrawerEntry("libraries", "Bibliothèques", Icons.Rounded.LibraryBooks)) },
                    onOpenSessions = { openDrawerTarget(DrawerEntry("sessions", "Sessions & appareils", Icons.Rounded.LiveTv)) },
                    onOpenRequests = { openDrawerTarget(DrawerEntry("requests", "Demandes", Icons.Rounded.Send)) },
                    onOpenIssues = { openDrawerTarget(DrawerEntry("issues", "Signalements", Icons.Rounded.Flag)) },
                    onOpenTasks = { openDrawerTarget(DrawerEntry("tasks", "Tâches", Icons.Rounded.Schedule)) },
                    onOpenLogs = { openDrawerTarget(DrawerEntry("logs", "Journaux", Icons.Rounded.Article)) },
                    onOpenBackups = { openDrawerTarget(DrawerEntry("backups", "Sauvegardes", Icons.Rounded.Backup)) },
                    onOpenApiKeys = { openDrawerTarget(DrawerEntry("api-keys", "Clés API", Icons.Rounded.Key)) },
                )
            }
            composable("users") {
                UsersScreen(
                    repository = repository,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                    onOpenUser = { userId -> navController.navigate("users/$userId") },
                )
            }
            composable(
                route = "users/{userId}",
                arguments = listOf(navArgument("userId") { type = NavType.StringType }),
            ) { entry ->
                val userId = entry.arguments?.getString("userId").orEmpty()
                UserDetailScreen(
                    repository = repository,
                    userId = userId,
                    baseUrl = baseUrl,
                    onBack = { navController.popBackStack() },
                    onOpenConsole = onOpenConsole,
                    onDeleted = { navController.popBackStack() },
                )
            }
            composable("libraries") {
                LibrariesScreen(
                    repository = repository,
                    baseUrl = baseUrl,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("requests") {
                RequestsScreen(
                    repository = repository,
                    baseUrl = baseUrl,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("issues") {
                IssuesScreen(
                    repository = repository,
                    baseUrl = baseUrl,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("tasks") {
                TasksScreen(
                    repository = repository,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("backups") {
                BackupsScreen(
                    repository = repository,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("logs") {
                LogsScreen(
                    repository = repository,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("sessions") {
                SessionsScreen(
                    repository = repository,
                    baseUrl = baseUrl,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("api-keys") {
                ApiKeysScreen(
                    repository = repository,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
            composable("settings") {
                SettingsScreen(
                    repository = repository,
                    onMenu = openMenu,
                    onOpenConsole = onOpenConsole,
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = SiloDim,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun DrawerNavItem(
    entry: DrawerEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SiloBlueSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            entry.icon,
            contentDescription = null,
            tint = if (selected) Color(0xFFBFD0FF) else SiloMuted,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            entry.label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) Color(0xFFE3EAFF) else SiloText,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}
