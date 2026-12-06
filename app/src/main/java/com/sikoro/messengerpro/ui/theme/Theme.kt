package com.sikoro.messengerpro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = Teal,
    onPrimary = Midnight,
    primaryContainer = Color(0xFF0F3D3A),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Emerald,
    onSecondary = Midnight,
    secondaryContainer = Color(0xFF123B32),
    onSecondaryContainer = Color(0xFFB8F5DE),
    tertiary = Color(0xFF7DD3FC),
    onTertiary = Midnight,
    background = Midnight,
    onBackground = Color(0xFFF1F5F9),
    surface = DeepOcean,
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = OceanRaised,
    onSurfaceVariant = Color(0xFFAFC0D0),
    outline = OutlineDark,
    outlineVariant = Color(0xFF223D58),
    error = ErrorRed,
    onError = Midnight,
    errorContainer = Color(0xFF4C1D1D),
    onErrorContainer = Color(0xFFFECACA),
)

private val LightScheme = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF047857),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFF0369A1),
    onTertiary = Color.White,
    background = Cloud,
    onBackground = Slate,
    surface = Color.White,
    onSurface = Slate,
    surfaceVariant = Color(0xFFE6EEF5),
    onSurfaceVariant = Color(0xFF526579),
    outline = Color(0xFF9FB3C8),
    outlineVariant = Color(0xFFD5E2EE),
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

@Composable
fun MessengerProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = MessengerTypography,
        content = content,
    )
}
