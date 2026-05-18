package com.example.voiceenglish.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = BabbelOrangeLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF5C2E12),
    onPrimaryContainer = BabbelPrimaryContainer,
    secondary = Color(0xFFB0B0B0),
    onSecondary = NightBackground,
    secondaryContainer = NightSurfaceVariant,
    onSecondaryContainer = Color(0xFFE0E0E0),
    tertiary = BabbelSuccess,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF1B5E20),
    onTertiaryContainer = BabbelSuccessContainer,
    background = NightBackground,
    onBackground = Color(0xFFF5F5F5),
    surface = NightSurface,
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = Color(0xFFBDBDBD),
    surfaceContainerHigh = NightSurfaceVariant,
    outline = Color(0xFF424242),
    error = Color(0xFFFF8A80),
)

private val LightColorScheme = lightColorScheme(
    primary = BabbelOrange,
    onPrimary = Color.White,
    primaryContainer = BabbelPrimaryContainer,
    onPrimaryContainer = BabbelOnPrimaryContainer,
    secondary = BabbelOnSurfaceMuted,
    onSecondary = Color.White,
    secondaryContainer = BabbelSurfaceMuted,
    onSecondaryContainer = BabbelOnSurface,
    tertiary = GameAccentPurple,
    onTertiary = Color.White,
    tertiaryContainer = GameLavenderTint,
    onTertiaryContainer = Color(0xFF4527A0),
    background = BabbelBackground,
    onBackground = BabbelOnSurface,
    surface = BabbelSurfaceElevated,
    onSurface = BabbelOnSurface,
    surfaceVariant = BabbelSurfaceMuted,
    onSurfaceVariant = BabbelOnSurfaceMuted,
    surfaceContainerHigh = BabbelSurfaceElevated,
    surfaceContainerLow = BabbelSurfaceMuted,
    outline = BabbelBorder,
    outlineVariant = BabbelDivider,
    error = Color(0xFFD32F2F),
)

@Composable
fun VoiceEnglishTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = VoiceEnglishShapes,
        content = content,
    )
}
