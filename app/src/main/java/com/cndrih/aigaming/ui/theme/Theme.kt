package com.cndrih.aigaming.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val DarkColors = darkColorScheme(
    primary = GreenPrimary,
    onPrimary = Color(0xFF003B18),
    primaryContainer = Color(0xFF064D27),
    onPrimaryContainer = TextDark,
    secondary = GreenPrimary,
    onSecondary = Color(0xFF003B18),
    background = Ink,
    onBackground = TextDark,
    surface = SurfaceDark,
    onSurface = TextDark,
    surfaceVariant = SurfaceDarkSecondary,
    onSurfaceVariant = SecondaryTextDark,
    outline = DividerDark,
    outlineVariant = DividerDark,
    error = ErrorDark,
    onError = Color(0xFF37000B)
)

private val LightColors = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color(0xFF003B18),
    primaryContainer = Color(0xFFD0F8D8),
    onPrimaryContainer = Color(0xFF00210C),
    secondary = GreenPrimary,
    onSecondary = Color(0xFF003B18),
    background = SurfaceLight,
    onBackground = TextLight,
    surface = Color(0xFFFFFFFF),
    onSurface = TextLight,
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = SecondaryTextLight,
    outline = DividerLight,
    outlineVariant = DividerLight,
    error = ErrorLight,
    onError = Color.White
)

private val AIGamingShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AIGamingTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AIGamingShapes,
        content = content
    )
}
