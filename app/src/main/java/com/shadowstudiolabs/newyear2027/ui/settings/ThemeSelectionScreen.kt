package com.shadowstudiolabs.newyear2027.ui.settings

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shadowstudiolabs.newyear2027.AppContainer
import com.shadowstudiolabs.newyear2027.AppViewModelFactories
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.AppThemePalettes
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.core.utils.AssetImageLoader
import com.shadowstudiolabs.newyear2027.domain.AppTheme
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.ScreenTopBar
import com.shadowstudiolabs.newyear2027.viewmodel.SettingsViewModel

/**
 * Full-screen theme picker. Selecting a card persists the choice in DataStore,
 * which immediately drives the app-wide palette, background and soundtrack.
 */
@Composable
fun ThemeSelectionScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val viewModel: SettingsViewModel = viewModel(
        factory = remember(container) { AppViewModelFactories.settings(container) }
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val palette = LocalAppThemePalette.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        FestiveBackground(snow = true) {
            Column(Modifier.fillMaxSize()) {
                ScreenTopBar(
                    title = stringResource(R.string.theme_selection_title),
                    onBack = onBack
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 4.dp,
                        bottom = navBarBottom + 28.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                            Text(
                                text = stringResource(R.string.theme_selection_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.theme_music_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                letterSpacing = 1.1.sp
                            )
                        }
                    }

                    items(AppTheme.entries, key = { it.storageKey }) { theme ->
                        ThemePreviewCard(
                            theme = theme,
                            selected = settings.theme == theme,
                            onSelect = { viewModel.setTheme(theme) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: AppTheme,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val palette = AppThemePalettes.of(theme)
    val context = LocalContext.current
    val description = stringResource(
        R.string.theme_option_description,
        stringResource(palette.nameRes),
        stringResource(palette.descriptionRes)
    )
    val previewLabel = stringResource(R.string.theme_preview_description, stringResource(palette.nameRes))

    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = theme) {
        value = AssetImageLoader.loadThumbnail(
            context = context,
            assetPath = theme.backgroundAsset,
            targetWidthPx = 540
        )
    }
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(220),
        label = "themeCardBorder"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = description
                this.selected = selected
                role = Role.RadioButton
            }
            .clip(RoundedCornerShape(24.dp))
            .background(palette.cardBrush)
            .border(
                width = borderWidth,
                brush = if (selected) palette.buttonBorderBrush else palette.cardBorderBrush,
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.78f)
                    .clip(RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp))
            ) {
                Crossfade(targetState = bitmap, animationSpec = tween(260), label = "themePreview") { image ->
                    if (image != null) {
                        Image(
                            bitmap = image.asImageBitmap(),
                            contentDescription = previewLabel,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(palette.fallbackGradient)
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) palette.accent else Color.Black.copy(alpha = 0.30f)
                        )
                        .border(
                            1.dp,
                            if (selected) palette.accentSoft else Color.White.copy(alpha = 0.35f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.buttonContent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) palette.accent else Color.Black.copy(alpha = 0.45f)
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (selected) R.string.theme_selected else R.string.theme_tap_to_select
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        ),
                        color = if (selected) palette.buttonContent else Color.White
                    )
                }
            }

            Column(Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
                Text(
                    text = stringResource(palette.nameRes),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = palette.displayFont,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.textPrimary,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(palette.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 3,
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                    Spacer(Modifier.size(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
