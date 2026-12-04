package com.shadowstudiolabs.newyear2027.ui.wallpapers

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.core.utils.AssetImageLoader
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard

/**
 * Local wallpaper collection item. The list is intentionally empty until the
 * app ships its own wallpaper packs; adding assets to the list is all that is
 * needed to populate the grid.
 */
private data class WallpaperItem(
    val assetPath: String,
    val title: String
)

@Composable
fun WallpaperScreen() {
    val palette = LocalAppThemePalette.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val wallpapers = remember { emptyList<WallpaperItem>() }

    Box(Modifier.fillMaxSize()) {
        FestiveBackground(snow = true) {
            Column(Modifier.fillMaxSize()) {
                WallpaperHeader()

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 20.dp,
                        bottom = navBarBottom + 110.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (wallpapers.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyGalleryCard()
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            SectionLabel(stringResource(R.string.wallpapers_section))
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.wallpapers_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    items(wallpapers, key = { it.assetPath }) { wallpaper ->
                        WallpaperCard(wallpaper)
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperHeader() {
    val palette = LocalAppThemePalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.buttonBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = stringResource(R.string.wallpapers_icon_description),
                tint = palette.buttonContent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.wallpapers_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    brush = palette.headingBrush,
                    fontFamily = palette.displayFont,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Text(
                text = stringResource(R.string.wallpapers_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun EmptyGalleryCard() {
    val palette = LocalAppThemePalette.current

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(316.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.38f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentSecondary.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.14f),
                        radius = size.width * 0.30f
                    ),
                    radius = size.width * 0.30f,
                    center = Offset(size.width * 0.82f, size.height * 0.14f)
                )

                listOf(
                    Triple(0.14f, 0.24f, 1.5f),
                    Triple(0.85f, 0.30f, 1.2f),
                    Triple(0.22f, 0.74f, 1.0f),
                    Triple(0.78f, 0.72f, 1.6f),
                    Triple(0.50f, 0.10f, 1.1f),
                    Triple(0.40f, 0.84f, 0.9f)
                ).forEachIndexed { index, (x, y, radius) ->
                    drawCircle(
                        color = if (index % 2 == 0) {
                            palette.accent.copy(alpha = 0.55f)
                        } else {
                            palette.accentSecondary.copy(alpha = 0.45f)
                        },
                        radius = radius.dp.toPx(),
                        center = Offset(size.width * x, size.height * y)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 26.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.accent.copy(alpha = 0.28f),
                                    palette.accentSecondary.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(1.dp, palette.accent.copy(alpha = 0.34f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.wallpapers_empty_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = palette.displayFont,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.wallpapers_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.accent.copy(alpha = 0.12f))
                            .border(
                                1.dp,
                                palette.accent.copy(alpha = 0.36f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.wallpapers_empty_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.3.sp
                            ),
                            color = palette.accent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.wallpapers_count, 0),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperCard(wallpaper: WallpaperItem) {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = wallpaper.assetPath) {
        value = AssetImageLoader.loadThumbnail(
            context = context,
            assetPath = wallpaper.assetPath,
            targetWidthPx = 768
        )
    }
    val description = stringResource(
        R.string.wallpapers_image_description,
        wallpaper.title
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.64f)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.fallbackGradient)
            .border(1.dp, palette.cardBorderBrush, RoundedCornerShape(24.dp))
    ) {
        Crossfade(targetState = bitmap, animationSpec = tween(260), label = "wallpaperPreview") { image ->
            if (image != null) {
                Image(
                    bitmap = image.asImageBitmap(),
                    contentDescription = description,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(palette.fallbackGradient)
                )
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = wallpaper.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.34f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalAppThemePalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.accentSecondary.copy(alpha = 0.9f))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent
        )
    }
}
