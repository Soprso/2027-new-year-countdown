package com.shadowstudiolabs.newyear2027.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.GlassBorderBrush
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import com.shadowstudiolabs.newyear2027.core.theme.GoldButtonBrush
import com.shadowstudiolabs.newyear2027.core.theme.Midnight
import com.shadowstudiolabs.newyear2027.core.theme.MutedLavender
import com.shadowstudiolabs.newyear2027.core.theme.Pearl
import com.shadowstudiolabs.newyear2027.core.theme.PinkGlow
import com.shadowstudiolabs.newyear2027.data.model.Postcard
import com.shadowstudiolabs.newyear2027.domain.BentoTile
import com.shadowstudiolabs.newyear2027.ui.components.AssetImage

@Composable
fun PostcardSectionHeader(
    totalCount: Int,
    freeCount: Int,
    lockedCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = stringResource(R.string.postcards_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Pearl
                )
            }
            Spacer(Modifier.size(3.dp))
            Text(
                text = stringResource(R.string.postcards_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MutedLavender
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            CountBadge(
                text = stringResource(R.string.postcards_count_free, freeCount),
                color = Gold
            )
            Spacer(Modifier.size(5.dp))
            CountBadge(
                text = stringResource(R.string.postcards_count_locked, lockedCount),
                color = PinkGlow
            )
            if (totalCount == 0) {
                Spacer(Modifier.size(1.dp))
            }
        }
    }
}

@Composable
private fun CountBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun PostcardTile(
    postcard: Postcard,
    accessible: Boolean,
    tile: BentoTile,
    targetWidthPx: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = tween(120),
        label = "postcardTileScale"
    )

    val label = when {
        !accessible -> stringResource(
            R.string.postcard_locked_content_description,
            postcard.order
        )
        postcard.isFree -> stringResource(
            R.string.postcard_free_content_description,
            postcard.order
        )
        else -> stringResource(
            R.string.postcard_unlocked_content_description,
            postcard.order
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(tile.aspectRatio)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Gold.copy(alpha = 0.10f),
                spotColor = PinkGlow.copy(alpha = 0.08f)
            )
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .border(
                width = 1.dp,
                brush = if (accessible && !postcard.isFree) {
                    Brush.linearGradient(
                        listOf(Gold.copy(alpha = 0.55f), PinkGlow.copy(alpha = 0.28f))
                    )
                } else {
                    GlassBorderBrush
                },
                shape = shape
            )
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick {
                    onClick()
                    true
                }
            }
    ) {
        AssetImage(
            assetPath = postcard.assetPath,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            targetWidthPx = targetWidthPx
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1.0f to Midnight.copy(alpha = 0.82f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(9.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x66000000))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = postcard.displayNumber,
                style = MaterialTheme.typography.labelSmall,
                color = Pearl.copy(alpha = 0.9f)
            )
        }

        when {
            !accessible -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(29.dp)
                        .clip(CircleShape)
                        .background(GoldButtonBrush)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Midnight,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xB30A0A20))
                        .border(1.dp, Gold.copy(alpha = 0.30f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.postcard_unlock_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            !postcard.isFree -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0x990A0A20))
                        .border(1.dp, Gold.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
