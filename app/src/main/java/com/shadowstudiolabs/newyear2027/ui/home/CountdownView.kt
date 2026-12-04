package com.shadowstudiolabs.newyear2027.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.AppThemePalette
import com.shadowstudiolabs.newyear2027.core.theme.CountdownDigitStyle
import com.shadowstudiolabs.newyear2027.core.theme.CountdownSmallDigitStyle
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.domain.CountdownState
import com.shadowstudiolabs.newyear2027.ui.components.AnimatedGoldenShine
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard

@Composable
fun CountdownSection(
    state: CountdownState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(2.dp))

        AnimatedContent(
            targetState = state is CountdownState.Celebrating,
            transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(200)) },
            label = "headingPhase"
        ) { celebrating ->
            if (celebrating) {
                CelebrationHeading(state as CountdownState.Celebrating)
            } else {
                ComingHeading()
            }
        }

        Spacer(Modifier.height(20.dp))

        AnimatedContent(
            targetState = state is CountdownState.Celebrating,
            transitionSpec = { fadeIn(tween(360)) togetherWith fadeOut(tween(200)) },
            label = "countdownPhase"
        ) { celebrating ->
            if (celebrating) {
                CelebrationCard(state as CountdownState.Celebrating)
            } else {
                CountingCard(state as CountdownState.Counting)
            }
        }
    }
}

@Composable
private fun ComingHeading() {
    val palette = LocalAppThemePalette.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val reveal by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing),
        label = "headingReveal"
    )
    val shimmer by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(
            durationMillis = 1500,
            delayMillis = 180,
            easing = FastOutSlowInEasing
        ),
        label = "headingShimmer"
    )
    val glowTransition = rememberInfiniteTransition(label = "headingGlow")
    val glow by glowTransition.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.26f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "headingGlowPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = reveal
                translationY = (1f - reveal) * 14f
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = glow),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.38f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width / 2f, size.height * 0.38f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.home_heading_coming),
                style = MaterialTheme.typography.displayMedium.copy(
                    brush = shimmerBrush(palette, shimmer),
                    fontFamily = palette.displayFont,
                    shadow = Shadow(
                        color = palette.accent.copy(alpha = 0.22f),
                        offset = Offset.Zero,
                        blurRadius = 24f
                    )
                ),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun shimmerBrush(palette: AppThemePalette, progress: Float): Brush {
    val shift = progress * 900f - 450f
    return Brush.linearGradient(
        colors = listOf(
            palette.accentStrong,
            palette.accent,
            palette.accentSoft,
            palette.accent,
            palette.accentStrong
        ),
        start = Offset(shift - 320f, 0f),
        end = Offset(shift + 320f, 240f)
    )
}

