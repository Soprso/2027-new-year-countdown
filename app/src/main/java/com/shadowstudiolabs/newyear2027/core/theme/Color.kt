package com.shadowstudiolabs.newyear2027.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// 2027 New Year Countdown - colour system
// Midnight blues and plum, lifted by champagne, gold and rose-pink accents.
// ---------------------------------------------------------------------------

val Midnight = Color(0xFF05061A)
val MidnightDeep = Color(0xFF0A0A26)
val Indigo = Color(0xFF141033)
val Plum = Color(0xFF2A1146)
val Wine = Color(0xFF3A1039)

val Pearl = Color(0xFFF8F4FF)
val SoftPearl = Color(0xFFE9E3F7)
val MutedLavender = Color(0xFFA79FC7)
val DimLavender = Color(0xFF756E99)

val Gold = Color(0xFFE9C77B)
val GoldDeep = Color(0xFFC9A45A)
val Champagne = Color(0xFFF6E7C6)
val RoseGold = Color(0xFFE8B98A)

val Rose = Color(0xFFF4A7C3)
val PinkGlow = Color(0xFFFF8FC7)
val PinkDeep = Color(0xFFD95F9B)

val GlassWhite = Color(0xFFFFFFFF)
val GlassSurface = Color(0xFF0E1030)
val Outline = Color(0xFF34305C)
val ErrorRed = Color(0xFFFF6B81)

val GoldTextBrush = Brush.linearGradient(
    colors = listOf(Champagne, Gold, RoseGold)
)

val GoldButtonBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFF7E4B4), Gold, Color(0xFFD9AF63))
)

val GlassBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0x1FFFFFFF),
        Color(0x0DFFFFFF),
        Color(0x08FFFFFF)
    )
)

val GlassBorderBrush = Brush.linearGradient(
    colors = listOf(
        Color(0x66F6E7C6),
        Color(0x1AFF8FC7),
        Color(0x33F6E7C6)
    )
)

val CelebrationBrush = Brush.linearGradient(
    colors = listOf(Champagne, Gold, Rose, PinkGlow)
)

val RoseGlowBrush = Brush.radialGradient(
    colors = listOf(Color(0x33FF8FC7), Color(0x0005061A))
)

val GoldGlowBrush = Brush.radialGradient(
    colors = listOf(Color(0x2EE9C77B), Color(0x0005061A))
)
