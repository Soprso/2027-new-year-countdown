package com.shadowstudiolabs.newyear2027.domain

import androidx.annotation.FontRes
import androidx.annotation.StringRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.shadowstudiolabs.newyear2027.R

enum class PostcardFont(
    @StringRes val labelRes: Int,
    @FontRes val fontRes: Int
) {
    ELEGANT_SERIF(R.string.font_elegant_serif, R.font.playfair_semibold),
    MODERN_SANS(R.string.font_modern_sans, R.font.manrope_semibold),
    HANDWRITTEN(R.string.font_handwritten, R.font.caveat_bold),
    PLAYFUL(R.string.font_playful, R.font.baloo2_bold),
    CLASSIC(R.string.font_classic, R.font.cinzel_semibold);

    val composeFamily: FontFamily = FontFamily(Font(fontRes))
}

enum class PostcardColor(
    @StringRes val labelRes: Int,
    val argb: Int
) {
    WHITE(R.string.color_white, 0xFFF8F4FF.toInt()),
    BLACK(R.string.color_black, 0xFF14121C.toInt()),
    GOLD(R.string.color_gold, 0xFFE9C77B.toInt()),
    CHAMPAGNE(R.string.color_champagne, 0xFFF6E7C6.toInt()),
    RED(R.string.color_red, 0xFFD93A4A.toInt()),
    PINK(R.string.color_pink, 0xFFFF8FC7.toInt()),
    DEEP_BLUE(R.string.color_deep_blue, 0xFF1B2A6B.toInt()),
    CUSTOM(R.string.color_custom, 0xFFFFFFFF.toInt());

    companion object {
        val presets: List<PostcardColor> = entries.filter { it != CUSTOM }
    }
}

data class PostcardTextStyle(
    val font: PostcardFont,
    val colorArgb: Int
)

fun resolvePostcardColor(color: PostcardColor, customArgb: Int?): Int =
    if (color == PostcardColor.CUSTOM && customArgb != null) customArgb else color.argb
