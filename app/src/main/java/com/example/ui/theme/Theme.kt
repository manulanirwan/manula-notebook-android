package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.repository.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoPrimaryDark,
    onPrimaryContainer = IndigoPrimaryLight,
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = CyanAccentDark,
    onSecondaryContainer = CyanAccentLight,
    tertiary = VioletSecondary,
    onTertiary = Color.White,
    tertiaryContainer = VioletSecondaryDark,
    onTertiaryContainer = VioletSecondaryLight,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceTint = IndigoPrimary,
    outline = DarkBorder,
    outlineVariant = DarkBorderSubtle,
    error = StatusFailed,
    onError = Color.White,
    errorContainer = StatusFailedContainerDark,
    onErrorContainer = StatusFailedContainerLight
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimaryVariant,
    onPrimary = Color.White,
    primaryContainer = IndigoPrimaryLight,
    onPrimaryContainer = IndigoPrimaryDark,
    secondary = CyanAccentVariant,
    onSecondary = Color.White,
    secondaryContainer = CyanAccentLight,
    onSecondaryContainer = CyanAccentDark,
    tertiary = VioletSecondary,
    onTertiary = Color.White,
    tertiaryContainer = VioletSecondaryLight,
    onTertiaryContainer = VioletSecondaryDark,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceTint = IndigoPrimaryVariant,
    outline = LightBorder,
    outlineVariant = LightBorderSubtle,
    error = StatusFailed,
    onError = Color.White,
    errorContainer = StatusFailedContainerLight,
    onErrorContainer = StatusFailedContainerDark
)

@Composable
fun ManulaNotebookTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Backward compatibility alias
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    ManulaNotebookTheme(
        themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        content = content
    )
}