@Composable
private fun CelebrationHeading(celebrating: CountdownState.Celebrating) {
    val palette = LocalAppThemePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.home_heading_here),
            style = MaterialTheme.typography.displayMedium.copy(
                brush = Brush.linearGradient(
                    listOf(palette.accentSoft, palette.accent, palette.accentSecondary)
                ),
                fontFamily = palette.displayFont,
                shadow = Shadow(
                    color = palette.accentSecondary.copy(alpha = 0.22f),
                    offset = Offset.Zero,
                    blurRadius = 26f
                )
            ),
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.celebration_badge),
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CountingCard(counting: CountdownState.Counting) {
    val palette = LocalAppThemePalette.current
    val daysText = counting.days.toString().padStart(2, '0')
    val hoursText = counting.hours.toString().padStart(2, '0')
    val minutesText = counting.minutes.toString().padStart(2, '0')
    val secondsText = counting.seconds.toString().padStart(2, '0')
    val description = stringResource(
        R.string.cd_countdown,
        counting.days,
        counting.hours,
        counting.minutes,
        counting.seconds
    )

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        borderWidth = maxOf(palette.cardBorderWidth + 0.8.dp, 2.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) {
                val stroke = 1.dp.toPx()
                drawArc(
                    color = palette.accent.copy(alpha = 0.22f),
                    startAngle = 150f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(-size.width * 0.18f, -size.height * 0.18f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.7f, size.width * 0.7f),
                    style = Stroke(stroke)
                )
                drawArc(
                    color = palette.accentSecondary.copy(alpha = 0.16f),
                    startAngle = 330f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.55f, size.height * 0.58f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.7f, size.width * 0.7f),
                    style = Stroke(stroke)
                )
                drawCircle(
                    color = palette.accent.copy(alpha = 0.5f),
                    radius = 1.6.dp.toPx(),
                    center = Offset(size.width * 0.13f, size.height * 0.16f)
                )
                drawCircle(
                    color = palette.accentSecondary.copy(alpha = 0.4f),
                    radius = 1.2.dp.toPx(),
                    center = Offset(size.width * 0.86f, size.height * 0.8f)
                )
            }

            AnimatedGoldenShine(
                color = palette.countdownShineColor,
                intensity = palette.countdownShineIntensity,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accent.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.time_remaining),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accent.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp)
                    )
                }

                AnimatedCountdownNumber(
                    text = daysText,
                    style = CountdownDigitStyle.copy(
                        fontSize = 76.sp,
                        lineHeight = 82.sp,
                        fontFamily = palette.displayFont,
                        brush = palette.digitBrush
                    )
                )

                Text(
                    text = stringResource(R.string.unit_days).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    letterSpacing = 2.4.sp
                )

                Spacer(Modifier.height(18.dp))
                GradientDivider()
                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeUnit(
                        value = hoursText,
                        label = stringResource(R.string.unit_hours),
                        modifier = Modifier.weight(1f)
                    )
                    ThinDivider()
                    TimeUnit(
                        value = minutesText,
                        label = stringResource(R.string.unit_minutes),
                        modifier = Modifier.weight(1f)
                    )
                    ThinDivider()
                    TimeUnit(
                        value = secondsText,
                        label = stringResource(R.string.unit_seconds),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GradientDivider() {
    val palette = LocalAppThemePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, palette.accent.copy(alpha = 0.35f))
                    )
                )
        )
        Box(
            Modifier
                .padding(horizontal = 10.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.75f))
        )
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(palette.accent.copy(alpha = 0.35f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun ThinDivider() {
    val palette = LocalAppThemePalette.current
    Box(
        Modifier
            .width(1.dp)
            .height(34.dp)
            .background(palette.accent.copy(alpha = 0.14f))
    )
}

@Composable
private fun TimeUnit(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedCountdownNumber(
            text = value,
            style = CountdownSmallDigitStyle.copy(
                fontSize = 31.sp,
                lineHeight = 36.sp,
                fontFamily = palette.displayFont,
                color = palette.textPrimary
            )
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            letterSpacing = 1.8.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun AnimatedCountdownNumber(
    text: String,
    style: TextStyle
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (
                slideInVertically(
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ) { height -> height / 3 } + fadeIn(tween(180))
                ).togetherWith(
                slideOutVertically(
                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                ) { height -> -height / 3 } + fadeOut(tween(120))
            )
        },
        contentAlignment = Alignment.Center,
        label = "countdownDigits"
    ) { value ->
        Text(
            text = value,
            style = style,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun CelebrationCard(celebrating: CountdownState.Celebrating) {
    val palette = LocalAppThemePalette.current
    val transition = rememberInfiniteTransition(label = "celebration")
    val glow by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "celebrationGlow"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderWidth = maxOf(palette.cardBorderWidth + 0.8.dp, 2.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 30.dp, horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentSecondary.copy(alpha = 0.18f * glow),
                            palette.accent.copy(alpha = 0.10f * glow),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height * 0.42f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width / 2f, size.height * 0.42f)
                )
                val sparkleColor = palette.accent.copy(alpha = 0.5f + 0.3f * glow)
                drawCircle(sparkleColor, 2.dp.toPx(), Offset(size.width * 0.16f, size.height * 0.25f))
                drawCircle(sparkleColor, 1.4.dp.toPx(), Offset(size.width * 0.82f, size.height * 0.32f))
                drawCircle(sparkleColor, 1.2.dp.toPx(), Offset(size.width * 0.24f, size.height * 0.78f))
                drawCircle(sparkleColor, 1.8.dp.toPx(), Offset(size.width * 0.76f, size.height * 0.74f))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.celebration_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    letterSpacing = 3.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = celebrating.year.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 88.sp,
                        lineHeight = 92.sp,
                        fontFamily = palette.displayFont,
                        brush = palette.headingBrush,
                        shadow = Shadow(
                            color = palette.accentSecondary.copy(alpha = 0.30f * glow),
                            offset = Offset.Zero,
                            blurRadius = 30f
                        )
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.celebration_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { index ->
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (index == 1) palette.accentSecondary else palette.accent,
                            modifier = Modifier.size(if (index == 1) 16.dp else 12.dp)
                        )
                    }
                }
            }
        }
    }
}
