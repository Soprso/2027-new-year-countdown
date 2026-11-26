package com.shadowstudiolabs.newyear2027.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.GlassBorderBrush
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import com.shadowstudiolabs.newyear2027.core.theme.MutedLavender
import com.shadowstudiolabs.newyear2027.core.theme.PinkGlow

enum class AppTab(
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HOME(R.string.nav_home, Icons.Rounded.Home),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings)
}

@Composable
fun AppBottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .shadow(
                    elevation = 22.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = Gold.copy(alpha = 0.16f),
                    spotColor = PinkGlow.copy(alpha = 0.12f)
                )
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xD90B0C24))
                .border(1.dp, GlassBorderBrush, RoundedCornerShape(30.dp))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AppTab.entries.forEach { tab ->
                BottomBarItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) }
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: AppTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val iconTint by animateColorAsState(
        targetValue = if (selected) Gold else MutedLavender,
        label = "bottomBarTint"
    )
    val label = stringResource(tab.labelRes)

    Box(
        modifier = Modifier
            .width(62.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Gold.copy(alpha = 0.22f),
                                    PinkGlow.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .border(1.dp, Gold.copy(alpha = 0.32f), RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            )
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(23.dp)
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .size(3.dp)
                    .background(Gold, RoundedCornerShape(2.dp))
            )
        }
    }
}
