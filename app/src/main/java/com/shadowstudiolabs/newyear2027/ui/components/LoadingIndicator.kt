package com.shadowstudiolabs.newyear2027.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette

@Composable
fun GoldLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val palette = LocalAppThemePalette.current
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = palette.accent,
        trackColor = palette.accent.copy(alpha = 0.15f),
        strokeWidth = 2.4.dp,
        strokeCap = StrokeCap.Round
    )
}
