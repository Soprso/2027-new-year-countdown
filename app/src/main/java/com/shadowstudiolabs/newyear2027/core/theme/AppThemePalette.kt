package com.shadowstudiolabs.newyear2027.core.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.domain.AppTheme

/**
 * Colour, border and brush tokens for one of the four visual identities.
 * Components read this through [LocalAppThemePalette] so changing the theme
 * recomposes the whole UI without restarting the app.
 */
data class AppThemePalette(
    val theme: AppTheme,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val displayFont: FontFamily,
    val accent: Color,
    val accentStrong: Color,
    val accentSoft: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDim: Color,
    val headingBrush: Brush,
    val digitBrush: Brush,
    val buttonBrush: Brush,
    val buttonBorderBrush: Brush,
    val buttonContent: Color,
    val buttonBorderWidth: Dp,
    val cardBrush: Brush,
    val cardBorderBrush: Brush,
    val cardBorderWidth: Dp,
    val cardShine: Color,
    val countdownShineColor: Color,
    val countdownShineIntensity: Float,
    val navSurface: Color,
    val backgroundScrim: Brush,
    val fallbackGradient: Brush,
    val snowPrimary: Color,
    val snowAccent: Color,
    val shadowColor: Color
)

private val RoyalDisplayFont = FontFamily(
    Font(R.font.cinzel_semibold, FontWeight.SemiBold)
)

private val ChristmasDisplayFont = FontFamily(
    Font(R.font.playfair_semibold, FontWeight.Medium)
)

private val BlossomDisplayFont = FontFamily(
    Font(R.font.baloo2_bold, FontWeight.Bold)
)

private fun gradient(
    first: Color,
    second: Color,
    third: Color? = null,
    fourth: Color? = null
) = Brush.linearGradient(listOfNotNull(first, second, third, fourth))

private fun vertical(
    first: Color,
    second: Color,
    third: Color? = null
) = Brush.verticalGradient(listOfNotNull(first, second, third))

private val ChristmasStripes = Brush.linearGradient(
    0.00f to Color(0xFF2E7D55),
    0.18f to Color(0xFF2E7D55),
    0.18f to Color(0xFFB3262E),
    0.36f to Color(0xFFB3262E),
    0.36f to Color(0xFFE4EBF2),
    0.50f to Color(0xFFE4EBF2),
    0.50f to Color(0xFFE9C77B),
    0.64f to Color(0xFFE9C77B),
    0.64f to Color(0xFFB3262E),
    0.82f to Color(0xFFB3262E),
    0.82f to Color(0xFF2E7D55),
    1.00f to Color(0xFF2E7D55)
)

val RoyalChocolatePalette = AppThemePalette(
    theme = AppTheme.ROYAL_CHOCOLATE,
    nameRes = R.string.theme_royal_chocolate,
    descriptionRes = R.string.theme_royal_chocolate_desc,
    displayFont = RoyalDisplayFont,
    accent = Color(0xFFE9C77B),
    accentStrong = Color(0xFFB8862F),
    accentSoft = Color(0xFFF6E7C6),
    accentSecondary = Color(0xFFC98957),
    textPrimary = Color(0xFFFFF4E2),
    textSecondary = Color(0xFFE9D3AE),
    textDim = Color(0xFFC9A97E),
    headingBrush = gradient(
        Color(0xFFFFF3D0),
        Color(0xFFE9C77B),
        Color(0xFFC08A34)
    ),
    digitBrush = gradient(
        Color(0xFFFFF6DB),
        Color(0xFFE9C77B),
        Color(0xFFB67A28)
    ),
    buttonBrush = vertical(
        Color(0xFF5A2E1B),
        Color(0xFF35170C),
        Color(0xFF1F0D06)
    ),
    buttonBorderBrush = gradient(
        Color(0xFFF7E4B4),
        Color(0xFFE9C77B),
        Color(0xFFA97121),
        Color(0xFFE9C77B)
    ),
    buttonContent = Color(0xFFF8E4B8),
    buttonBorderWidth = 2.dp,
    cardBrush = vertical(
        Color(0xE62E160D),
        Color(0xE61B0B06)
    ),
    cardBorderBrush = gradient(
        Color(0xFFF6E7C6),
        Color(0xFFE9C77B),
        Color(0xFFB8862F),
        Color(0xFFF6E7C6)
    ),
    cardBorderWidth = 1.8.dp,
    cardShine = Color(0xFFF6E7C6).copy(alpha = 0.10f),
    countdownShineColor = Color(0xFFFFE7AE),
    countdownShineIntensity = 0.30f,
    navSurface = Color(0xF226120A),
    backgroundScrim = Brush.verticalGradient(
        listOf(
            Color(0x8C160804),
            Color(0x66160804),
            Color(0xD90A0301)
        )
    ),
    fallbackGradient = vertical(
        Color(0xFF3A1208),
        Color(0xFF120503)
    ),
    snowPrimary = Color(0xFFFFF6E6),
    snowAccent = Color(0xFFE9C77B),
    shadowColor = Color(0xFFE9C77B).copy(alpha = 0.18f)
)

