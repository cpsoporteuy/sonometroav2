package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SonometroDarkColorScheme = darkColorScheme(
    primary = ZoneIdealGreen,
    onPrimary = OnAccentDark,
    primaryContainer = ZoneIdealContainer,
    onPrimaryContainer = ZoneIdealGreenLight,
    secondary = AvgSkyBlue,
    onSecondary = OnAccentDark,
    secondaryContainer = AvgSkyContainer,
    onSecondaryContainer = AvgSkyBlue,
    tertiary = ZoneLowAmber,
    onTertiary = OnAccentDark,
    tertiaryContainer = ZoneLowContainer,
    onTertiaryContainer = ZoneLowAmberLight,
    error = ZoneHighRed,
    onError = OnAccentDark,
    errorContainer = ZoneHighContainer,
    onErrorContainer = ZoneHighRedLight,
    background = ConsoleBackground,
    onBackground = TextBody,
    surface = ConsoleSurface,
    onSurface = TextBody,
    surfaceVariant = ConsoleSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ConsoleBorder,
    outlineVariant = ConsoleBorderStrong
)

val SonometroShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SonometroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SonometroDarkColorScheme,
        typography = AppTypography,
        shapes = SonometroShapes,
        content = content
    )
}
