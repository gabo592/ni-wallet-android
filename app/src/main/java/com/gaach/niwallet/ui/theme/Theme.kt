package com.gaach.niwallet.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = GreenLight, onPrimary = Color.White,
    primaryContainer = Color(0xFFB2F5BF), onPrimaryContainer = Color(0xFF002109),
    secondary = Color(0xFF506353),
    background = CanvasLight, onBackground = Color(0xFF18201A),
    surface = CanvasLight, onSurface = Color(0xFF18201A),
    surfaceVariant = Color(0xFFDDE5DB), onSurfaceVariant = Color(0xFF414941)
)

private val DarkColors = darkColorScheme(
    primary = GreenDark, onPrimary = Color(0xFF003914),
    primaryContainer = Color(0xFF005322), onPrimaryContainer = Color(0xFFB2F5BF),
    secondary = Color(0xFFB7CCB8),
    background = CanvasDark, onBackground = Color(0xFFE0E6DD),
    surface = CanvasDark, onSurface = Color(0xFFE0E6DD),
    surfaceVariant = Color(0xFF414941), onSurfaceVariant = Color(0xFFC1C9BE)
)

@Composable
fun NiwalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
