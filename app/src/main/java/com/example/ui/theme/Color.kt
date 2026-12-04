package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianBlack = Color(0xFF0A0A0C)
val PanelSurface = Color(0xFF1A1A1F)
val PanelElevated = Color(0xFF24242D)
val GlassPanel = Color(0xCC1A1A1F)
val GlassStroke = Color(0x33FFFFFF)

val NeonPurple = Color(0xFF9D00FF)
val MagentaPink = Color(0xFFFF3399)
val SoftViolet = Color(0xFFC471FF)
val SoftPink = Color(0xFFFF7EC3)

val TextPrimary = Color(0xFFF6F5FA)
val TextSecondary = Color(0xFF9E9BAE)
val TextMuted = Color(0xFF6B687A)

val ErrorCrimson = Color(0xFFFF4D6D)
val SuccessMint = Color(0xFF2EE6A6)

val MaemiAccentGradient = Brush.linearGradient(
    colors = listOf(NeonPurple, MagentaPink)
)

val MaemiVerticalGradient = Brush.verticalGradient(
    colors = listOf(NeonPurple, MagentaPink)
)

val MaemiGlassBorderGradient = Brush.linearGradient(
    colors = listOf(
        NeonPurple.copy(alpha = 0.55f),
        Color.White.copy(alpha = 0.14f),
        MagentaPink.copy(alpha = 0.45f)
    )
)