val ChristmasElegancePalette = AppThemePalette(
    theme = AppTheme.CHRISTMAS_ELEGANCE,
    nameRes = R.string.theme_christmas_elegance,
    descriptionRes = R.string.theme_christmas_elegance_desc,
    displayFont = ChristmasDisplayFont,
    accent = Color(0xFFE9C77B),
    accentStrong = Color(0xFFC3CEDC),
    accentSoft = Color(0xFFF2F6FA),
    accentSecondary = Color(0xFFBFC9D6),
    textPrimary = Color(0xFFF5F8FC),
    textSecondary = Color(0xFFC7D3E0),
    textDim = Color(0xFF9FB0C4),
    headingBrush = gradient(
        Color(0xFFFFFFFF),
        Color(0xFFDCE6F2),
        Color(0xFFE9C77B)
    ),
    digitBrush = gradient(
        Color(0xFFFFF6DA),
        Color(0xFFE9C77B),
        Color(0xFFCFA95F)
    ),
    buttonBrush = vertical(
        Color(0xFFF7FAFD),
        Color(0xFFCBD5E1),
        Color(0xFF96A3B3)
    ),
    buttonBorderBrush = ChristmasStripes,
    buttonContent = Color(0xFF142033),
    buttonBorderWidth = 1.5.dp,
    cardBrush = vertical(
        Color(0xE61A2740),
        Color(0xE60C1524)
    ),
    cardBorderBrush = ChristmasStripes,
    cardBorderWidth = 1.4.dp,
    cardShine = Color(0xFFE9C77B).copy(alpha = 0.10f),
    countdownShineColor = Color(0xFFFFE2A0),
    countdownShineIntensity = 0.28f,
    navSurface = Color(0xF20A1222),
    backgroundScrim = Brush.verticalGradient(
        listOf(
            Color(0x66030A18),
            Color(0x33040B1C),
            Color(0xCC03060F)
        )
    ),
    fallbackGradient = vertical(
        Color(0xFF0A1630),
        Color(0xFF030610)
    ),
    snowPrimary = Color(0xFFEAF2FB),
    snowAccent = Color(0xFFE9C77B),
    shadowColor = Color(0xFFDCE6F2).copy(alpha = 0.16f)
)

val WinterFrostPalette = AppThemePalette(
    theme = AppTheme.WINTER_FROST,
    nameRes = R.string.theme_winter_frost,
    descriptionRes = R.string.theme_winter_frost_desc,
    displayFont = Manrope,
    accent = Color(0xFFBFE3FF),
    accentStrong = Color(0xFF8FC7E8),
    accentSoft = Color(0xFFF2FAFF),
    accentSecondary = Color(0xFFDDEBFA),
    textPrimary = Color(0xFFF7FCFF),
    textSecondary = Color(0xFFD7E9F6),
    textDim = Color(0xFFB4CFE2),
    headingBrush = gradient(
        Color(0xFFFFFFFF),
        Color(0xFFEAF6FF),
        Color(0xFFA9D6F2)
    ),
    digitBrush = gradient(
        Color(0xFFFFFFFF),
        Color(0xFFD7EEFF),
        Color(0xFF8FC7E8)
    ),
    buttonBrush = vertical(
        Color(0xFFE8F6FF),
        Color(0xFFC3E2F6),
        Color(0xFF9DC9E4)
    ),
    buttonBorderBrush = gradient(
        Color(0xFFFFFFFF),
        Color(0xFFCFE8F8),
        Color(0xFF8FC7E8),
        Color(0xFFFFFFFF)
    ),
    buttonContent = Color(0xFF0B2A3D),
    buttonBorderWidth = 1.2.dp,
    cardBrush = vertical(
        Color(0xE61D3A52),
        Color(0xE60D2233)
    ),
    cardBorderBrush = gradient(
        Color(0xFFFFFFFF),
        Color(0xFFBFE3FF),
        Color(0xFF7FB6D9),
        Color(0xFFFFFFFF)
    ),
    cardBorderWidth = 1.1.dp,
    cardShine = Color(0xFFFFFFFF).copy(alpha = 0.12f),
    countdownShineColor = Color(0xFFFFF0C9),
    countdownShineIntensity = 0.26f,
    navSurface = Color(0xF20C1E2D),
    backgroundScrim = Brush.verticalGradient(
        listOf(
            Color(0x73081526),
            Color(0x4D0B1B2E),
            Color(0xD107111E)
        )
    ),
    fallbackGradient = vertical(
        Color(0xFF183246),
        Color(0xFF071019)
    ),
    snowPrimary = Color(0xFFFFFFFF),
    snowAccent = Color(0xFFBFE3FF),
    shadowColor = Color(0xFFBFE3FF).copy(alpha = 0.20f)
)

