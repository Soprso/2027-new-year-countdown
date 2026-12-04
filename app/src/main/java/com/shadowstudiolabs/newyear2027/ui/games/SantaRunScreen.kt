package com.shadowstudiolabs.newyear2027.ui.games

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.cos
import kotlin.math.sin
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GradientButton
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.ui.components.GoldLoadingIndicator
import com.shadowstudiolabs.newyear2027.ui.components.OutlineGlassButton
import com.shadowstudiolabs.newyear2027.ui.components.ScreenTopBar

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

    // Rank-up celebration overlay (renders on top of everything)
    val celebrationRank = rankUpCelebration
    if (celebrationRank != null) {
        SantaRankUpCelebration(
            rank = celebrationRank,
            onDismiss = { viewModel.dismissRankUpCelebration() }
        )
    }
}

/** Native playfield. The [update] block keeps the single Choreographer loop
 *  alive whenever recomposition touches the view; the loop itself is
 *  lifecycle-driven (attach/visibility/focus), so replaying or resuming
 *  never needs to "restart" it and can't spawn a duplicate. */
@Composable
private fun SantaRunField(
    viewModel: SantaRunViewModel,
    soundEnabled: Boolean,
    modifier: Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            SantaRunGameView(context, viewModel)
        },
        update = { view ->
            view.startLoopIfNeeded()
            view.setSoundEnabled(soundEnabled)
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
    val palette = LocalAppThemePalette.current
    val scrollState = rememberScrollState()
    FestiveBackground(snow = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .verticalScroll(scrollState)
        ) {
            ScreenTopBar(
                title = stringResource(R.string.santa_run_title),
                onBack = onBack
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose your environment",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SantaRunSceneConfig.ALL.forEach { scene ->
                    val unlocked = SantaRunSceneConfig.isUnlocked(scene.id, unlockedSceneIds)
                    val selected = unlocked && scene.id == selectedScene.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (selected) Modifier.background(palette.cardBrush)
                                else Modifier
                            )
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        1.5.dp,
                                        palette.accent.copy(alpha = 0.8f),
                                        RoundedCornerShape(14.dp)
                                    )
                                } else Modifier
                            )
                            .clickable {
                                if (unlocked) onSelectScene(scene.id) else onUnlockScene(scene)
                            }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(scene.imageRes),
                                contentDescription = scene.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(76.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(if (unlocked) Modifier else Modifier.alpha(0.45f))
                            )
                            if (!unlocked) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xB305061A))
                                        .border(1.dp, palette.accent.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = stringResource(
                                            R.string.santa_scene_unlock_label
                                        ),
                                        tint = palette.accent,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (unlocked) {
                                scene.name
                            } else {
                                stringResource(R.string.santa_scene_unlock_label)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected || !unlocked) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = when {
                                selected || !unlocked -> palette.accent
                                else -> palette.textSecondary
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // Prominent Play button directly below environment cards
            GradientButton(
                text = "PLAY",
                icon = Icons.Rounded.PlayArrow,
                onClick = onPlay,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(56.dp)
            )
            Spacer(Modifier.height(12.dp))
            // Compact rank display
            SantaRankDisplay(currentRank = currentRank, highScore = highScore, palette = palette)
            Spacer(Modifier.height(8.dp))
            // Compact descriptive text (can scroll if needed)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.santa_run_subtitle),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = palette.headingBrush
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.santa_run_instruction),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
            Spacer(Modifier.height(8.dp))
            // Achievements section (collapsed by default, expandable)
            SantaAchievementsSection(currentRank = currentRank, highScore = highScore, palette = palette)
            Spacer(Modifier.height(16.dp)) // Bottom padding for navigation bar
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

/** Expandable achievements section showing all ranks with progress. */
@Composable
private fun SantaAchievementsSection(
    currentRank: SantaRunRank?,
    highScore: Int,
    palette: com.shadowstudiolabs.newyear2027.core.theme.AppThemePalette
) {
    var expanded by remember { mutableStateOf(false) }
    val rankStatuses = SantaRunRank.allWithStatus(highScore)
    val nextRank = SantaRunRank.nextRank(highScore)
    val isMaxRank = nextRank == null

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        Column {
            // Header with expand/collapse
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
                TextButton(onClick = { expanded = !expanded }) {
                    Row {
                        Text(
                            text = if (expanded) "Hide" else "View All",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                        Icon(
                            imageVector = if (expanded)
                                Icons.Rounded.KeyboardArrowUp
                            else
                                Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp).padding(start = 4.dp)
                        )
                    }
                }
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))
                // Current rank summary
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (currentRank != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = currentRank.badge, fontSize = 32.sp)
                            Column {
                                Text(
                                    text = currentRank.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = currentRank.color
                                )
                                Text(
                                    text = stringResource(R.string.santa_rank_best_score, highScore),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        if (!isMaxRank) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.santa_rank_next, nextRank!!.name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.accentSecondary
                            )
                            Text(
                                text = stringResource(R.string.santa_rank_points_needed, nextRank.minScore - highScore),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent
                            )
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.santa_rank_max_reached),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.santa_rank_unranked),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            text = stringResource(R.string.santa_rank_points_needed, SantaRunRank.ALL[0].minScore - highScore),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                // All ranks list
                Column {
                    rankStatuses.forEach { status ->
                        SantaRankItem(rankStatus = status, palette = palette)
                    }
                }
            }
        }
    }
}

