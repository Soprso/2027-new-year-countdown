package com.shadowstudiolabs.newyear2027.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import com.shadowstudiolabs.newyear2027.core.theme.Midnight
import com.shadowstudiolabs.newyear2027.core.theme.PinkGlow
import com.shadowstudiolabs.newyear2027.ui.home.SnowfallEffect
import kotlin.random.Random

private data class Star(val x: Float, val y: Float, val radiusDp: Float, val alpha: Float, val gold: Boolean)

@Composable
fun FestiveBackground(
    modifier: Modifier = Modifier,
    snow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val stars = remember {
        val random = Random(27)
        List(74) {
            Star(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radiusDp = 0.5f + random.nextFloat() * 1.3f,
                alpha = 0.10f + random.nextFloat() * 0.48f,
                gold = random.nextInt(4) == 0
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Midnight,
                        Color(0xFF080A20),
                        Color(0xFF1A0F33),
                        Color(0xFF090A24)
                    )
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(PinkGlow.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.06f),
                    radius = size.width * 0.85f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Gold.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.62f),
                    radius = size.width * 0.9f
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Midnight.copy(alpha = 0.72f)),
                    startY = size.height * 0.45f,
                    endY = size.height
                )
            )

            drawArc(
                color = Gold.copy(alpha = 0.055f),
                startAngle = 196f,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(-size.width * 0.55f, size.height * 0.12f),
                size = Size(size.width * 1.7f, size.width * 1.7f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawArc(
                color = PinkGlow.copy(alpha = 0.05f),
                startAngle = 10f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(size.width * 0.45f, size.height * 0.48f),
                size = Size(size.width * 1.1f, size.width * 1.1f),
                style = Stroke(width = 1.dp.toPx())
            )

            stars.forEach { star ->
                drawCircle(
                    color = (if (star.gold) Gold else Color.White)
                        .copy(alpha = star.alpha),
                    radius = star.radiusDp.dp.toPx(),
                    center = Offset(star.x * size.width, star.y * size.height)
                )
            }
        }

        if (snow) {
            SnowfallEffect(Modifier.fillMaxSize())
        }

        content()
    }
}
