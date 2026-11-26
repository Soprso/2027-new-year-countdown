package com.shadowstudiolabs.newyear2027.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ColorSurface = Color(0xFF0E1030)
private val ColorSurfaceHigh = Color(0xFF151538)
private val ColorSurfaceHighest = Color(0xFF1B1A44)

private val NewYearColors = darkColorScheme(
    primary = Gold,
    onPrimary = Midnight,
    primaryContainer = GoldDeep,
    onPrimaryContainer = Midnight,
    secondary = PinkGlow,
    onSecondary = Midnight,
    secondaryContainer = Wine,
    onSecondaryContainer = SoftPearl,
    tertiary = RoseGold,
    onTertiary = Midnight,
    background = Midnight,
    onBackground = Pearl,
    surface = MidnightDeep,
    onSurface = Pearl,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = MutedLavender,
    surfaceContainer = ColorSurface,
    surfaceContainerHigh = ColorSurfaceHigh,
    surfaceContainerHighest = ColorSurfaceHighest,
    outline = Outline,
    outlineVariant = Color(0xFF221F42),
    error = ErrorRed,
    onError = Midnight,
    scrim = Color(0xCC02030E)
)

private val NewYearShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun NewYearTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NewYearColors,
        typography = AppTypography,
        shapes = NewYearShapes,
        content = content
    )
}
