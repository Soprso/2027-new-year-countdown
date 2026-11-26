package com.shadowstudiolabs.newyear2027.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.ads.RewardedAdStatus
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import com.shadowstudiolabs.newyear2027.core.theme.GoldButtonBrush
import com.shadowstudiolabs.newyear2027.core.theme.Midnight
import com.shadowstudiolabs.newyear2027.core.theme.MidnightDeep
import com.shadowstudiolabs.newyear2027.core.theme.MutedLavender
import com.shadowstudiolabs.newyear2027.core.theme.Pearl
import com.shadowstudiolabs.newyear2027.core.theme.PinkGlow
import com.shadowstudiolabs.newyear2027.data.model.Postcard
import com.shadowstudiolabs.newyear2027.ui.components.AssetImage
import com.shadowstudiolabs.newyear2027.ui.components.GoldLoadingIndicator
import com.shadowstudiolabs.newyear2027.ui.components.GradientButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnlockSheet(
    postcard: Postcard,
    status: RewardedAdStatus,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
    onRetry: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color(0x9902030E),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Gold.copy(alpha = 0.40f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF19143B), MidnightDeep)
                    )
                )
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(76.dp)
                        .height(101.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    AssetImage(
                        assetPath = postcard.assetPath,
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        targetWidthPx = 320
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xB305061A))
                            .border(1.dp, Gold.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(Modifier.width(16.dp))

                Column {
                    Text(
                        text = stringResource(R.string.postcard_number, postcard.displayNumber),
                        style = MaterialTheme.typography.labelSmall,
                        color = PinkGlow
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.unlock_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Pearl
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.unlock_sheet_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedLavender
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            AdStatusRow(status)

            Spacer(Modifier.height(16.dp))

            when (status) {
                is RewardedAdStatus.Ready -> {
                    GradientButton(
                        text = stringResource(R.string.unlock_watch_ad),
                        onClick = onWatchAd,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.PlayArrow
                    )
                }

                is RewardedAdStatus.Error -> {
                    GradientButton(
                        text = stringResource(R.string.unlock_retry),
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.Refresh
                    )
                }

                else -> {
                    GradientButton(
                        text = stringResource(R.string.unlock_sheet_loading),
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        loading = true
                    )
                }
            }

            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.unlock_later),
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedLavender
                )
            }
        }
    }
}

@Composable
private fun AdStatusRow(status: RewardedAdStatus) {
    val (text, color) = when (status) {
        is RewardedAdStatus.Ready -> stringResource(R.string.unlock_sheet_ready) to Gold
        is RewardedAdStatus.Error -> stringResource(R.string.unlock_sheet_error) to Color(0xFFFF9AA8)
        RewardedAdStatus.Idle,
        RewardedAdStatus.Loading,
        RewardedAdStatus.Showing -> stringResource(R.string.unlock_sheet_loading) to MutedLavender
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
                tint = Gold,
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
