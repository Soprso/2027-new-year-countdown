package com.shadowstudiolabs.newyear2027.ui.games

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shadowstudiolabs.newyear2027.AppContainer
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.ads.RewardedAdStatus
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.core.utils.findActivity
import com.shadowstudiolabs.newyear2027.data.local.SantaRunHighScoreStore
import com.shadowstudiolabs.newyear2027.data.local.SantaRunSceneStore
import com.shadowstudiolabs.newyear2027.data.local.SettingsDataStore
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.ui.components.GoldLoadingIndicator
import com.shadowstudiolabs.newyear2027.ui.components.GradientButton
import com.shadowstudiolabs.newyear2027.ui.components.OutlineGlassButton
import kotlinx.coroutines.delay

/**
 * Host screen for the Santa Run endless runner.
 *
 * The playfield is a native [SantaRunGameView] driven by a single
 * Choreographer loop; Compose owns the intro screen, the in-game HUD and the
 * pause / game-over overlays. [onBack] pops back to the Games screen.
 *
 * The whole Activity is switched to landscape while this screen is on top
 * (including the Ready screen) and restored to the app's normal portrait as
 * soon as the screen leaves composition — any exit path (back button,
 * overlay "back", system back) is covered because the restore lives in
 * [DisposableEffect.onDispose]. The manifest declares
 * `configChanges="orientation|screenSize|..."`, so the switch happens in
 * place: no Activity recreation, no duplicate game loop, and the
 * destination-scoped view model survives.
 */
