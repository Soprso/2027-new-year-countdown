package com.shadowstudiolabs.newyear2027.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * A wide, near-vertical beam of warm golden light that drifts down the
 * countdown card like a reflection across polished glass.
 *
 * The beam is built from three soft layers: a broad champagne glow, a warmer
 * metallic body, and a brighter golden core. Each layer uses a horizontal
 * gradient for feathered sides and a smooth vertical alpha envelope for soft
 * leading and trailing edges. The whole effect is tilted only 11 degrees from
 * vertical, so it reads as a vertical sweep rather than a diagonal streak.
 *
 * The loop holds the beam fully outside the card at both ends, so repetitions
 * are seamless. The caller clips the canvas to the card's rounded shape, and a
 * single Canvas invalidation per frame keeps rendering lightweight without
 * recomposing the countdown content.
 */
@Composable
fun AnimatedGoldenShine(
    color: Color,
    modifier: Modifier = Modifier,
    intensity: Float = 0.30f,
    durationMillis: Int = 8_000
) {
    val transition = rememberInfiniteTransition(label = "countdownShine")
    val cycle = durationMillis
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                this.durationMillis = cycle
                // A short rest above the card, a long, gently eased descent,
                // then a short rest below before the next pass begins.
                0f at 0 using FastOutSlowInEasing
                0f at 800
                1f at 7_100 using FastOutSlowInEasing
                1f at cycle
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "countdownShineProgress"
    )

    Canvas(modifier) {
        val glowHeight = size.height * 0.96f
        val bodyHeight = size.height * 0.84f
        val coreHeight = size.height * 0.72f
        val travelDistance = size.height + glowHeight
        val centreY = -glowHeight / 2f + travelDistance * progress

        rotate(degrees = -11f, pivot = center) {
            drawBeamLayer(
                centreY = centreY,
                beamHeight = glowHeight,
                beamWidth = size.width * 1.08f,
                peak = 0.24f,
                color = color,
                alpha = intensity * 0.34f
            )
            drawBeamLayer(
                centreY = centreY,
                beamHeight = bodyHeight,
                beamWidth = size.width * 0.66f,
                peak = 0.38f,
                color = color,
                alpha = intensity * 0.72f
            )
            drawBeamLayer(
                centreY = centreY,
                beamHeight = coreHeight,
                beamWidth = size.width * 0.32f,
                peak = 0.54f,
                color = color,
                alpha = intensity * 1.08f
            )
        }
    }
}

/**
 * Draws one soft vertical light column. The horizontal gradient feathers the
 * sides, while drawing the column in thin vertical slices lets each slice carry
 * a different alpha, producing a smooth fade at the top and bottom without a
 * second shader or an expensive blur.
 *
 * [peak] is the fraction of the layer width that sits at full brightness; wider
 * values give a bolder metallic body, narrower values a softer ambient glow.
 */
private fun DrawScope.drawBeamLayer(
    centreY: Float,
    beamHeight: Float,
    beamWidth: Float,
    peak: Float,
    color: Color,
    alpha: Float
) {
    val left = size.width / 2f - beamWidth / 2f
    val top = centreY - beamHeight / 2f

    val halfPeak = (peak / 2f).coerceIn(0f, 0.47f)
    val innerShoulder = (0.5f - halfPeak).coerceIn(0f, 0.5f)
    val outerShoulder = (0.5f - halfPeak * 2.1f).coerceIn(0f, 0.5f)
    val plateauLeft = (0.5f - halfPeak * 0.35f).coerceIn(0f, 0.5f)
    val plateauRight = 1f - plateauLeft
    val gradient = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color.Transparent,
            outerShoulder to color.copy(alpha = alpha * 0.06f),
            innerShoulder to color.copy(alpha = alpha * 0.52f),
            plateauLeft to color.copy(alpha = alpha),
            plateauRight to color.copy(alpha = alpha),
            1f - innerShoulder to color.copy(alpha = alpha * 0.52f),
            1f - outerShoulder to color.copy(alpha = alpha * 0.06f),
            1.00f to Color.Transparent
        ),
        start = Offset(left, 0f),
        end = Offset(left + beamWidth, 0f)
    )

    val slices = 48
    val sliceHeight = beamHeight / slices
    repeat(slices) { index ->
        val t = (index + 0.5f) / slices
        // A broad, smooth envelope keeps the body full while softly easing both
        // ends of the beam into transparency.
        val envelope = sin(PI * t).toFloat().pow(1.25f)
        drawRect(
            brush = gradient,
            topLeft = Offset(left, top + index * sliceHeight),
            size = Size(beamWidth, sliceHeight + 0.5f),
            alpha = envelope
        )
    }
}
