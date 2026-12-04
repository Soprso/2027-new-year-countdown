package com.shadowstudiolabs.newyear2027.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * A soft metallic band swept from the top-left to the bottom-right. It is used
 * on cards and primary buttons to give each theme its premium finish without
 * needing extra image assets.
 */
@Composable
fun DiagonalShine(
    color: Color,
    modifier: Modifier = Modifier,
    bandCenter: Float = 0.5f,
    bandWidth: Float = 0.12f
) {
    Canvas(modifier) {
        val start = (bandCenter - bandWidth).coerceIn(0f, 1f)
        val end = (bandCenter + bandWidth).coerceIn(0f, 1f)
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    start to Color.Transparent,
                    bandCenter to color,
                    end to Color.Transparent,
                    1f to Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
    }
}