@Composable
fun SantaRunScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val highScoreStore = remember(context) {
        SantaRunHighScoreStore(context.applicationContext)
    }
    val sceneStore = remember(context) {
        SantaRunSceneStore(context.applicationContext)
    }
    val soundEnabled by remember(context) {
        SettingsDataStore(context.applicationContext).settings
    }.collectAsStateWithLifecycle(initialValue = com.shadowstudiolabs.newyear2027.data.model.AppSettings())
    val viewModel: SantaRunViewModel = viewModel(
        factory = remember(highScoreStore, sceneStore) {
            viewModelFactory {
                initializer { SantaRunViewModel(highScoreStore, sceneStore) }
            }
        }
    )
    val phase by viewModel.phase
    val score by viewModel.score
    val highScore by viewModel.highScore
    val newRecord by viewModel.newRecord
    val selectedScene by viewModel.selectedScene
    val unlockedSceneIds by viewModel.unlockedSceneIds
    val currentRank by viewModel.currentRank
    val rankUpCelebration by viewModel.rankUpCelebration

    // Scene unlocking rides on the single shared rewarded-ad manager. The
    // grant callback below is the only path that records an unlock, so a
    // dismissed, skipped or failed ad can never unlock anything.
    val adStatus by container.rewardedAds.status.collectAsStateWithLifecycle()
    val activity = remember(context) { context.findActivity() }
    var unlockScene by remember { mutableStateOf<SantaRunSceneConfig?>(null) }
    var unlockSucceeded by remember { mutableStateOf(false) }

    val activityForOrientation = context as? Activity
    DisposableEffect(activityForOrientation) {
        activityForOrientation?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        onDispose {
            activityForOrientation?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    when (phase) {
        SantaRunPhase.Ready -> SantaRunReady(
            highScore = highScore,
            selectedScene = selectedScene,
            unlockedSceneIds = unlockedSceneIds,
            currentRank = currentRank,
            onBack = onBack,
            onPlay = viewModel::start,
            onSelectScene = viewModel::selectScene,
            onUnlockScene = { scene ->
                unlockSucceeded = false
                unlockScene = scene
            }
        )
        else -> Box(modifier = Modifier.fillMaxSize()) {
            // Full-bleed landscape playfield: the winter scene and the snow
            // running surface fill the whole available area.
            SantaRunField(
                viewModel = viewModel,
                phase = phase,
                soundEnabled = soundEnabled.musicEnabled,
                modifier = Modifier.fillMaxSize()
            )
            if (phase == SantaRunPhase.Running || phase == SantaRunPhase.Jumping) {
                SantaRunHud(
                    score = score,
                    highScore = highScore,
                    onPause = viewModel::pause,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                )
                // Compact, non-blocking milestone banner. It sits below the
                // score pills in the safe upper HUD area, never receives
                // pointer input, and leaves the running game untouched.
                SantaRunMilestoneBanner(
                    rank = rankUpCelebration,
                    onDismiss = viewModel::dismissRankUpCelebration,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 54.dp)
                )
            }
            when (phase) {
                SantaRunPhase.Paused -> SantaRunPauseOverlay(
                    onResume = viewModel::resume,
                    onRestart = viewModel::replay,
                    onBack = onBack
                )
                SantaRunPhase.GameOver -> SantaRunGameOverOverlay(
                    score = score,
                    highScore = highScore,
                    newRecord = newRecord,
                    currentRank = currentRank,
                    onPlayAgain = viewModel::replay,
                    onBack = onBack
                )
                else -> Unit
            }
        }
    }

    val unlockTarget = unlockScene
    if (unlockTarget != null) {
        SantaRunUnlockDialog(
            scene = unlockTarget,
            status = adStatus,
            succeeded = unlockSucceeded,
            onDismiss = { unlockScene = null },
            onWatchAd = {
                val targetActivity = activity
                if (targetActivity == null) {
                    // No host activity to show the full-screen ad on; just
                    // keep the manager in a loadable state for later.
                    container.rewardedAds.retry(context.applicationContext)
                } else {
                    val started = container.rewardedAds.show(
                        activity = targetActivity,
                        requestedCardId = unlockTarget.id.toString()
                    ) { grantedId ->
                        val grantedSceneId = grantedId.toIntOrNull() ?: return@show
                        viewModel.unlockScene(grantedSceneId)
                        viewModel.selectScene(grantedSceneId)
                        unlockSucceeded = true
                    }
                    if (!started) {
                        // Ad wasn't ready yet: kick the manager back into a
                        // preload so the dialog can surface ready / error.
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

/**
 * Native playfield.
 *
 * The view stops its single Choreographer chain whenever the phase is Paused
 * or GameOver, so something must explicitly restart it when the phase returns
 * to Running/Jumping. [AndroidView]'s `update` block alone is not enough: on
 * Resume/Play Again the phase is the only thing that changes, so Compose can
 * skip recomposing this composable and never invoke `update`. Passing [phase]
 * in and syncing from a `LaunchedEffect` guarantees a restart on every phase
 * change, while `startLoopIfNeeded` still guards against duplicate chains.
 */
@Composable
private fun SantaRunField(
    viewModel: SantaRunViewModel,
    phase: SantaRunPhase,
    soundEnabled: Boolean,
    modifier: Modifier
) {
    var gameView by remember { mutableStateOf<SantaRunGameView?>(null) }

    LaunchedEffect(phase) {
        gameView?.syncPlaybackLoop()
    }

    DisposableEffect(Unit) {
        onDispose { gameView = null }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            SantaRunGameView(context, viewModel).also { gameView = it }
        },
        update = { view ->
            view.setSoundEnabled(soundEnabled)
            view.syncPlaybackLoop()
        }
    )
}

@Composable
private fun SantaRunReady(
    highScore: Int,
    selectedScene: SantaRunSceneConfig,
    unlockedSceneIds: Set<Int>,
    currentRank: SantaRunRank?,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onSelectScene: (Int) -> Unit,
    onUnlockScene: (SantaRunSceneConfig) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < 780.dp
        val short = maxHeight < 430.dp
        val gutter = if (compact) 12.dp else 20.dp

        FestiveBackground(snow = !compact) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = gutter, vertical = 6.dp)
            ) {
                SantaReadyHeader(onBack = onBack)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.santa_env_choose),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = LocalAppThemePalette.current.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.santa_env_count),
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalAppThemePalette.current.accentSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        SantaEnvironmentCarousel(
                            selectedScene = selectedScene,
                            unlockedSceneIds = unlockedSceneIds,
                            short = short,
                            onSelectScene = onSelectScene,
                            onUnlockScene = onUnlockScene
                        )
                        Spacer(Modifier.height(8.dp))
                        GradientButton(
                            text = stringResource(R.string.santa_run_play).uppercase(),
                            icon = Icons.Rounded.PlayArrow,
                            onClick = onPlay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (short) 50.dp else 56.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.santa_run_instruction),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalAppThemePalette.current.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    SantaAchievementsPanel(
                        currentRank = currentRank,
                        highScore = highScore,
                        modifier = Modifier
                            .width(if (compact) 232.dp else 300.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun SantaReadyHeader(onBack: () -> Unit) {
    val palette = LocalAppThemePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(palette.cardBrush)
                .border(1.dp, palette.cardBorderBrush, CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.nav_back),
                tint = palette.textPrimary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.santa_run_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    brush = palette.headingBrush
                ),
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.santa_run_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(palette.cardBrush)
                .border(1.dp, palette.accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "❄️",
                fontSize = 17.sp
            )
        }
    }
}

@Composable
private fun SantaEnvironmentCarousel(
    selectedScene: SantaRunSceneConfig,
    unlockedSceneIds: Set<Int>,
    short: Boolean,
    onSelectScene: (Int) -> Unit,
    onUnlockScene: (SantaRunSceneConfig) -> Unit
) {
    val listState = rememberLazyListState()
    val all = SantaRunSceneConfig.ALL
    val selectedIndex = all.indexOfFirst { it.id == selectedScene.id }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) listState.animateScrollToItem(selectedIndex)
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(end = 6.dp)
    ) {
        items(all, key = { it.id }) { scene ->
            SantaEnvironmentCard(
                scene = scene,
                unlocked = SantaRunSceneConfig.isUnlocked(scene.id, unlockedSceneIds),
                selected = scene.id == selectedScene.id &&
                    SantaRunSceneConfig.isUnlocked(scene.id, unlockedSceneIds),
                short = short,
                onClick = {
                    if (SantaRunSceneConfig.isUnlocked(scene.id, unlockedSceneIds)) {
                        onSelectScene(scene.id)
                    } else {
                        onUnlockScene(scene)
                    }
                }
            )
        }
    }
}

