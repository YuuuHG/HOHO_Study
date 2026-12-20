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
    surfaceContainerLowest = HohoDarkBackground,
    surfaceContainerLow = HohoDarkSurface,
    surfaceContainer = Color(0xFF202834),
    surfaceContainerHigh = Color(0xFF27303D),
    surfaceContainerHighest = Color(0xFF313B49),
    outlineVariant = Color(0xFF384251),
    error = Color(0xFFFFB4AD),
    onError = Color(0xFF69000B),
    errorContainer = Color(0xFF4C282D),
    onErrorContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFB8CBEB),
    onSecondary = HohoDarkBackground,
    secondaryContainer = Color(0xFF314462),
    onSecondaryContainer = Color(0xFFDFEAFF),
    tertiary = Color(0xFF9AD8C6),
    onTertiary = Color(0xFF00382D),
    tertiaryContainer = Color(0xFF164D40),
    onTertiaryContainer = Color(0xFFBAF5E2),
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
    surfaceContainerLowest = HohoLightSurface,
    surfaceContainerLow = Color(0xFFF0F4FB),
    surfaceContainer = Color(0xFFEAF0FA),
    surfaceContainerHigh = Color(0xFFE4ECF9),
    surfaceContainerHighest = Color(0xFFDDE6F3),
    outlineVariant = Color(0xFFD8E0EC),
    error = Color(0xFFA72E32),
    onError = HohoLightSurface,
    errorContainer = Color(0xFFFFE4E0),
    onErrorContainer = Color(0xFF64151C),
    secondary = Color(0xFF415D88),
    onSecondary = HohoLightSurface,
    secondaryContainer = Color(0xFFE1EBFC),
    onSecondaryContainer = Color(0xFF253E63),
    tertiary = Color(0xFF146553),
    onTertiary = HohoLightSurface,
    tertiaryContainer = Color(0xFFCCF0E5),
    onTertiaryContainer = Color(0xFF05493B),
)

private val HohoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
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
