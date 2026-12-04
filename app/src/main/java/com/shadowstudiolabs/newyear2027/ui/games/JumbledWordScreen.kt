package com.shadowstudiolabs.newyear2027.ui.games

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.AppThemePalette
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.data.local.JumbledWordProgressStore
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GradientButton
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.ui.components.OutlineGlassButton
import com.shadowstudiolabs.newyear2027.ui.components.ScreenTopBar

private val SuccessGreen = Color(0xFF7BE08A)
private val SuccessGreenDark = Color(0xFF0B3D1E)
private val ErrorRed = Color(0xFFEF4B4B)
private val SparkleGold = Color(0xFFFFD54D)
private val SparkleAqua = Color(0xFF7BD6E0)

@Composable
fun JumbledWordScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val progressStore = remember(context) {
        JumbledWordProgressStore(context.applicationContext)
    }
    val viewModel: JumbledWordViewModel = viewModel(
        factory = remember(progressStore) {
            viewModelFactory {
                initializer { JumbledWordViewModel(progressStore) }
            }
        }
    )
    val phase by viewModel.phase

    FestiveBackground(snow = false) {
        when (phase) {
            JumbledPhase.Playing -> JumbledBoard(viewModel = viewModel, onBack = onBack)
            JumbledPhase.Completed -> JumbledCompletion(viewModel = viewModel, onBack = onBack)
        }
    }
}

@Composable
private fun JumbledBoard(
    viewModel: JumbledWordViewModel,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    val level by viewModel.currentLevel
    val jumbled by viewModel.jumbled
    val answer by viewModel.answer
    val feedback by viewModel.feedback
    val canSubmit by viewModel.canSubmit
    val shakeTrigger by viewModel.shakeTrigger
    val focusRequester = remember { FocusRequester() }

    // Re-focus the box whenever a fresh level shows.
    LaunchedEffect(level, feedback) {
        if (feedback == JumbledFeedback.None) focusRequester.requestFocus()
    }

    // One-shot horizontal shake, replayed on every wrong answer.
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeOffset.snapTo(0f)
            // Small alternating offsets produce a decaying horizontal shake.
            val offsets = listOf(10f, -9f, 7f, -5f, 3f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 55, easing = LinearEasing)
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        ScreenTopBar(
            title = stringResource(R.string.jumbled_word_title),
            onBack = onBack
        )
        JumbledProgressHeader(level)
        Spacer(Modifier.height(12.dp))
        Spacer(Modifier.weight(1f))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp)
        ) {
            Crossfade(targetState = jumbled, animationSpec = tween(300), label = "jumbledTiles") {
                JumbledTiles(jumbled = it, palette = palette)
            }
        }

        Spacer(Modifier.height(16.dp))

        FeedbackArea(feedback = feedback, correctWord = JumbledWords.answerAt(level), palette = palette)
        Spacer(Modifier.height(14.dp))

        val inputBorder = when (feedback) {
            JumbledFeedback.Correct -> SuccessGreen.copy(alpha = 0.7f)
            JumbledFeedback.Incorrect -> ErrorRed.copy(alpha = 0.7f)
            JumbledFeedback.None -> Color.White.copy(alpha = 0.10f)
        }
        val inputFocusBorder = when (feedback) {
            JumbledFeedback.Correct -> SuccessGreen
            JumbledFeedback.Incorrect -> ErrorRed
            JumbledFeedback.None -> palette.accent.copy(alpha = 0.65f)
        }
        val inputContainer = when (feedback) {
            JumbledFeedback.Correct -> SuccessGreen.copy(alpha = 0.06f)
            JumbledFeedback.Incorrect -> ErrorRed.copy(alpha = 0.06f)
            JumbledFeedback.None -> Color.White.copy(alpha = 0.03f)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = shakeOffset.value }
        ) {
            OutlinedTextField(
                value = answer,
                onValueChange = viewModel::onAnswerChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = true,
                enabled = feedback != JumbledFeedback.Correct,
                placeholder = {
                    Text(
                        text = stringResource(R.string.jumbled_word_placeholder),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Go,
                    capitalization = KeyboardCapitalization.None
                ),
                keyboardActions = KeyboardActions(
                    onDone = { viewModel.submit() },
                    onGo = { viewModel.submit() },
                    onSearch = { viewModel.submit() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = inputFocusBorder,
                    focusedBorderColor = inputFocusBorder,
                    unfocusedBorderColor = inputBorder,
                    focusedContainerColor = inputContainer,
                    unfocusedContainerColor = inputContainer,
                    focusedPlaceholderColor = palette.textSecondary.copy(alpha = 0.7f),
                    unfocusedPlaceholderColor = palette.textSecondary.copy(alpha = 0.7f)
                )
            )
        }
        Spacer(Modifier.height(14.dp))

        GradientButton(
            text = stringResource(R.string.jumbled_word_check),
            icon = Icons.Rounded.Check,
            onClick = viewModel::submit,
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun JumbledProgressHeader(level: Int) {
    val palette = LocalAppThemePalette.current
    val progress by animateFloatAsState(
        targetValue = (level - 1).coerceIn(0, JumbledWords.TOTAL).toFloat() / JumbledWords.TOTAL,
        animationSpec = tween(500),
        label = "jumbledProgress"
    )
    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(palette.cardBrush)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = stringResource(R.string.jumbled_word_level, level, JumbledWords.TOTAL).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                ),
                color = palette.accent
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.cardBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .clip(RoundedCornerShape(50))
                    .background(palette.buttonBrush)
            )
        }
    }
}

