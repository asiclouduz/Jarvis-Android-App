package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val JarvisColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = DeepCharcoalBg,
    primaryContainer = UserBubbleBg,
    onPrimaryContainer = TextPrimary,
    secondary = VioletAccent,
    onSecondary = Color.White,
    secondaryContainer = GlassSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = ElectricBlue,
    background = DeepCharcoalBg,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep Jarvis custom futuristic theme
    content: @Composable () -> Unit
) {
    val colorScheme = JarvisColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = DeepCharcoalBg.toArgb()
            window.navigationBarColor = DeepCharcoalBg.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    MyApplicationTheme(content = content)
}
