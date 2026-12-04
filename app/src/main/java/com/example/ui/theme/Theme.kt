package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PulseDeckDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = Color(0xFF0A3342),
    onPrimaryContainer = NeonCyan,
    secondary = HyperPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2D174A),
    onSecondaryContainer = Color(0xFFE9D5FF),
    tertiary = EmeraldReady,
    onTertiary = ObsidianBlack,
    tertiaryContainer = Color(0xFF0B3B2B),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonElevated,
    surfaceContainerHigh = CarbonContainer,
    surfaceContainerHighest = Color(0xFF282D44),
    outline = CarbonOutline,
    outlineVariant = Color(0xFF1F2438),
    error = CrimsonAlert,
    onError = Color.White
)

val PulseDeckShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PulseDeckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PulseDeckDarkColorScheme,
        typography = PulseDeckTypography,
        shapes = PulseDeckShapes,
        content = content
    )
}
