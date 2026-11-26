package com.shadowstudiolabs.newyear2027.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.shadowstudiolabs.newyear2027.core.theme.MidnightDeep
import com.shadowstudiolabs.newyear2027.core.theme.Plum
import com.shadowstudiolabs.newyear2027.core.utils.AssetImageLoader

@Composable
fun AssetImage(
    assetPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetWidthPx: Int = 512,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, assetPath, targetWidthPx) {
        value = AssetImageLoader.loadThumbnail(context, assetPath, targetWidthPx)
    }
    val alpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(260),
        label = "assetImageFade"
    )

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Plum.copy(alpha = 0.55f), MidnightDeep)
            )
        )
    ) {
        bitmap?.let { loaded ->
            val image = remember(loaded) { loaded.asImageBitmap() }
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha },
                contentScale = contentScale,
                alignment = alignment
            )
        }
    }
}

@Composable
fun AssetImagePlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Plum.copy(alpha = 0.55f), MidnightDeep, Color(0xFF1B1038))
            )
        )
    )
}
