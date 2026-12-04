package com.shadowstudiolabs.newyear2027.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    borderBrush: Brush? = null,
    borderWidth: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    shine: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppThemePalette.current
    val resolvedBorder = borderBrush ?: palette.cardBorderBrush
    val resolvedWidth = borderWidth ?: palette.cardBorderWidth

    Box(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = palette.shadowColor,
                spotColor = palette.accentSecondary.copy(alpha = 0.10f)
            )
            .clip(shape)
            .background(palette.cardBrush)
            .border(resolvedWidth, resolvedBorder, shape)
    ) {
        if (shine && palette.cardShine.alpha > 0f) {
            DiagonalShine(
                color = palette.cardShine,
                modifier = Modifier.matchParentSize()
            )
        }
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}
