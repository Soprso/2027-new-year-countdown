package com.shadowstudiolabs.newyear2027.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * WCAG relative luminance / contrast helpers used to decide whether a subtle
 * scrim is needed behind the user's message. Kept pure so it is unit testable.
 */
object TextContrast {

    fun relativeLuminance(argb: Int): Double {
        val red = ((argb shr 16) and 0xFF) / 255.0
        val green = ((argb shr 8) and 0xFF) / 255.0
        val blue = (argb and 0xFF) / 255.0
        return 0.2126 * linearize(red) + 0.7152 * linearize(green) + 0.0722 * linearize(blue)
    }

    fun contrastRatio(luminanceA: Double, luminanceB: Double): Double {
        val lighter = max(luminanceA, luminanceB)
        val darker = min(luminanceA, luminanceB)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun contrastRatio(argbA: Int, argbB: Int): Double =
        contrastRatio(relativeLuminance(argbA), relativeLuminance(argbB))

    fun needsScrim(textArgb: Int, backgroundLuminance: Double, minimumRatio: Double = 3.0): Boolean =
        contrastRatio(relativeLuminance(textArgb), backgroundLuminance) < minimumRatio

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92
        else ((channel + 0.055) / 1.055).pow(2.4)
}
