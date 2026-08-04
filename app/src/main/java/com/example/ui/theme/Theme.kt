package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = HohoBlueDark,
    onPrimary = HohoDarkBackground,
    primaryContainer = HohoDarkBlueContainer,
    onPrimaryContainer = Color(0xFFDBEAFE),
    background = HohoDarkBackground,
    onBackground = HohoDarkText,
    surface = HohoDarkSurface,
    onSurface = HohoDarkText,
    surfaceVariant = HohoDarkSurface,
    onSurfaceVariant = HohoDarkMuted,
    inverseSurface = HohoLightSurface,
    inverseOnSurface = HohoLightText,
    outline = HohoDarkOutline,
    error = HohoError,
    secondary = HohoAccentBlue,
    onSecondary = HohoDarkBackground,
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFD8B4FE),
    onTertiary = Color(0xFF3B0764),
    tertiaryContainer = Color(0xFF581C87),
    onTertiaryContainer = Color(0xFFF3E8FF),
)

private val LightColorScheme = lightColorScheme(
    primary = HohoBlue,
    onPrimary = HohoLightSurface,
    primaryContainer = HohoLightBlueContainer,
    onPrimaryContainer = HohoLightBlueContainerText,
    background = HohoLightBackground,
    onBackground = HohoLightText,
    surface = HohoLightSurface,
    onSurface = HohoLightText,
    surfaceVariant = HohoLightSurfaceVariant,
    onSurfaceVariant = HohoLightMuted,
    inverseSurface = HohoDarkSurface,
    inverseOnSurface = HohoDarkText,
    outline = HohoLightOutline,
    error = HohoError,
    secondary = HohoAccentBlue,
    onSecondary = HohoLightSurface,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = HohoAccessiblePurple,
    onTertiary = HohoLightSurface,
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF581C87),
)

private val HohoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(12.dp),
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
        shapes = HohoShapes,
        content = content,
    )
}