val PinkBlossomPalette = AppThemePalette(
    theme = AppTheme.PINK_BLOSSOM,
    nameRes = R.string.theme_pink_blossom,
    descriptionRes = R.string.theme_pink_blossom_desc,
    displayFont = BlossomDisplayFont,
    accent = Color(0xFFE8B98A),
    accentStrong = Color(0xFFD98A8A),
    accentSoft = Color(0xFFFFE3EF),
    accentSecondary = Color(0xFFFFB6D9),
    textPrimary = Color(0xFFFFF4FA),
    textSecondary = Color(0xFFFFD9E8),
    textDim = Color(0xFFEDB8CC),
    headingBrush = gradient(
        Color(0xFFFFF8FC),
        Color(0xFFFFC6DD),
        Color(0xFFE8B98A)
    ),
    digitBrush = gradient(
        Color(0xFFFFF4FA),
        Color(0xFFFFB6D9),
        Color(0xFFE8B98A)
    ),
    buttonBrush = vertical(
        Color(0xFFFFEAF3),
        Color(0xFFF7C6D9),
        Color(0xFFE8B98A)
    ),
    buttonBorderBrush = gradient(
        Color(0xFFFFE8F0),
        Color(0xFFE8B98A),
        Color(0xFFC97B9B),
        Color(0xFFFFE8F0)
    ),
    buttonContent = Color(0xFF5B2038),
    buttonBorderWidth = 1.4.dp,
    cardBrush = vertical(
        Color(0xE63D1932),
        Color(0xE6250C1F)
    ),
    cardBorderBrush = gradient(
        Color(0xFFFFD9E8),
        Color(0xFFE8B98A),
        Color(0xFFC97B9B),
        Color(0xFFFFD9E8)
    ),
    cardBorderWidth = 1.4.dp,
    cardShine = Color(0xFFFFD9E8).copy(alpha = 0.10f),
    countdownShineColor = Color(0xFFFFD9A0),
    countdownShineIntensity = 0.28f,
    navSurface = Color(0xF2361328),
    backgroundScrim = Brush.verticalGradient(
        listOf(
            Color(0x661A0611),
            Color(0x4D220716),
            Color(0xCC120310)
        )
    ),
    fallbackGradient = vertical(
        Color(0xFF3B1128),
        Color(0xFF12030F)
    ),
    snowPrimary = Color(0xFFFFF4FA),
    snowAccent = Color(0xFFE8B98A),
    shadowColor = Color(0xFFFFB6D9).copy(alpha = 0.20f)
)

object AppThemePalettes {
    fun of(theme: AppTheme): AppThemePalette = when (theme) {
        AppTheme.ROYAL_CHOCOLATE -> RoyalChocolatePalette
        AppTheme.CHRISTMAS_ELEGANCE -> ChristmasElegancePalette
        AppTheme.WINTER_FROST -> WinterFrostPalette
        AppTheme.PINK_BLOSSOM -> PinkBlossomPalette
    }
}

val LocalAppThemePalette = staticCompositionLocalOf { RoyalChocolatePalette }
