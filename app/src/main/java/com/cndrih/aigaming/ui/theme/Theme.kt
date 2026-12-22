package com.cndrih.aigaming.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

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
    val view = LocalView.current
    val activity = view.context.findActivity()
    if (activity != null && !view.isInEditMode) {
        SideEffect {
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            activity.window.statusBarColor = Color.Transparent.toArgb()
            activity.window.navigationBarColor = Color.Transparent.toArgb()
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AIGamingShapes,
        content = content
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