@Composable
private fun SantaEnvironmentCard(
    scene: SantaRunSceneConfig,
    unlocked: Boolean,
    selected: Boolean,
    short: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    val shape = RoundedCornerShape(16.dp)
    val cardWidth = if (short) 158.dp else 178.dp
    val borderBrush = if (selected) {
        Brush.linearGradient(
            listOf(palette.accent, Color.White, palette.accent)
        )
    } else {
        palette.cardBorderBrush
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .shadow(
                elevation = if (selected) 14.dp else 4.dp,
                shape = shape,
                ambientColor = palette.accent.copy(alpha = if (selected) 0.35f else 0.10f),
                spotColor = palette.accent.copy(alpha = if (selected) 0.28f else 0.08f)
            )
            .clip(shape)
            .background(palette.cardBrush)
            .border(if (selected) 2.dp else 1.dp, borderBrush, shape)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f)
            ) {
                Image(
                    painter = painterResource(scene.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (unlocked) Modifier else Modifier.alpha(0.55f))
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC060B18))
                            )
                        )
                )
                if (!unlocked) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color(0x40060B18))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC0B1424))
                            .border(1.dp, palette.accent.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.santa_scene_unlock_label),
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (selected) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xE60B1424))
                            .border(
                                1.dp,
                                palette.accent.copy(alpha = 0.7f),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.santa_env_selected),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = palette.accent,
                            maxLines = 1
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    text = scene.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected || unlocked) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = when {
                        selected -> palette.accent
                        unlocked -> palette.textPrimary
                        else -> palette.textSecondary.copy(alpha = 0.86f)
                    },
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        !unlocked -> stringResource(R.string.santa_env_locked)
                        selected -> stringResource(R.string.santa_env_ready)
                        else -> stringResource(R.string.santa_env_tap_select)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        !unlocked -> palette.accent.copy(alpha = 0.85f)
                        selected -> palette.accentSecondary
                        else -> palette.textSecondary.copy(alpha = 0.75f)
                    },
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SantaAchievementsPanel(
    currentRank: SantaRunRank?,
    highScore: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppThemePalette.current
    val rankStatuses = SantaRunRank.allWithStatus(highScore)
    val nextRank = SantaRunRank.nextRank(highScore)
    val progress = when {
        nextRank == null -> 1f
        currentRank == null -> highScore.toFloat() / nextRank.minScore
        else -> (highScore - currentRank.minScore).toFloat() /
            (nextRank.minScore - currentRank.minScore).coerceAtLeast(1)
    }.coerceIn(0f, 1f)
    val accent = currentRank?.color ?: palette.accent
    val listState = rememberLazyListState()

    LaunchedEffect(currentRank?.name) {
        val index = rankStatuses.indexOfFirst { it.rank.name == currentRank?.name }
        if (index > 2) listState.scrollToItem((index - 1).coerceAtLeast(0))
    }

    GlassCard(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.santa_rank_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = stringResource(R.string.santa_rank_personal_best_short, highScore),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    modifier = Modifier
                        .background(palette.accent.copy(alpha = 0.10f))
                        .clip(RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(7.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = 0.20f), Color.Transparent)
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentRank?.badge ?: "❄️",
                    fontSize = 28.sp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentRank?.name
                            ?: stringResource(R.string.santa_rank_unranked),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (currentRank != null) currentRank.color else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.santa_rank_current),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
                Text(
                    text = highScore.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = accent
                )
            }

            Spacer(Modifier.height(7.dp))
            Text(
                text = if (nextRank != null) {
                    stringResource(
                        R.string.santa_rank_progress_next,
                        (nextRank.minScore - highScore).coerceAtLeast(0),
                        nextRank.name
                    )
                } else {
                    stringResource(R.string.santa_rank_max_reached)
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentSecondary,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accentSecondary, palette.accent)
                            )
                        )
                )
            }

            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Spacer(Modifier.height(4.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 2.dp)
            ) {
                items(rankStatuses, key = { it.rank.name }) { status ->
                    SantaRankRow(
                        status = status,
                        currentRank = currentRank,
                        palette = palette
                    )
                }
            }
        }
    }
}

