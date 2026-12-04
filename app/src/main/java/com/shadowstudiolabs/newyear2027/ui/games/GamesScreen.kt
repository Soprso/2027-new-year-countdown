package com.shadowstudiolabs.newyear2027.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard

@Composable
fun GamesScreen(
    onPlayBalloonPop: () -> Unit = {},
    onPlayJumbledWord: () -> Unit = {},
    onPlaySantaRun: () -> Unit = {}
) {
    val palette = LocalAppThemePalette.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        FestiveBackground(snow = true) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = navBarBottom + 110.dp)
            ) {
                Spacer(Modifier.height(14.dp))

                GamesHeader()

                Spacer(Modifier.height(24.dp))

                GamePreviewCard(
                    icon = Icons.Rounded.Celebration,
                    title = stringResource(R.string.balloon_pop_title),
                    subtitle = stringResource(R.string.balloon_pop_card_subtitle),
                    onClick = onPlayBalloonPop,
                    badge = stringResource(R.string.games_badge_play)
                )

                Spacer(Modifier.height(10.dp))

                GamePreviewCard(
                    icon = Icons.Rounded.TextFields,
                    title = stringResource(R.string.jumbled_word_title),
                    subtitle = stringResource(R.string.jumbled_word_card_subtitle),
                    onClick = onPlayJumbledWord,
                    badge = stringResource(R.string.games_badge_play)
                )

                Spacer(Modifier.height(10.dp))

                GamePreviewCard(
                    icon = Icons.Rounded.DirectionsRun,
                    title = stringResource(R.string.santa_run_title),
                    subtitle = stringResource(R.string.santa_run_card_subtitle),
                    onClick = onPlaySantaRun,
                    badge = stringResource(R.string.games_badge_play)
                )
            }
        }
    }
}

@Composable
private fun GamesHeader() {
    val palette = LocalAppThemePalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.buttonBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = stringResource(R.string.games_hero_icon_description),
                tint = palette.buttonContent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(11.dp))
        Column {
            Text(
                text = stringResource(R.string.games_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    brush = palette.headingBrush,
                    fontFamily = palette.displayFont,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Text(
                text = stringResource(R.string.games_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun GamePreviewCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    badge: String
) {
    val palette = LocalAppThemePalette.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(onClick?.let { Modifier.clickable(onClick = it) } ?: Modifier),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.16f),
                                palette.accentSecondary.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = palette.accent
                )
            }
        }
    }
}
