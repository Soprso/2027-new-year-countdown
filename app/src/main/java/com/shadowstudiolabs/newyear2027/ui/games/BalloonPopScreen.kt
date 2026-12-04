package com.shadowstudiolabs.newyear2027.ui.games

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GradientButton
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.ui.components.OutlineGlassButton
import com.shadowstudiolabs.newyear2027.ui.components.ScreenTopBar
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shadowstudiolabs.newyear2027.data.local.BalloonPopHighScoreStore
import kotlinx.coroutines.delay

@Composable
fun BalloonPopScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val highScoreStore = remember(context) {
        BalloonPopHighScoreStore(context.applicationContext)
    }
    val viewModel: BalloonPopViewModel = viewModel(
        factory = remember(highScoreStore) {
            viewModelFactory {
                initializer { BalloonPopViewModel(highScoreStore) }
            }
        }
    )
    val phase by viewModel.phase
    val score by viewModel.score
    val timer by viewModel.timerSeconds
    val highScore by viewModel.highScore
    val unlockedBadges by viewModel.unlockedBadges
    val currentBadge by viewModel.currentBadge
    var showBadges by rememberSaveable { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(currentBadge) {
        if (currentBadge != null) {
            delay(2600L)
            viewModel.dismissCurrentBadge()
        }
    }
    val soundPool = remember(context) {
        SoundPool.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setMaxStreams(6)
            .build()
    }
    val soundId = remember { mutableIntStateOf(0) }

    DisposableEffect(soundPool) {
        val loadListener = SoundPool.OnLoadCompleteListener { _, loadedId, status ->
            if (status == 0) soundId.intValue = loadedId
        }
        soundPool.setOnLoadCompleteListener(loadListener)
        soundPool.load(context, R.raw.balloon_pop, 1)
        onDispose {
            soundPool.setOnLoadCompleteListener(null)
            soundPool.release()
        }
    }

    FestiveBackground(snow = false) {
        if (showBadges) {
            BalloonBadgeCollection(
                unlockedBadges = unlockedBadges,
                onBack = { showBadges = false }
            )
        } else {
            when (phase) {
                BalloonPhase.Intro -> BalloonIntro(
                    onBack = onBack,
                    onPlay = viewModel::start,
                    onBadges = { showBadges = true }
                )
                BalloonPhase.Playing -> Box(Modifier.fillMaxSize()) {
                    BalloonRound(
                        viewModel = viewModel,
                        score = score,
                        highScore = highScore,
                        timer = timer,
                        onPop = {
                            if (viewModel.pop(it) && soundId.intValue != 0) {
                                soundPool.play(soundId.intValue, 0.48f, 0.48f, 1, 0, 1f)
                            }
                        },
                        onBack = onBack
                    )
                    currentBadge?.let { AchievementToast(it) }
                }
                BalloonPhase.Finished -> BalloonResult(
                    score = score,
                    highScore = highScore,
                    onPlayAgain = viewModel::start,
                    onBadges = { showBadges = true },
                    onBack = onBack
                )
            }
        }
    }
}

@Composable
private fun BalloonIntro(
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onBadges: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenTopBar(title = stringResource(R.string.balloon_pop_title), onBack = onBack)
        Spacer(Modifier.height(34.dp))
        BalloonIllustration(modifier = Modifier.size(180.dp))
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.balloon_pop_subtitle),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                brush = palette.headingBrush
            ),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.balloon_pop_description),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        GradientButton(
            text = stringResource(R.string.balloon_pop_play),
            icon = Icons.Rounded.Celebration,
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlineGlassButton(
            text = stringResource(R.string.balloon_badges_button),
            icon = Icons.Rounded.Celebration,
            onClick = onBadges
        )
    }
}

@Composable
private fun BalloonRound(
    viewModel: BalloonPopViewModel,
    score: Int,
    highScore: Int,
    timer: Int,
    onPop: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.cardBrush)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.nav_back),
                    tint = palette.textPrimary
                )
            }
                ScorePill(label = stringResource(R.string.balloon_pop_score), value = score.toString())
                ScorePill(label = stringResource(R.string.balloon_pop_high_score), value = highScore.toString())
                ScorePill(label = stringResource(R.string.balloon_pop_time), value = "${timer}s")
        }

        BalloonField(
            viewModel = viewModel,
            onPop = onPop,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun BalloonField(
    viewModel: BalloonPopViewModel,
    onPop: (Int) -> Unit,
    modifier: Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            BalloonPopGameView(context, viewModel, onPop)
        },
        update = { gameView ->
            gameView.onPop = onPop
            gameView.invalidate()
        }
    )
}

