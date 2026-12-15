package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GrannyMaxColorScheme = darkColorScheme(
    primary = SaffronPrimary,
    onPrimary = IvoryText,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = SaffronSoft,
    secondary = TealSecondary,
    onSecondary = StudioObsidian,
    secondaryContainer = TealContainer,
    onSecondaryContainer = IvoryText,
    tertiary = TempleGold,
    onTertiary = StudioObsidian,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = IvoryText,
    background = StudioObsidian,
    onBackground = IvoryText,
    surface = StudioSurface,
    onSurface = IvoryText,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceHigh,
    surfaceContainerHigh = StudioSurfaceBright,
    outline = SubtleOutline
)

private val GrannyMaxShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun GrannyMaxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GrannyMaxColorScheme,
        typography = GrannyMaxTypography,
        shapes = GrannyMaxShapes,
        content = content
    )
}
