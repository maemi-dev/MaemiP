package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MaemiDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = TextPrimary,
    primaryContainer = PanelElevated,
    onPrimaryContainer = SoftViolet,
    secondary = MagentaPink,
    onSecondary = TextPrimary,
    secondaryContainer = PanelElevated,
    onSecondaryContainer = SoftPink,
    tertiary = SoftViolet,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = PanelSurface,
    onSurface = TextPrimary,
    surfaceVariant = PanelElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassStroke,
    error = ErrorCrimson,
    onError = TextPrimary
)

private val MaemiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MaemiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MaemiDarkColorScheme,
        typography = MaemiTypography,
        shapes = MaemiShapes,
        content = content
    )
}