@Composable
private fun ScorePill(label: String, value: String) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.cardBrush)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = palette.textDim
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.accent
        )
    }
}

@Composable
private fun BalloonResult(
    score: Int,
    highScore: Int,
    onPlayAgain: () -> Unit,
    onBadges: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BalloonIllustration(modifier = Modifier.size(150.dp))
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.balloon_pop_game_over),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                brush = palette.headingBrush
            )
        )
        Spacer(Modifier.height(10.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.balloon_pop_final_score),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = palette.digitBrush
                    )
                )
                Text(
                    text = stringResource(R.string.balloon_pop_high_score) + ": $highScore",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        GradientButton(
            text = stringResource(R.string.balloon_pop_play_again),
            icon = Icons.Rounded.Celebration,
            onClick = onPlayAgain,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlineGlassButton(
            text = stringResource(R.string.balloon_badges_button),
            icon = Icons.Rounded.Celebration,
            onClick = onBadges
        )
        Spacer(Modifier.height(12.dp))
        OutlineGlassButton(
            text = stringResource(R.string.balloon_pop_back),
            onClick = onBack
        )
    }
}

@Composable
private fun BalloonBadgeCollection(
    unlockedBadges: Set<String>,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        ScreenTopBar(
            title = stringResource(R.string.balloon_badges_title),
            onBack = onBack
        )
        Text(
            text = stringResource(R.string.balloon_badges_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
        BalloonBadge.entries.chunked(2).forEach { rowBadges ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowBadges.forEach { badge ->
                    BadgeCard(
                        badge = badge,
                        unlocked = badge.id in unlockedBadges,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowBadges.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BadgeCard(
    badge: BalloonBadge,
    unlocked: Boolean,
    modifier: Modifier
) {
    val palette = LocalAppThemePalette.current
    val badgeColor = badgeColor(badge, palette)
    GlassCard(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        shine = unlocked
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(badge.imageRes),
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                alpha = if (unlocked) 1f else 0.28f
            )
            if (!unlocked) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(badge.nameRes),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (unlocked) palette.textPrimary else palette.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = stringResource(R.string.balloon_badge_requirement, badge.minimumScore),
            style = MaterialTheme.typography.labelSmall,
            color = if (unlocked) badgeColor else palette.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BoxScope.AchievementToast(badge: BalloonBadge) {
    val palette = LocalAppThemePalette.current
    GlassCard(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 68.dp)
            .width(260.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        shine = true
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(42.dp)) {
                drawCircle(
                    color = badgeColor(badge, palette),
                    radius = size.minDimension * 0.42f
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = size.minDimension * 0.07f,
                    center = Offset(size.width * 0.36f, size.height * 0.30f)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.balloon_badge_unlocked),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent
                )
                Text(
                    text = stringResource(badge.nameRes),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }
        }
    }
}

private fun badgeColor(
    badge: BalloonBadge,
    palette: com.shadowstudiolabs.newyear2027.core.theme.AppThemePalette
): Color = when (badge) {
    BalloonBadge.HITTER -> Color(0xFFC47A44)
    BalloonBadge.SMASHER -> Color(0xFFC7D0DA)
    BalloonBadge.MASTER -> palette.accent
    BalloonBadge.LORD -> Color(0xFFDDE7F2)
    BalloonBadge.GOD -> Color(0xFFFFD45C)
}

@Composable
private fun BalloonIllustration(modifier: Modifier = Modifier) {
    val colors = BalloonPopViewModel.BALLOON_COLORS
    Canvas(modifier) {
        colors.take(5).forEachIndexed { index, color ->
            val angle = (index - 2) * 0.34f
            val center = Offset(
                x = size.width / 2f + kotlin.math.sin(angle) * size.width * 0.28f,
                y = size.height * 0.42f - kotlin.math.cos(angle) * size.height * 0.12f
            )
            drawOval(
                color = color,
                topLeft = Offset(center.x - size.width * 0.14f, center.y - size.height * 0.24f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.28f, size.height * 0.48f)
            )
            drawLine(
                color = color.copy(alpha = 0.8f),
                start = Offset(center.x, center.y + size.height * 0.24f),
                end = Offset(center.x, size.height * 0.92f),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
