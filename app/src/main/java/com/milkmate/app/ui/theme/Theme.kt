package com.milkmate.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, DARK, LIGHT }

private val DarkColors = darkColorScheme(
    primary = AccentIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF26305B),
    onPrimaryContainer = Color(0xFFDDE3FF),
    secondary = AccentTeal,
    onSecondary = Color(0xFF04231F),
    secondaryContainer = Color(0xFF173F3A),
    onSecondaryContainer = Color(0xFFC3F1E9),
    tertiary = AccentViolet,
    onTertiary = Color.White,
    background = Background,
    onBackground = PrimaryText,
    surface = PrimarySurface,
    onSurface = PrimaryText,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = SecondaryText,
    surfaceContainer = ElevatedSurface,
    surfaceContainerHigh = Color(0xFF212B3B),
    outline = OutlineDark,
    outlineVariant = Color(0xFF2E3A50),
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFF5A1B1B),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColors = lightColorScheme(
    primary = AccentIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE3FF),
    onPrimaryContainer = Color(0xFF111A44),
    secondary = AccentTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC3F1E9),
    onSecondaryContainer = Color(0xFF04231F),
    tertiary = AccentViolet,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightPrimarySurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightElevatedSurface,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainer = LightElevatedSurface,
    surfaceContainerHigh = Color(0xFFE3E9F3),
    outline = OutlineLight,
    outlineVariant = Color(0xFFCBD5E1),
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

@Composable
fun MilkMateTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MilkMateTypography,
        shapes = MilkMateShapes,
        content = content
    )
}
