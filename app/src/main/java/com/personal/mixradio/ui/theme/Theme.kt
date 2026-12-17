package com.personal.mixradio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val MetroBg = Color(0xFF0A0A0D)
val MetroSurface = Color(0xFF16161C)
val MetroSurfaceAlt = Color(0xFF202029)
val MetroCyan = Color(0xFF00B4D8)
val MetroMagenta = Color(0xFFE91E63)
val MetroLime = Color(0xFF76FF03)
val MetroAmber = Color(0xFFFFB300)
val MetroViolet = Color(0xFF7C4DFF)
val MetroText = Color(0xFFF5F5F7)
val MetroMuted = Color(0xFF9EA0AE)

private val DarkPalette = darkColorScheme(
    primary = MetroCyan,
    onPrimary = Color(0xFF00141A),
    secondary = MetroMagenta,
    onSecondary = Color.White,
    tertiary = MetroLime,
    background = MetroBg,
    onBackground = MetroText,
    surface = MetroSurface,
    onSurface = MetroText,
    surfaceVariant = MetroSurfaceAlt,
    onSurfaceVariant = MetroMuted
)

private val MetroTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun MixRadioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        typography = MetroTypography,
        content = content
    )
}
