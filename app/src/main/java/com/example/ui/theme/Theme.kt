package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = HohoBlueDark,
    onPrimary = HohoDarkBackground,
    background = HohoDarkBackground,
    onBackground = HohoDarkText,
    surface = HohoDarkSurface,
    onSurface = HohoDarkText,
    surfaceVariant = HohoDarkSurface,
    onSurfaceVariant = HohoDarkMuted,
    outline = HohoDarkOutline,
    error = HohoError,
)

private val LightColorScheme = lightColorScheme(
    primary = HohoBlue,
    onPrimary = HohoLightSurface,
    background = HohoLightBackground,
    onBackground = HohoLightText,
    surface = HohoLightSurface,
    onSurface = HohoLightText,
    surfaceVariant = HohoLightBackground,
    onSurfaceVariant = HohoLightMuted,
    outline = HohoLightOutline,
    error = HohoError,
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
