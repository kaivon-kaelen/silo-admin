package org.siloserver.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val SiloBg = Color(0xFF05070D)
val SiloBgElevated = Color(0xFF080C16)
val SiloSurface = Color(0xFF0E1421)
val SiloSurfaceHigh = Color(0xFF151D2E)
val SiloBorder = Color(0xFF222D45)
val SiloBlue = Color(0xFF4B76FF)
val SiloBlueDeep = Color(0xFF1F45E8)
val SiloBlueSoft = Color(0xFF172B63)
val SiloTeal = Color(0xFF3ED6C4)
val SiloTealSoft = Color(0xFF103B3A)
val SiloAmber = Color(0xFFFFB454)
val SiloAmberSoft = Color(0xFF3C2B12)
val SiloRed = Color(0xFFFF6078)
val SiloRedSoft = Color(0xFF3D1822)
val SiloGreen = Color(0xFF4ADE80)
val SiloGreenSoft = Color(0xFF123524)
val SiloText = Color(0xFFF4F6FB)
val SiloMuted = Color(0xFF95A2BE)
val SiloDim = Color(0xFF6A7794)

private val SiloColors = darkColorScheme(
    primary = SiloBlue,
    onPrimary = Color.White,
    primaryContainer = SiloBlueSoft,
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = SiloTeal,
    onSecondary = Color(0xFF04211E),
    secondaryContainer = SiloTealSoft,
    onSecondaryContainer = Color(0xFFC6FFF6),
    tertiary = SiloAmber,
    onTertiary = Color(0xFF2A1A00),
    tertiaryContainer = SiloAmberSoft,
    onTertiaryContainer = Color(0xFFFFE2B8),
    background = SiloBg,
    onBackground = SiloText,
    surface = SiloSurface,
    onSurface = SiloText,
    surfaceVariant = SiloSurfaceHigh,
    onSurfaceVariant = SiloMuted,
    surfaceContainer = SiloSurface,
    surfaceContainerHigh = SiloSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1B2438),
    surfaceContainerLow = SiloBgElevated,
    outline = SiloBorder,
    outlineVariant = Color(0xFF1B2438),
    error = SiloRed,
    onError = Color(0xFF2D0710),
    errorContainer = SiloRedSoft,
    onErrorContainer = Color(0xFFFFD9DF),
    scrim = Color.Black,
)

private val SiloShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

private val SiloTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 33.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.2.sp),
)

@Composable
fun SiloAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SiloColors,
        typography = SiloTypography,
        shapes = SiloShapes,
        content = content,
    )
}
