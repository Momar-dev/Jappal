package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val JappaleLightColorScheme = lightColorScheme(
    primary = NavyDark,
    onPrimary = SurfaceWhite,
    primaryContainer = PrimaryBlue,
    onPrimaryContainer = SurfaceWhite,
    secondary = PrimaryBlue,
    onSecondary = SurfaceWhite,
    secondaryContainer = PrimaryBlueLight,
    onSecondaryContainer = NavyDark,
    tertiary = AccentGold,
    onTertiary = NavyDark,
    tertiaryContainer = AccentGoldSoft,
    onTertiaryContainer = AccentGoldDark,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = ErrorRed,
    onError = SurfaceWhite,
    errorContainer = ErrorRedSoft,
    onErrorContainer = ErrorRed
)

@Composable
fun JappaleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JappaleLightColorScheme,
        typography = JappaleTypography,
        shapes = JappaleShapes,
        content = content
    )
}
