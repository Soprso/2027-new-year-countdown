package com.shadowstudiolabs.newyear2027.ui.wallpapers

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadowstudiolabs.newyear2027.AppContainer
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.ads.RewardedAdStatus
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.core.utils.AssetImageLoader
import com.shadowstudiolabs.newyear2027.core.utils.findActivity
import com.shadowstudiolabs.newyear2027.data.local.WallpaperMedia
import com.shadowstudiolabs.newyear2027.data.local.WallpaperUnlockStore
import com.shadowstudiolabs.newyear2027.domain.wallpapers.WallpaperCatalog
import com.shadowstudiolabs.newyear2027.domain.wallpapers.WallpaperItem
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.ui.components.GoldLoadingIndicator
import com.shadowstudiolabs.newyear2027.ui.components.GradientButton
import com.shadowstudiolabs.newyear2027.ui.components.OutlineGlassButton
import kotlinx.coroutines.launch

/**
 * Bundled wallpaper gallery.
 *
 * - Three-column lazy grid of the 21 shipped wallpapers.
 * - Wallpapers 1-5 are free; 6-21 unlock individually through the app's single
 *   rewarded-ad manager, and the unlock is persisted in DataStore.
 * - Tapping an accessible wallpaper opens the full-screen preview, where the
 *   original bytes can be saved to MediaStore or shared via a FileProvider URI.
 */
@Composable
fun WallpaperScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) {
        WallpaperUnlockStore(context.applicationContext)
    }
    val unlockedTokens by store.unlockedTokens
        .collectAsStateWithLifecycle(initialValue = emptySet())
    val adStatus by container.rewardedAds.status.collectAsStateWithLifecycle()
    val activity = remember(context) { context.findActivity() }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var previewItem by remember { mutableStateOf<WallpaperItem?>(null) }
    var unlockTarget by remember { mutableStateOf<WallpaperItem?>(null) }
    var unlockSucceeded by remember { mutableStateOf(false) }

    // Scans the bundled assets so newly added wallpapers appear automatically.
    val wallpapers = remember(context) {
        WallpaperCatalog.load(context.applicationContext)
    }

    // Resolve stored tokens to asset filenames. Numeric tokens are progress
    // saved by older versions; named tokens are the filename itself.
    val unlockedFiles = remember(unlockedTokens, wallpapers) {
        unlockedTokens.mapNotNull { token ->
            if (token.isEmpty()) {
                null
            } else if (token.all { it.isDigit() }) {
                wallpapers.firstOrNull { it.legacyId?.toString() == token }?.file
            } else {
                token.takeIf { candidate -> wallpapers.any { it.file == candidate } }
            }
        }.toSet()
    }

    Box(Modifier.fillMaxSize()) {
        FestiveBackground(snow = true) {
            Column(Modifier.fillMaxSize()) {
                WallpaperHeader(count = wallpapers.size)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 6.dp,
                        bottom = navBarBottom + 108.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(wallpapers, key = { it.id }) { item ->
                        val accessible = item.isFree || item.file in unlockedFiles
                        WallpaperCard(
                            item = item,
                            accessible = accessible,
                            onClick = {
                                if (accessible) {
                                    previewItem = item
                                } else {
                                    unlockSucceeded = false
                                    unlockTarget = item
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    val target = unlockTarget
    if (target != null) {
        WallpaperUnlockDialog(
            item = target,
            status = adStatus,
            succeeded = unlockSucceeded,
            onDismiss = { unlockTarget = null },
            onView = {
                unlockTarget = null
                previewItem = target
            },
            onWatchAd = {
                val host = activity
                if (host == null) {
                    container.rewardedAds.markUnavailable(
                        "A rewarded ad needs an active screen."
                    )
                } else {
                    val started = container.rewardedAds.show(
                        activity = host,
                        requestedCardId = target.unlockToken
                    ) { grantedToken ->
                        if (grantedToken.isBlank()) return@show
                        scope.launch {
                            store.unlock(grantedToken)
                            unlockSucceeded = true
                        }
                    }
                    if (!started) container.adsCoordinator.retry(host)
                }
            },
            onRetry = { activity?.let { container.adsCoordinator.retry(it) } }
        )
    }

    val preview = previewItem
    if (preview != null) {
        WallpaperPreview(
            item = preview,
            onBack = { previewItem = null }
        )
    }
}

@Composable
private fun WallpaperHeader(count: Int) {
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
                style = MaterialTheme.typography.headlineSmall.copy(
                    brush = palette.headingBrush,
                    fontFamily = palette.displayFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.wallpapers_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accent.copy(alpha = 0.10f))
                .border(1.dp, palette.accent.copy(alpha = 0.34f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = palette.accent
            )
        }
    }
}

@Composable
private fun WallpaperCard(
    item: WallpaperItem,
    accessible: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(18.dp)
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = item.assetPath) {
        value = AssetImageLoader.loadThumbnail(
            context = context,
            assetPath = item.assetPath,
            targetWidthPx = 512
        )
    }
    val description = stringResource(
        R.string.wallpapers_image_description,
        item.title
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.62f)
            .clip(shape)
            .background(palette.fallbackGradient)
            .border(
                width = 1.dp,
                brush = if (accessible) {
                    Brush.linearGradient(
                        listOf(
                            palette.accent.copy(alpha = 0.55f),
                            palette.accentSecondary.copy(alpha = 0.35f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    )
                },
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        Crossfade(targetState = bitmap, animationSpec = tween(240), label = "wallpaperThumb") { image ->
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
                        listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.58f)
                        )
                    )
                )
        )

        if (!accessible) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x73060B18))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0B1424))
                    .border(1.dp, palette.accent.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.wallpapers_ad_badge),
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Badge(
            text = when {
                item.isFree -> stringResource(R.string.wallpapers_free_badge)
                accessible -> null
                else -> stringResource(R.string.wallpapers_ad_badge)
            },
            accessible = accessible,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(7.dp)
        )

        if (accessible && !item.isFree) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0B1424)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun Badge(
    text: String?,
    accessible: Boolean,
    modifier: Modifier = Modifier
) {
    if (text == null) return
    val palette = LocalAppThemePalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xE60B1424))
            .border(
                1.dp,
                if (accessible) palette.accent.copy(alpha = 0.55f)
                else Color.White.copy(alpha = 0.18f),
                RoundedCornerShape(7.dp)
            )
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            ),
            color = if (accessible) palette.accent else Color.White.copy(alpha = 0.82f),
            maxLines = 1
        )
    }
}