@Composable
private fun SantaRankRow(
    status: RankStatus,
    currentRank: SantaRunRank?,
    palette: com.shadowstudiolabs.newyear2027.core.theme.AppThemePalette
) {
    val rank = status.rank
    val unlocked = status.unlocked
    val isCurrent = currentRank?.name == rank.name
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (isCurrent) Modifier.background(rank.color.copy(alpha = 0.14f))
                else Modifier
            )
            .then(
                if (isCurrent) {
                    Modifier.border(1.dp, rank.color.copy(alpha = 0.55f), shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rank.badge,
            fontSize = 17.sp,
            modifier = if (unlocked) Modifier else Modifier.alpha(0.45f)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rank.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (unlocked || isCurrent) FontWeight.Bold
                        else FontWeight.Normal,
                        fontSize = 13.sp
                    ),
                    color = if (unlocked) rank.color
                    else palette.textSecondary.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isCurrent) {
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.santa_rank_current_tag),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                        color = rank.color,
                        modifier = Modifier
                            .background(rank.color.copy(alpha = 0.16f))
                            .clip(RoundedCornerShape(6.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = if (unlocked) {
                    stringResource(R.string.santa_rank_unlocked_points, rank.minScore)
                } else {
                    stringResource(R.string.santa_rank_locked_points, rank.minScore)
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (unlocked) palette.textSecondary
                else palette.textSecondary.copy(alpha = 0.55f),
                maxLines = 1
            )
        }
        if (isCurrent) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = rank.color,
                modifier = Modifier.size(15.dp)
            )
        } else if (unlocked) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = rank.color.copy(alpha = 0.72f),
                modifier = Modifier.size(14.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

/** In-game HUD: score/best pills and the pause button, overlaid on the
 *  full-bleed field. [modifier] should include the status-bar inset so the
 *  HUD stays clear of the landscape status bar. */
@Composable
private fun SantaRunHud(
    score: Int,
    highScore: Int,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppThemePalette.current
    Row(
        modifier = modifier
            .padding(start = 16.dp, top = 10.dp, end = 16.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassPill(text = stringResource(R.string.santa_run_score, score))
            GlassPill(text = stringResource(R.string.santa_run_best, highScore))
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(palette.cardBrush)
                .clickable(onClick = onPause),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.santa_run_pause),
                tint = palette.textPrimary
            )
        }
    }
}

@Composable
private fun GlassPill(text: String) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.cardBrush)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
    }
}

