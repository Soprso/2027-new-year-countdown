package com.shadowstudiolabs.newyear2027.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.core.utils.AssetImageLoader
import com.shadowstudiolabs.newyear2027.domain.AppTheme
import com.shadowstudiolabs.newyear2027.ui.home.SnowfallEffect
import kotlin.random.Random

private data class Star(
    val x: Float,
    val y: Float,
    val radiusDp: Float,
    val alpha: Float,
    val accent: Boolean
)

/**
 * The single full-screen backdrop used by every screen. It paints the selected
 * theme image edge-to-edge, then a theme-coloured readability scrim, subtle
 * stars and the existing snowfall layer.
 */
@Composable
fun FestiveBackground(
    modifier: Modifier = Modifier,
    snow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current
    val background by produceState<Bitmap?>(
        initialValue = null,
        key1 = palette.theme
    ) {
        value = AssetImageLoader.loadThumbnail(
            context = context,
            assetPath = palette.theme.backgroundAsset,
            targetWidthPx = 1080
        )
    }

    val stars = remember(palette.theme) {
        val random = Random(27)
        List(74) {
            Star(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radiusDp = 0.5f + random.nextFloat() * 1.3f,
                alpha = if (palette.theme == AppTheme.WINTER_FROST) {
                    0.08f + random.nextFloat() * 0.28f
                } else {
                    0.10f + random.nextFloat() * 0.48f
                },
                accent = random.nextInt(4) == 0
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.fallbackGradient)
    ) {
        Crossfade(
            targetState = background,
            animationSpec = tween(420),
            label = "themeBackground"
        ) { bitmap ->
            if (bitmap != null) {
                val image = remember(bitmap) { bitmap.asImageBitmap() }
                Image(
                    bitmap = image,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize().background(palette.fallbackGradient))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.backgroundScrim)
        )

        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentSecondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.06f),
                    radius = size.width * 0.85f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.08f, size.height * 0.62f),
                    radius = size.width * 0.9f
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.34f)),
                    startY = size.height * 0.45f,
                    endY = size.height
                )
            )

            drawArc(
                color = palette.accent.copy(alpha = 0.055f),
                startAngle = 196f,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(-size.width * 0.55f, size.height * 0.12f),
                size = Size(size.width * 1.7f, size.width * 1.7f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawArc(
                color = palette.accentSecondary.copy(alpha = 0.05f),
                startAngle = 10f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(size.width * 0.45f, size.height * 0.48f),
                size = Size(size.width * 1.1f, size.width * 1.1f),
                style = Stroke(width = 1.dp.toPx())
            )

            stars.forEach { star ->
                drawCircle(
                    color = (if (star.accent) palette.accent else palette.snowPrimary)
                        .copy(alpha = star.alpha),
                    radius = star.radiusDp.dp.toPx(),
                    center = Offset(star.x * size.width, star.y * size.height)
                )
            }
        }

        if (snow) {
            SnowfallEffect(
                modifier = Modifier.fillMaxSize(),
                flakeColor = palette.snowPrimary,
                accentColor = palette.snowAccent
            )
        }

        content()
    }
}
