package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = PulseCoral,
    onPrimary = Color(0xFF190703),
    primaryContainer = PulseCoralContainerDark,
    onPrimaryContainer = Color(0xFFFFCFC4),
    secondary = PulseAmber,
    onSecondary = Color(0xFF231600),
    secondaryContainer = PulseAmberContainerDark,
    onSecondaryContainer = Color(0xFFFFE1B0),
    tertiary = PulseViolet,
    onTertiary = Color(0xFF140D33),
    tertiaryContainer = PulseVioletContainerDark,
    onTertiaryContainer = Color(0xFFE0D9FF),
    background = ObsidianCanvas,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF322F42),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = StatusDanger,
    onError = Color(0xFF290006),
)

private val LightColorScheme = lightColorScheme(
    primary = PulseCoralDeep,
    onPrimary = Color.White,
    primaryContainer = PulseCoralContainerLight,
    onPrimaryContainer = Color(0xFF420D04),
    secondary = PulseAmberDeep,
    onSecondary = Color.White,
    secondaryContainer = PulseAmberContainerLight,
    onSecondaryContainer = Color(0xFF332000),
    tertiary = PulseVioletDeep,
    onTertiary = Color.White,
    tertiaryContainer = PulseVioletContainerLight,
    onTertiaryContainer = Color(0xFF1D105A),
    background = DaylightCanvas,
    onBackground = DaylightTextPrimary,
    surface = DaylightSurface,
    onSurface = DaylightTextPrimary,
    surfaceVariant = DaylightSurfaceHigh,
    onSurfaceVariant = DaylightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = DaylightCanvas,
    surfaceContainer = DaylightSurfaceHigh,
    surfaceContainerHigh = DaylightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFDDD5EA),
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineSubtle,
    error = Color(0xFFC9283B),
    onError = Color.White,
)

val PulsoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

enum class ThemeMode { SYSTEM, DARK, LIGHT }

@Composable
fun PulsoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PulsoShapes,
        content = content,
    )
}
