package com.shadowstudiolabs.newyear2027.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.domain.AppTheme

private val NewYearShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun NewYearTheme(
    theme: AppTheme = AppTheme.DEFAULT,
    content: @Composable () -> Unit
) {
    val palette = remember(theme) { AppThemePalettes.of(theme) }
    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.buttonContent,
            primaryContainer = palette.accentStrong,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accentSecondary,
            onSecondary = palette.buttonContent,
            secondaryContainer = palette.accentStrong,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.accentSoft,
            onTertiary = palette.buttonContent,
            background = Color(0xFF08050D),
            onBackground = palette.textPrimary,
            surface = Color(0xFF14101F),
            onSurface = palette.textPrimary,
            surfaceVariant = Color(0xFF1B1830),
            onSurfaceVariant = palette.textSecondary,
            surfaceContainer = Color(0xFF191428),
            surfaceContainerHigh = Color(0xFF211A34),
            surfaceContainerHighest = Color(0xFF291F40),
            outline = palette.accentStrong,
            outlineVariant = palette.accent.copy(alpha = 0.28f),
            error = ErrorRed,
            onError = Midnight,
            scrim = Color(0xCC02030E)
        )
    }

    CompositionLocalProvider(LocalAppThemePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = NewYearShapes,
            content = content
        )
    }
}
