package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EsportsDarkColorScheme = darkColorScheme(
    primary = InfernoOrange,
    onPrimary = ObsidianBg,
    primaryContainer = ColorTokens.PrimaryContainer,
    onPrimaryContainer = InfernoGlow,
    secondary = CyberCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = ColorTokens.SecondaryContainer,
    onSecondaryContainer = CyberCyan,
    tertiary = HeroicGold,
    onTertiary = ObsidianBg,
    tertiaryContainer = ColorTokens.TertiaryContainer,
    onTertiaryContainer = HeroicGold,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ColorTokens.SubtleDivider,
    error = ErrorRed,
    onError = ObsidianBg
)

private object ColorTokens {
    val PrimaryContainer = androidx.compose.ui.graphics.Color(0xFF33140A)
    val SecondaryContainer = androidx.compose.ui.graphics.Color(0xFF06252B)
    val TertiaryContainer = androidx.compose.ui.graphics.Color(0xFF2E2204)
    val SubtleDivider = androidx.compose.ui.graphics.Color(0xFF1D2636)
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun FfHeadshotTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EsportsDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
