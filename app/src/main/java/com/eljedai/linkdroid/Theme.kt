package com.eljedai.linkdroid

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private val CyanDark = Color(0xFF22D3EE)
private val CyanLight = Color(0xFF0E7490)
private val VioletDark = Color(0xFFA78BFA)
private val VioletLight = Color(0xFF6D28D9)
private val DangerDark = Color(0xFFF87171)
private val DangerLight = Color(0xFFB91C1C)
private val SuccessDark = Color(0xFF34D399)
private val SuccessLight = Color(0xFF047857)

private val DarkColors = darkColorScheme(
    primary = CyanDark,
    onPrimary = Color(0xFF001318),
    secondary = VioletDark,
    onSecondary = Color(0xFF160B2E),
    tertiary = SuccessDark,
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121C2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A2740),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = DangerDark,
    outline = Color(0xFF2A3A55),
)

private val LightColors = lightColorScheme(
    primary = CyanLight,
    onPrimary = Color.White,
    secondary = VioletLight,
    onSecondary = Color.White,
    tertiary = SuccessLight,
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF0B1220),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1220),
    surfaceVariant = Color(0xFFE7EDF6),
    onSurfaceVariant = Color(0xFF526079),
    error = DangerLight,
    outline = Color(0xFFB8C4D6),
)

private val AppTypography = Typography(
    headlineMedium = Typography().headlineMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
    ),
    titleLarge = Typography().titleLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = Typography().bodyLarge.copy(fontFamily = FontFamily.SansSerif),
    bodyMedium = Typography().bodyMedium.copy(fontFamily = FontFamily.SansSerif),
    labelLarge = Typography().labelLarge.copy(fontFamily = FontFamily.SansSerif),
)

@Composable
fun LinkDroidTheme(light: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (light) LightColors else DarkColors,
        typography = AppTypography,
        content = content,
    )
}

val Cyan: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

val Violet: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.secondary

val Background: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background

val Surface: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface

val SurfaceRaised: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceVariant

val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onBackground

val TextMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val Danger: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.error

val Success: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.tertiary