@Composable
private fun JumbledTiles(
    jumbled: String,
    palette: AppThemePalette
) {
    val tileSize = when {
        jumbled.length <= 5 -> 46.dp
        jumbled.length <= 7 -> 42.dp
        else -> 36.dp
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        jumbled.forEach { letter ->
            LetterTile(letter = letter, size = tileSize, palette = palette)
        }
    }
}

@Composable
private fun LetterTile(
    letter: Char,
    size: Dp,
    palette: AppThemePalette
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent.copy(alpha = 0.12f))
            .border(1.dp, palette.accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.textPrimary
        )
    }
}

/**
 * Fixed-height feedback region so the board never jumps layout. Hosts either the
 * success banner (held on screen for the full auto-advance window) or the
 * friendly "try again" prompt.
 */
@Composable
private fun FeedbackArea(
    feedback: JumbledFeedback,
    correctWord: String,
    palette: AppThemePalette
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        contentAlignment = Alignment.Center
    ) {
        when (feedback) {
            JumbledFeedback.Correct -> AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.85f, animationSpec = tween(260))
            ) {
                SuccessBanner(correctWord = correctWord, palette = palette)
            }
            JumbledFeedback.Incorrect -> AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(180))
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.jumbled_word_incorrect),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorRed
                    )
                }
            }
            JumbledFeedback.None -> {}
        }
    }
}

@Composable
private fun SuccessBanner(
    correctWord: String,
    palette: AppThemePalette
) {
    // Spring bounce for the badge when the banner appears.
    val badgeScale = remember { Animatable(0.55f) }
    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.42f, stiffness = 300f)
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        SuccessSparkles(Modifier.fillMaxWidth().fillMaxHeight(), palette)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = badgeScale.value
                        scaleY = badgeScale.value
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                SuccessGreen.copy(alpha = 0.95f),
                                SuccessGreen.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .border(1.5.dp, SuccessGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = SuccessGreenDark,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.jumbled_word_success_title),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = SuccessGreen
                )
                Text(
                    text = correctWord,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SuccessGreen.copy(alpha = 0.14f))
                    .border(1.dp, SuccessGreen.copy(alpha = 0.40f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.jumbled_word_level_done),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = SuccessGreen
                )
            }
        }
    }
}

/** A lightweight one-off sparkle burst around the success badge. */
@Composable
private fun SuccessSparkles(
    modifier: Modifier,
    palette: AppThemePalette
) {
    val transition = rememberInfiniteTransition(label = "successSparkle")
    val twinkle by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkleTwinkle"
    )
    val dots = remember(palette) {
        listOf(
            SparkleDot(0.14f, 0.24f, 3.5f, SuccessGreen),
            SparkleDot(0.32f, 0.82f, 3.0f, SparkleGold),
            SparkleDot(0.50f, 0.12f, 2.5f, SparkleAqua),
            SparkleDot(0.68f, 0.88f, 3.0f, SuccessGreen),
            SparkleDot(0.86f, 0.30f, 3.5f, SparkleGold),
            SparkleDot(0.78f, 0.56f, 2.5f, SparkleAqua),
            SparkleDot(0.22f, 0.56f, 2.5f, SuccessGreen),
            SparkleDot(0.60f, 0.64f, 2.0f, SparkleGold)
        )
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        dots.forEach { dot ->
            drawCircle(
                color = dot.color.copy(alpha = twinkle * 0.9f),
                radius = dot.radius.dp.toPx(),
                center = Offset(w * dot.fx, h * dot.fy)
            )
        }
    }
}

private data class SparkleDot(
    val fx: Float,
    val fy: Float,
    val radius: Float,
    val color: Color
)

@Composable
private fun JumbledCompletion(
    viewModel: JumbledWordViewModel,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CelebrationMark(palette = palette)
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.jumbled_word_congrats),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                brush = palette.headingBrush
            )
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.jumbled_word_complete_body),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(30.dp))
        GradientButton(
            text = stringResource(R.string.jumbled_word_play_again),
            icon = Icons.Rounded.Refresh,
            onClick = viewModel::playAgain,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlineGlassButton(
            text = stringResource(R.string.jumbled_word_back),
            onClick = onBack
        )
    }
}

@Composable
private fun CelebrationMark(palette: AppThemePalette) {
    val transition = rememberInfiniteTransition(label = "jumbledCelebrate")
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jumbledPulse"
    )
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jumbledGlow"
    )
    Box(
        modifier = Modifier
            .size(132.dp)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = glow * 0.55f),
                            Color.Transparent
                        )
                    )
                )
        )
        Icon(
            imageVector = Icons.Rounded.Celebration,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(84.dp)
        )
    }
}
