package com.cndrih.aigaming.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = GreenPrimary,
    onPrimary = Color(0xFF003824),
    secondary = Color(0xFF8BD8B5),
    background = Ink,
    surface = SurfaceDark,
    surfaceVariant = Color(0xFF26312B),
    onSurface = Color(0xFFE7F0E9)
)
private val LightColors = lightColorScheme(
    primary = GreenDark,
    onPrimary = Color.White,
    secondary = GreenPrimary,
    background = SurfaceLight,
    surface = Color.White,
    surfaceVariant = Color(0xFFE8F0EA)
)

@Composable
fun AIGamingTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
