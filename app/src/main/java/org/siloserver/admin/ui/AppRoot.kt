package org.siloserver.admin.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.siloserver.admin.AppContainer
import org.siloserver.admin.ui.components.BrandMark
import org.siloserver.admin.ui.components.ScreenBackground
import org.siloserver.admin.ui.navigation.AdminNavHost
import org.siloserver.admin.ui.screens.AuthStage
import org.siloserver.admin.ui.screens.AuthViewModel
import org.siloserver.admin.ui.screens.LoginScreen
import org.siloserver.admin.ui.screens.PinScreen
import org.siloserver.admin.ui.screens.WebConsoleScreen
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun AppRoot(container: AppContainer) {
    val authViewModel: AuthViewModel = rememberViewModel {
        AuthViewModel(container.repository, container.store, container.api)
    }
    val state by authViewModel.state.collectAsStateWithLifecycle()
    var consolePath by rememberSaveable { mutableStateOf<String?>(null) }
    var consoleTitle by rememberSaveable { mutableStateOf("Console Silo") }

    LaunchedEffect(state.stage) {
        if (state.stage != AuthStage.SIGNED_IN) {
            consolePath = null
        }
    }

    when (state.stage) {
        AuthStage.LOADING -> BootScreen()
        AuthStage.SIGNED_OUT -> LoginScreen(
            state = state,
            onLogin = { server, username, password -> authViewModel.login(server, username, password) },
            onClearError = { authViewModel.clearError() },
        )
        AuthStage.NEEDS_PIN -> PinScreen(
            state = state,
            onSubmitPin = { pin -> authViewModel.submitPin(pin) },
            onLogout = { authViewModel.logout() },
            onClearError = { authViewModel.clearError() },
        )
        AuthStage.SIGNED_IN -> {
            val account = state.account
            if (account == null) {
                BootScreen()
            } else {
                val path = consolePath
                if (path != null) {
                    WebConsoleScreen(
                        container = container,
                        title = consoleTitle,
                        path = path,
                        onBack = { consolePath = null },
                    )
                } else {
                    AdminNavHost(
                        container = container,
                        account = account,
                        profile = state.profile,
                        onOpenConsole = { targetPath, title ->
                            consoleTitle = title
                            consolePath = targetPath
                        },
                        onLogout = { authViewModel.logout() },
                    )
                }
            }
        }
    }
}

@Composable
private fun BootScreen() {
    ScreenBackground {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BrandMark(size = 68.dp)
                Spacer(Modifier.height(18.dp))
                Text("Silo Admin", style = MaterialTheme.typography.headlineSmall, color = SiloText)
                Spacer(Modifier.height(18.dp))
                CircularProgressIndicator(color = SiloBlue, strokeWidth = 3.dp)
                Spacer(Modifier.height(12.dp))
                Text("Connexion au serveur…", style = MaterialTheme.typography.bodySmall, color = SiloMuted)
            }
        }
    }
}
