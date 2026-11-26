package com.shadowstudiolabs.newyear2027.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.unit.dp
import com.shadowstudiolabs.newyear2027.core.theme.GlassBorderBrush
import com.shadowstudiolabs.newyear2027.core.theme.GlassBrush
import com.shadowstudiolabs.newyear2027.core.theme.Gold
import com.shadowstudiolabs.newyear2027.core.theme.PinkGlow

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    borderBrush: Brush = GlassBorderBrush,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Gold.copy(alpha = 0.10f),
                spotColor = PinkGlow.copy(alpha = 0.08f)
            )
            .clip(shape)
            .background(GlassBrush)
            .border(1.dp, borderBrush, shape)
            .padding(contentPadding),
        content = content
    )
}
