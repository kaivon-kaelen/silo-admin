package org.siloserver.admin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.siloserver.admin.ui.components.AppTextField
import org.siloserver.admin.ui.components.BrandMark
import org.siloserver.admin.ui.components.GlassCard
import org.siloserver.admin.ui.theme.SiloBg
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloBlueSoft
import org.siloserver.admin.ui.theme.SiloDim
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloRed
import org.siloserver.admin.ui.theme.SiloRedSoft
import org.siloserver.admin.ui.theme.SiloTeal
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun LoginScreen(
    state: AuthUiState,
    onLogin: (server: String, username: String, password: String) -> Unit,
    onClearError: () -> Unit,
) {
    var server by rememberSaveable { mutableStateOf(state.serverUrl) }
    var username by rememberSaveable { mutableStateOf(state.lastUsername) }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    fun submit() {
        if (!state.busy) onLogin(server, username, password)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SiloBg),
    ) {
        // Soft blue glow behind the header.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A46E8).copy(alpha = 0.42f), Color.Transparent),
                        radius = 900f,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(46.dp))
            BrandMark(size = 74.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Silo Admin",
                style = MaterialTheme.typography.displaySmall,
                color = SiloText,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Administrez vos serveurs Silo,\noù que vous soyez.",
                style = MaterialTheme.typography.bodyLarge,
                color = SiloMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Connexion administrateur", style = MaterialTheme.typography.titleMedium, color = SiloText)
                Spacer(Modifier.height(16.dp))
                AppTextField(
                    value = server,
                    onValueChange = {
                        server = it
                        if (state.error != null) onClearError()
                    },
                    label = "Adresse du serveur",
                    placeholder = "http://192.168.1.20:8090",
                    leadingIcon = Icons.Rounded.Dns,
                    enabled = !state.busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        if (state.error != null) onClearError()
                    },
                    label = "Identifiant",
                    placeholder = "admin",
                    leadingIcon = Icons.Rounded.Person,
                    enabled = !state.busy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (state.error != null) onClearError()
                    },
                    label = "Mot de passe",
                    leadingIcon = Icons.Rounded.Lock,
                    enabled = !state.busy,
                    isPassword = !showPassword,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Masquer le mot de passe" else "Afficher le mot de passe",
                                tint = SiloMuted,
                            )
                        }
                    },
                )
                if (!state.error.isNullOrBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SiloRedSoft)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.error,
                            color = Color(0xFFFFC2CC),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { submit() },
                    enabled = !state.busy && server.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SiloBlue,
                        contentColor = Color.White,
                        disabledContainerColor = SiloBlueSoft,
                        disabledContentColor = SiloMuted,
                    ),
                ) {
                    if (state.busy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(10.dp))
                        Text("Connexion…")
                    } else {
                        Text("Se connecter", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FeatureLine("Tableau de bord, statistiques et activité en direct")
                FeatureLine("Utilisateurs, bibliothèques, demandes, sauvegardes et plus")
                FeatureLine("Console Silo complète intégrée pour tous les réglages")
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Connexion via l'API d'administration Silo v2.\nVos identifiants restent sur cet appareil.",
                style = MaterialTheme.typography.bodySmall,
                color = SiloDim,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
        }
    }
}

@Composable
private fun FeatureLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xFF103B3A)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SiloTeal, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = SiloMuted)
    }
}

@Composable
fun PinScreen(
    state: AuthUiState,
    onSubmitPin: (String) -> Unit,
    onLogout: () -> Unit,
    onClearError: () -> Unit,
) {
    var pin by rememberSaveable { mutableStateOf("") }
    val profile = state.pendingProfile

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SiloBg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A46E8).copy(alpha = 0.38f), Color.Transparent),
                        radius = 800f,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(58.dp))
            BrandMark(size = 62.dp)
            Spacer(Modifier.height(20.dp))
            Text("Profil protégé", style = MaterialTheme.typography.headlineMedium, color = SiloText)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Le profil principal « ${profile?.name ?: "Administrateur"} » est verrouillé par un code PIN. Saisissez-le pour ouvrir l'administration.",
                style = MaterialTheme.typography.bodyMedium,
                color = SiloMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                AppTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(12)
                        if (state.error != null) onClearError()
                    },
                    label = "Code PIN",
                    leadingIcon = Icons.Rounded.Lock,
                    enabled = !state.busy,
                    isPassword = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                )
                if (!state.error.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = state.error,
                        color = Color(0xFFFFC2CC),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SiloRedSoft)
                            .padding(12.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { onSubmitPin(pin) },
                    enabled = !state.busy && pin.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SiloBlue, contentColor = Color.White),
                ) {
                    if (state.busy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(10.dp))
                        Text("Vérification…")
                    } else {
                        Text("Déverrouiller", fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onLogout,
                    enabled = !state.busy,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("Utiliser un autre compte", color = SiloMuted)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = state.account?.username?.let { "Connecté en tant que $it" } ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = SiloDim,
            )
        }
    }
}