@Composable
private fun WallpaperUnlockDialog(
    item: WallpaperItem,
    status: RewardedAdStatus,
    succeeded: Boolean,
    onDismiss: () -> Unit,
    onView: () -> Unit,
    onWatchAd: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current
    val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = item.assetPath) {
        value = AssetImageLoader.loadThumbnail(
            context = context,
            assetPath = item.assetPath,
            targetWidthPx = 320
        )
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1226).copy(alpha = 0.62f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .widthIn(max = 430.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            if (succeeded) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.wallpaper_unlock_success),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            brush = palette.headingBrush
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.wallpaper_unlock_success_body,
                            item.title
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    GradientButton(
                        text = stringResource(R.string.wallpaper_view),
                        icon = Icons.Rounded.PhotoLibrary,
                        onClick = onView,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(118.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.fallbackGradient)
                                .border(
                                    1.dp,
                                    palette.accent.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            val image = thumbnail
                            if (image != null) {
                                Image(
                                    bitmap = image.asImageBitmap(),
                                    contentDescription = item.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.wallpaper_unlock_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.wallpaper_unlock_body,
                                    item.title
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    WallpaperAdStatusRow(status)
                    Spacer(Modifier.height(12.dp))
                    when (status) {
                        is RewardedAdStatus.Ready -> GradientButton(
                            text = stringResource(R.string.unlock_watch_ad),
                            icon = Icons.Rounded.PlayArrow,
                            onClick = onWatchAd,
                            modifier = Modifier.fillMaxWidth()
                        )

                        is RewardedAdStatus.Error -> GradientButton(
                            text = stringResource(R.string.unlock_retry),
                            icon = Icons.Rounded.Refresh,
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth()
                        )

                        else -> GradientButton(
                            text = stringResource(R.string.unlock_sheet_loading),
                            icon = Icons.Rounded.PlayArrow,
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false,
                            loading = true
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.unlock_later),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperAdStatusRow(status: RewardedAdStatus) {
    val palette = LocalAppThemePalette.current
    val (text, color) = when (status) {
        is RewardedAdStatus.Ready ->
            stringResource(R.string.unlock_sheet_ready) to palette.accent
        is RewardedAdStatus.Error ->
            stringResource(R.string.unlock_sheet_error) to Color(0xFFFF9AA8)
        RewardedAdStatus.Idle,
        RewardedAdStatus.Loading,
        RewardedAdStatus.Showing ->
            stringResource(R.string.unlock_sheet_loading) to palette.textSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        when (status) {
            is RewardedAdStatus.Ready -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(16.dp)
            )

            is RewardedAdStatus.Error -> Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )

            else -> GoldLoadingIndicator(size = 15.dp)
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WallpaperPreview(
    item: WallpaperItem,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAppThemePalette.current
    val scope = rememberCoroutineScope()
    var saving by remember(item.id) { mutableStateOf(false) }
    var sharing by remember(item.id) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = item.assetPath) {
        value = AssetImageLoader.loadFull(context, item.assetPath)
    }
    val description = stringResource(
        R.string.wallpaper_preview_description,
        item.title
    )

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Crossfade(targetState = bitmap, animationSpec = tween(220), label = "wallpaperFull") { image ->
            if (image != null) {
                Image(
                    bitmap = image.asImageBitmap(),
                    contentDescription = description,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(palette.fallbackGradient)
                )
            }
        }

        // Top scrim keeps the Back control legible over bright artwork.
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.wallpaper_back),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Bottom action bar.
        Box(
            Modifier
                .fillMaxWidth()
                .height(250.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                // Clears the floating app bottom bar so both actions stay tappable.
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 86.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GradientButton(
                text = stringResource(R.string.wallpaper_download),
                icon = Icons.Rounded.Download,
                onClick = {
                    if (saving) return@GradientButton
                    saving = true
                    scope.launch {
                        val messageRes = runCatching {
                            WallpaperMedia.download(context, item)
                        }.fold(
                            onSuccess = {
                                if (it.alreadyPresent) {
                                    R.string.wallpaper_download_exists
                                } else {
                                    R.string.wallpaper_download_success
                                }
                            },
                            onFailure = { R.string.wallpaper_download_failed }
                        )
                        saving = false
                        Toast.makeText(
                            context,
                            context.getString(messageRes),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !saving && !sharing,
                loading = saving
            )
            OutlineGlassButton(
                text = stringResource(R.string.wallpaper_share),
                icon = Icons.Rounded.Share,
                onClick = {
                    if (sharing) return@OutlineGlassButton
                    sharing = true
                    scope.launch {
                        val failure = runCatching {
                            WallpaperMedia.share(context, item)
                        }.exceptionOrNull()
                        sharing = false
                        if (failure != null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.wallpaper_share_failed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !saving && !sharing
            )
        }
    }
}