/** Current rank badge and name shown on the Ready screen. */
@Composable
private fun SantaRankDisplay(
    currentRank: SantaRunRank?,
    highScore: Int,
    palette: com.shadowstudiolabs.newyear2027.core.theme.AppThemePalette
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (currentRank != null) {
            // Rank badge
            Text(
                text = currentRank.badge,
                fontSize = 48.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            // Rank name with rank color
            Text(
                text = currentRank.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = currentRank.color
            )
            // High score
            Text(
                text = stringResource(R.string.santa_rank_best_score, highScore),
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        } else {
            // Unranked state
            Text(
                text = "❄️",
                fontSize = 40.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = stringResource(R.string.santa_rank_unranked),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textSecondary
            )
            Text(
                text = stringResource(R.string.santa_rank_unranked_desc),
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
    }
}

/**
 * Compact rank-up banner for the upper HUD. It never receives pointer input,
 * so a tap while it is visible still reaches the playfield and jumps Santa.
 * The achievement itself is already saved by the view model; this component
 * is presentation only and dismisses itself after roughly 2.6 seconds.
 */
@Composable
private fun SantaRunMilestoneBanner(
    rank: SantaRunRank?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppThemePalette.current
    var lastRank by remember { mutableStateOf<SantaRunRank?>(null) }

    LaunchedEffect(rank) {
        if (rank != null) {
            lastRank = rank
            delay(2_600)
            onDismiss()
        }
    }

    val shown = rank ?: lastRank
    AnimatedVisibility(
        visible = rank != null,
        modifier = modifier,
        enter = fadeIn(tween(180)) + slideInVertically(tween(260)) { -it },
        exit = fadeOut(tween(220)) + slideOutVertically(tween(200)) { -it / 2 }
    ) {
        if (shown != null) {
            val shape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = shown.color.copy(alpha = 0.35f),
                        spotColor = shown.color.copy(alpha = 0.28f)
                    )
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xF21A2740), Color(0xF20C1524))
                        )
                    )
                    .border(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(shown.color, palette.accent, shown.color.copy(alpha = 0.35f))
                        ),
                        shape
                    )
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(shown.color.copy(alpha = 0.18f))
                        .border(1.dp, shown.color.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = shown.badge, fontSize = 19.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.santa_rank_new_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = shown.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = shown.color,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = shown.color,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Centred unlock dialog over the Ready screen. A card (not a bottom sheet)
 * because the screen is landscape. The ad-status row and the button set mirror
 * the postcard [com.shadowstudiolabs.newyear2027.ui.home.UnlockSheet] so the
 * unlock affordance reads the same across the app.
 */
@Composable
private fun SantaRunUnlockDialog(
    scene: SantaRunSceneConfig,
    status: RewardedAdStatus,
    succeeded: Boolean,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1226).copy(alpha = 0.60f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = overlayCardModifier(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp)
        ) {
            if (succeeded) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.santa_scene_unlock_success),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            brush = palette.headingBrush
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.santa_scene_unlock_body, scene.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = stringResource(R.string.santa_run_play),
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(96.dp)
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    palette.accent.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(scene.imageRes),
                                contentDescription = scene.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.santa_scene_unlock_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = scene.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.santa_scene_unlock_body, scene.name),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SantaSceneAdStatusRow(status)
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

/** Ad status row reused by the scene unlock dialog (mirrors the postcard sheet). */
@Composable
private fun SantaSceneAdStatusRow(status: RewardedAdStatus) {
    val palette = LocalAppThemePalette.current
    val (text, color) = when (status) {
        is RewardedAdStatus.Ready -> stringResource(R.string.unlock_sheet_ready) to palette.accent
        is RewardedAdStatus.Error -> stringResource(R.string.unlock_sheet_error) to Color(0xFFFF9AA8)
        RewardedAdStatus.Idle,
        RewardedAdStatus.Loading,
        RewardedAdStatus.Showing -> stringResource(R.string.unlock_sheet_loading) to palette.textSecondary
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

/** Dimmed pause menu over the frozen field. */
@Composable
private fun SantaRunPauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1226).copy(alpha = 0.58f))
            .clickable(onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = overlayCardModifier(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.santa_run_paused),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = palette.headingBrush
                    )
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = stringResource(R.string.santa_run_resume),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineGlassButton(
                        text = stringResource(R.string.santa_run_play_again),
                        icon = Icons.Rounded.Refresh,
                        onClick = onRestart
                    )
                    OutlineGlassButton(
                        text = stringResource(R.string.santa_run_back),
                        onClick = onBack
                    )
                }
            }
        }
    }
}

/** Centre a max-width card in the landscape overlay, kept clear of the
 *  status/navigation bars. */
private fun overlayCardModifier(): Modifier = Modifier
    .statusBarsPadding()
    .navigationBarsPadding()
    .padding(horizontal = 40.dp)
    .fillMaxWidth()
    .widthIn(max = 460.dp)

/** Dimmed result card over the frozen last frame. */
@Composable
private fun SantaRunGameOverOverlay(
    score: Int,
    highScore: Int,
    newRecord: Boolean,
    currentRank: SantaRunRank?,
    onPlayAgain: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1226).copy(alpha = 0.62f))
            .clickable(onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = overlayCardModifier(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.santa_run_game_over),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = palette.headingBrush
                    )
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.santa_run_final_score, score),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = palette.digitBrush
                    )
                )
                // Rank achieved this run
                if (currentRank != null) {
                    Spacer(Modifier.height(12.dp))
                    SantaRankDisplay(currentRank = currentRank, highScore = highScore, palette = palette)
                }
                Text(
                    text = stringResource(R.string.santa_run_best, highScore),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
                if (newRecord) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.santa_run_new_record),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = palette.accent
                    )
                }
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = stringResource(R.string.santa_run_play_again),
                    icon = Icons.Rounded.Celebration,
                    onClick = onPlayAgain,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlineGlassButton(
                    text = stringResource(R.string.santa_run_back),
                    onClick = onBack
                )
            }
        }
    }
}
