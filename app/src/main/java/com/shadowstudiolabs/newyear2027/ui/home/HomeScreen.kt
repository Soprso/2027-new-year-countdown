package com.shadowstudiolabs.newyear2027.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shadowstudiolabs.newyear2027.AppContainer
import com.shadowstudiolabs.newyear2027.AppViewModelFactories
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.ads.RewardedAdStatus
import com.shadowstudiolabs.newyear2027.core.theme.GlassBorderBrush
import com.shadowstudiolabs.newyear2027.core.theme.GlassBrush
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import com.shadowstudiolabs.newyear2027.core.theme.GoldButtonBrush
import com.shadowstudiolabs.newyear2027.core.theme.GoldTextBrush
import com.shadowstudiolabs.newyear2027.core.theme.Midnight
import com.shadowstudiolabs.newyear2027.core.theme.MutedLavender
import com.shadowstudiolabs.newyear2027.core.theme.Pearl
import com.shadowstudiolabs.newyear2027.core.utils.findActivity
import com.shadowstudiolabs.newyear2027.data.model.Postcard
import com.shadowstudiolabs.newyear2027.domain.BentoLayout
import com.shadowstudiolabs.newyear2027.ui.components.AppSnackbarHost
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.ui.components.GoldLoadingIndicator
import com.shadowstudiolabs.newyear2027.viewmodel.HomeViewModel
import kotlinx.coroutines.launch
import kotlin.math.ceil

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenPostcard: (String) -> Unit
) {
    val viewModel: HomeViewModel = viewModel(
        factory = remember(container) { AppViewModelFactories.home(container) }
    )
    val countdown by viewModel.countdown.collectAsStateWithLifecycle()
    val postcards by viewModel.postcards.collectAsStateWithLifecycle()
    val unlockedIds by viewModel.unlockedCardIds.collectAsStateWithLifecycle()
    val musicEnabled by viewModel.musicEnabled.collectAsStateWithLifecycle()
    val loadingPostcards by viewModel.loadingPostcards.collectAsStateWithLifecycle()
    val adStatus by container.rewardedAds.status.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingUnlock by remember { mutableStateOf<Postcard?>(null) }

    LifecycleStartEffect(viewModel) {
        viewModel.startTicking()
        onStopOrDispose { viewModel.stopTicking() }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshCountdown()
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                viewModel.refreshCountdown()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridBottomPadding = navBarBottom + 104.dp

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val horizontalPaddingPx = with(density) { 18.dp.toPx() }
    val spacingPx = with(density) { 10.dp.toPx() }
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val cellWidthPx = ((screenWidthPx - horizontalPaddingPx * 2 - spacingPx * 2) / 3f)
        .coerceAtLeast(1f)
    val wideWidthPx = cellWidthPx * 2 + spacingPx

    val tiles = remember(postcards.size) { BentoLayout.tilesFor(postcards.size) }

    Box(Modifier.fillMaxSize()) {
        FestiveBackground(snow = true) {
            Column(Modifier.fillMaxSize()) {
                HomeTopBar(
                    musicEnabled = musicEnabled,
                    onToggleMusic = viewModel::toggleMusic
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 2.dp,
                        bottom = gridBottomPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Spacer(Modifier.height(6.dp))
                            CountdownSection(state = countdown)
                            Spacer(Modifier.height(30.dp))
                            PostcardSectionHeader(
                                totalCount = postcards.size,
                                freeCount = postcards.count { it.isFree },
                                lockedCount = postcards.count {
                                    !it.isFree && it.id !in unlockedIds
                                }
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    if (loadingPostcards) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GoldLoadingIndicator()
                            }
                        }
                    } else if (postcards.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(R.string.postcards_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedLavender
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = postcards,
                            key = { _, postcard -> postcard.id },
                            span = { index, _ ->
                                GridItemSpan(tiles.getOrNull(index)?.span ?: 1)
                            }
                        ) { index, postcard ->
                            val tile = tiles.getOrNull(index) ?: BentoLayout.tileFor(index, postcards.size)
                            val accessible = postcard.isFree || postcard.id in unlockedIds
                            PostcardTile(
                                postcard = postcard,
                                accessible = accessible,
                                tile = tile,
                                targetWidthPx = ceil(
                                    if (tile.span == 2) wideWidthPx else cellWidthPx
                                ).toInt(),
                                onClick = {
                                    if (accessible) {
                                        onOpenPostcard(postcard.id)
                                    } else {
                                        pendingUnlock = postcard
                                    }
                                }
                            )
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + 86.dp)
        )
    }

    val unlockTarget = pendingUnlock
    if (unlockTarget != null) {
        UnlockSheet(
            postcard = unlockTarget,
            status = adStatus,
            onDismiss = { pendingUnlock = null },
            onWatchAd = {
                val targetActivity = activity
                if (targetActivity == null) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.ad_unavailable)
                        )
                    }
                } else {
                    val started = container.rewardedAds.show(
                        activity = targetActivity,
                        requestedCardId = unlockTarget.id
                    ) { grantedId ->
                        viewModel.unlockPostcard(grantedId) { success ->
                            if (success) {
                                pendingUnlock = null
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.unlock_success)
                                    )
                                }
                                onOpenPostcard(grantedId)
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.unlock_error)
                                    )
                                }
                            }
                        }
                    }
                    if (!started) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.ad_unavailable)
                            )
                        }
                        container.adsCoordinator.retry(targetActivity)
                    }
                }
            },
            onRetry = {
                activity?.let { container.adsCoordinator.retry(it) }
            }
        )
    }
}

@Composable
private fun HomeTopBar(
    musicEnabled: Boolean,
    onToggleMusic: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GoldButtonBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Midnight,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "2027",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    brush = GoldTextBrush
                )
            )
            Text(
                text = "NEW YEAR COUNTDOWN",
                style = MaterialTheme.typography.labelSmall,
                color = MutedLavender,
                letterSpacing = 1.5.sp
            )
        }

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(GlassBrush)
                .border(1.dp, GlassBorderBrush, CircleShape)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleMusic()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (musicEnabled) {
                    Icons.Rounded.MusicNote
                } else {
                    Icons.Rounded.MusicOff
                },
                contentDescription = stringResource(
                    if (musicEnabled) R.string.music_on else R.string.music_off
                ),
                tint = if (musicEnabled) Gold else MutedLavender,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