/** Individual rank item in the achievements list. */
@Composable
private fun SantaRankItem(
    rankStatus: RankStatus,
    palette: com.shadowstudiolabs.newyear2027.core.theme.AppThemePalette
) {
    val rank = rankStatus.rank
    val unlocked = rankStatus.unlocked

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Badge and name
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.badge,
                    fontSize = 24.sp,
                    modifier = if (!unlocked) Modifier.alpha(0.4f) else Modifier
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rank.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (unlocked) rank.color else palette.textSecondary.copy(alpha = 0.7f)
                )
                Text(
                    text = "Requires ${rank.minScore} pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) palette.textSecondary else palette.textSecondary.copy(alpha = 0.5f)
                )
            }
        }
        // Status badge
        if (unlocked) {
            Text(
                text = stringResource(R.string.santa_rank_unlocked),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = rank.color,
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .background(rank.color.copy(alpha = 0.15f))
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Text(
                text = stringResource(R.string.santa_rank_locked),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary.copy(alpha = 0.5f),
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .background(Color.White.copy(alpha = 0.05f))
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}

/** Rank-up celebration overlay with pop animation and sparkle effect. */
@Composable
private fun SantaRankUpCelebration(
    rank: SantaRunRank,
    onDismiss: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
    )
    val overlayAlpha by animateFloatAsState(targetValue = 1f)
    val sparkleAlpha by animateFloatAsState(targetValue = 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (0.4f * overlayAlpha)))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = overlayAlpha
                }
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier.widthIn(min = 280.dp, max = 360.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Sparkle particles background
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Large badge with glow
                        Box(contentAlignment = Alignment.Center) {
                            // Outer glow rings
                            SantaSparkleRing(color = rank.color, size = 140.dp, ringAlpha = sparkleAlpha * 0.3f)
                            SantaSparkleRing(color = rank.color, size = 110.dp, ringAlpha = sparkleAlpha * 0.5f, reverse = true)
                            // Badge
                            Text(text = rank.badge, fontSize = 64.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.santa_rank_up_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = rank.color
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.santa_rank_up_subtitle, rank.name),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Score threshold: ${rank.minScore}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(20.dp))
                    GradientButton(
                        text = "Awesome!",
                        icon = Icons.Rounded.Celebration,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** Animated sparkle ring for rank-up celebration. */
@Composable
private fun SantaSparkleRing(
    color: Color,
    size: androidx.compose.ui.unit.Dp,
    ringAlpha: Float,
    reverse: Boolean = false
) {
    val rotation by animateFloatAsState(
        targetValue = if (reverse) -360f else 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 8000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )
    val density = androidx.compose.ui.platform.LocalDensity.current
    val pxSize = density.run { size.toPx() }
    Canvas(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationZ = rotation
                alpha = ringAlpha
            }
    ) {
        val radius = pxSize / 2f
        val centerX = radius
        val centerY = radius
        // Draw 8-pointed star sparkles
        for (i in 0 until 8) {
            val angle = (i * 45f) * (kotlin.math.PI / 180f)
            val innerR = radius * 0.3f
            val outerR = radius * 0.9f
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            val x1 = centerX + innerR * cosA
            val y1 = centerY + innerR * sinA
            val x2 = centerX + outerR * cosA
            val y2 = centerY + outerR * sinA
            drawLine(
                color = color,
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = 2f
            )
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
