package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberpunkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MatteBlack,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = ElectricCyan,
    secondary = NeonCrimson,
    onSecondary = PureWhite,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = NeonCrimson,
    tertiary = ToxicLime,
    onTertiary = MatteBlack,
    background = MatteBlack,
    onBackground = PureWhite,
    surface = ObsidianSurface,
    onSurface = PureWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = MutedSlate,
    outline = SubtleDivider,
    error = NeonCrimson,
    onError = PureWhite
)

private val CyberpunkShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun RTProPanelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberpunkColorScheme,
        typography = Typography,
        shapes = CyberpunkShapes,
        content = content
    )
}
