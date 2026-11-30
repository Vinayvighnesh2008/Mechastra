package com.mechastra.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SafetyOrange,
    onPrimary = Color.White,
    primaryContainer = IndustrialSlate,
    onPrimaryContainer = Color.White,
    secondary = SafetyOrangeLight,
    onSecondary = Color.White,
    background = IndustrialNavy,
    surface = IndustrialCardBg,
    onBackground = Color.White,
    onSurface = Color.White,
    surfaceVariant = IndustrialSlate,
    onSurfaceVariant = Color.White.copy(alpha = 0.8f)
)

private val LightColorScheme = lightColorScheme(
    primary = IndustrialNavy,
    onPrimary = Color.White,
    primaryContainer = IndustrialSlate,
    onPrimaryContainer = Color.White,
    secondary = SafetyOrange,
    onSecondary = Color.White,
    tertiary = SafetyOrangeLight,
    background = IndustrialBg,
    surface = IndustrialSurface,
    onBackground = IndustrialTextPrimary,
    onSurface = IndustrialTextPrimary,
    surfaceVariant = Color(0xFFECEFF4),
    onSurfaceVariant = IndustrialTextSecondary
)

@Composable
fun MECHASTRATheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Use crisp high-contrast LightColorScheme for all industrial surfaces
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

