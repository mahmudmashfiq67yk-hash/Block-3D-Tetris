package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Obsidian Space Surfaces
val ObsidianVoid = Color(0xFF070A14)
val ObsidianBgTop = Color(0xFF0B1124)
val ObsidianBgBottom = Color(0xFF070A15)
val GlassSurface = Color(0x1E94B8FF)
val GlassSurfaceStrong = Color(0x33162244)
val GlassPanel = Color(0xCC0E162B)
val GlassBorder = Color(0x388CB4FF)
val GlassBorderStrong = Color(0x666AE4FF)

// Accent Tokens
val ElectricCyan = Color(0xFF38E8FF)
val ElectricCyanDark = Color(0xFF0B8CA8)
val AmberGold = Color(0xFFFFB838)
val AmberGoldSoft = Color(0x33FFB838)
val CoralMagenta = Color(0xFFFF4D8D)
val VioletGlow = Color(0xFF9E6BFF)
val EmeraldPulse = Color(0xFF2EE59D)

// Text Tokens
val TextPrimary = Color(0xFFF3F6FF)
val TextSecondary = Color(0xFFB3C0E0)
val TextMuted = Color(0xFF7B8BB2)

// Height-layer Y-axis color spectrum (0..11) for clear spatial elevation reading
val LayerColors: List<Color> = listOf(
    Color(0xFF2563EB), // Y=0  Deep Cobalt
    Color(0xFF0891B2), // Y=1  Cerulean
    Color(0xFF06B6D4), // Y=2  Cyan
    Color(0xFF10B981), // Y=3  Emerald
    Color(0xFF34D399), // Y=4  Mint
    Color(0xFF84CC16), // Y=5  Lime
    Color(0xFFEAB308), // Y=6  Yellow
    Color(0xFFF59E0B), // Y=7  Amber
    Color(0xFFF97316), // Y=8  Orange
    Color(0xFFEF4444), // Y=9  Crimson
    Color(0xFFEC4899), // Y=10 Magenta
    Color(0xFFA855F7), // Y=11 Violet
)
