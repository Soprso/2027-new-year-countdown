package com.shadowstudiolabs.newyear2027.ui.postcard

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shadowstudiolabs.newyear2027.AppContainer
import com.shadowstudiolabs.newyear2027.AppViewModelFactories
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.domain.MessageValidator
import com.shadowstudiolabs.newyear2027.domain.PostcardColor
import com.shadowstudiolabs.newyear2027.domain.PostcardFont
import com.shadowstudiolabs.newyear2027.ui.components.AppSnackbarHost
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.ui.components.GoldLoadingIndicator
import com.shadowstudiolabs.newyear2027.ui.components.GradientButton
import com.shadowstudiolabs.newyear2027.ui.components.OutlineGlassButton
import com.shadowstudiolabs.newyear2027.ui.components.ScreenTopBar
import com.shadowstudiolabs.newyear2027.viewmodel.PostcardEditorState
import com.shadowstudiolabs.newyear2027.viewmodel.PostcardViewModel
import com.shadowstudiolabs.newyear2027.viewmodel.SaveState
import kotlinx.coroutines.launch

@Composable
fun PostcardScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val viewModel: PostcardViewModel = viewModel(
        factory = remember(container) { AppViewModelFactories.postcard(container) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.saveState) {
        when (val saveState = state.saveState) {
            is SaveState.Success -> {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.download_success)
                )
                viewModel.consumeSaveState()
            }

            is SaveState.Error -> {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.download_error)
                )
                viewModel.consumeSaveState()
            }

            SaveState.Idle, SaveState.Saving -> Unit
        }
    }

    Box(Modifier.fillMaxSize()) {
        FestiveBackground(snow = false) {
            Column(Modifier.fillMaxSize()) {
                ScreenTopBar(
                    title = state.postcard?.let {
                        stringResource(R.string.postcard_number, it.displayNumber)
                    } ?: stringResource(R.string.postcard_title),
                    onBack = onBack
                )

                when {
                    !state.accessChecked -> LoadingState()

                    state.loadFailed || state.postcard == null -> ErrorState(
                        onRetry = viewModel::retryLoad,
                        onBack = onBack
                    )

                    !state.isUnlocked -> LockedState(onBack = onBack)

                    else -> EditorContent(
                        state = state,
                        bottomPadding = navBarBottom + 24.dp,
                        onMessageChange = viewModel::setMessage,
                        onFontSelected = viewModel::setFont,
                        onColorSelected = viewModel::setColor,
                        onCustomColorSelected = viewModel::setCustomColor,
                        onDownload = viewModel::download
                    )
                }
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun LoadingState() {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 80.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GoldLoadingIndicator(size = 34.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.preview_rendering),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun ErrorState(
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.postcard_load_error),
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Spacer(Modifier.height(18.dp))
            GradientButton(
                text = stringResource(R.string.retry),
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Refresh
            )
            Spacer(Modifier.height(10.dp))
            OutlineGlassButton(
                text = stringResource(R.string.back_to_collection),
                onClick = onBack
            )
        }
    }
}

@Composable
private fun LockedState(onBack: () -> Unit) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.14f))
                    .border(1.dp, palette.accent.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.postcard_locked_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.postcard_locked_body),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(20.dp))
            GradientButton(
                text = stringResource(R.string.back_to_collection),
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EditorContent(
    state: PostcardEditorState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onMessageChange: (String) -> Unit,
    onFontSelected: (PostcardFont) -> Unit,
    onColorSelected: (PostcardColor) -> Unit,
    onCustomColorSelected: (Int) -> Unit,
    onDownload: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    var showColorDialog by remember { mutableStateOf(false) }
    val saving = state.saveState is SaveState.Saving
    val downloadEnabled = !saving && !state.isRendering && state.preview != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = bottomPadding)
    ) {
        Spacer(Modifier.height(4.dp))

        PostcardPreview(state)

        Spacer(Modifier.height(20.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            OutlinedTextField(
                value = state.message,
                onValueChange = onMessageChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = stringResource(R.string.message_placeholder),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.message_label),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.message.isNotEmpty() &&
                                state.messageLength < MessageValidator.RECOMMENDED_MIN_LENGTH
                            ) {
                                stringResource(R.string.message_recommended)
                            } else {
                                stringResource(R.string.message_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = stringResource(
                                R.string.message_counter,
                                state.messageLength
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.messageLength >= MessageValidator.MAX_LENGTH) {
                                palette.accentSecondary
                            } else {
                                palette.accent
                            }
                        )
                    }
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent,
                    focusedBorderColor = palette.accent.copy(alpha = 0.65f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.textSecondary,
                    focusedContainerColor = Color.White.copy(alpha = 0.045f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                    focusedPlaceholderColor = palette.textSecondary.copy(alpha = 0.7f),
                    unfocusedPlaceholderColor = palette.textSecondary.copy(alpha = 0.7f),
                    focusedSupportingTextColor = palette.textSecondary,
                    unfocusedSupportingTextColor = palette.textSecondary
                )
            )
        }

        Spacer(Modifier.height(18.dp))

        SelectorLabel(stringResource(R.string.font_label))
        Spacer(Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            contentPadding = PaddingValues(horizontal = 1.dp)
        ) {
            items(PostcardFont.entries, key = { it.name }) { font ->
                FontChip(
                    font = font,
                    selected = state.font == font,
                    onClick = { onFontSelected(font) }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        SelectorLabel(stringResource(R.string.color_label))
        Spacer(Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(PostcardColor.presets, key = { it.name }) { color ->
                ColorSwatch(
                    argb = color.argb,
                    label = stringResource(color.labelRes),
                    selected = state.color == color,
                    onClick = { onColorSelected(color) }
                )
            }
            item(key = "custom") {
                CustomColorSwatch(
                    argb = state.resolvedColorArgb,
                    selected = state.color == PostcardColor.CUSTOM,
                    label = stringResource(PostcardColor.CUSTOM.labelRes),
                    onClick = {
                        onColorSelected(PostcardColor.CUSTOM)
                        showColorDialog = true
                    }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        GradientButton(
            text = if (saving) {
                stringResource(R.string.downloading)
            } else {
                stringResource(R.string.download_button)
            },
            onClick = onDownload,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Download,
            enabled = downloadEnabled,
            loading = saving || state.isRendering
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.download_success),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))
    }

    if (showColorDialog) {
        CustomColorDialog(
            initialArgb = state.customColorArgb ?: state.resolvedColorArgb,
            onDismiss = { showColorDialog = false },
            onApply = { argb ->
                onCustomColorSelected(argb)
                showColorDialog = false
            }
        )
    }
}

@Composable
private fun PostcardPreview(state: PostcardEditorState) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(state.aspectRatio.coerceIn(0.4f, 2.4f))
            .clip(RoundedCornerShape(22.dp))
            .background(palette.fallbackGradient)
            .border(1.dp, palette.cardBorderBrush, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        val preview = state.preview
        if (preview != null) {
            val image = remember(preview) { preview.asImageBitmap() }
            Image(
                bitmap = image,
                contentDescription = stringResource(R.string.cd_preview),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else {
            GoldLoadingIndicator()
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xB305061A))
                .border(1.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(palette.accentSecondary)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.live_preview),
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent
            )
        }

        if (state.isRendering) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xB305061A)),
                contentAlignment = Alignment.Center
            ) {
                GoldLoadingIndicator(size = 15.dp)
            }
        }
    }
}

@Composable
private fun SelectorLabel(text: String) {
    val palette = LocalAppThemePalette.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = palette.accent.copy(alpha = 0.9f)
    )
}

@Composable
private fun FontChip(
    font: PostcardFont,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(15.dp))
            .background(
                if (selected) {
                    Brush.linearGradient(
                        listOf(
                            palette.accent.copy(alpha = 0.22f),
                            palette.accentSecondary.copy(alpha = 0.12f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.055f),
                            Color.White.copy(alpha = 0.035f)
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                brush = if (selected) {
                    Brush.linearGradient(
                        listOf(palette.accent.copy(alpha = 0.8f), palette.accentSecondary.copy(alpha = 0.5f))
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    )
                },
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 10.dp)
    ) {
        Text(
            text = stringResource(font.labelRes),
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = font.composeFamily,
                color = if (selected) palette.textPrimary else palette.textSecondary
            )
        )
    }
}

@Composable
private fun ColorSwatch(
    argb: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    val color = Color(argb)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) palette.accent else Color.White.copy(alpha = 0.18f),
                    shape = CircleShape
                )
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            if (argb == 0xFFF8F4FF.toInt() ||
                                argb == 0xFFF6E7C6.toInt()
                            ) {
                                palette.buttonContent
                            } else {
                                Color.White
                            }
                        )
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) palette.accent else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun CustomColorSwatch(
    argb: Int,
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) palette.accent else Color.White.copy(alpha = 0.18f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = label,
                tint = if (selected) palette.buttonContent else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) palette.accent else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun CustomColorDialog(
    initialArgb: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    val palette = LocalAppThemePalette.current
    val initialHsv = remember(initialArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialArgb, it) }
    }
    var hue by remember(initialArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialArgb) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(initialArgb) { mutableFloatStateOf(initialHsv[2]) }
    val preview = Color.hsv(hue, saturation, brightness)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.navSurface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.custom_color_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
        },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(preview)
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.18f),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${Integer.toHexString(preview.toArgb()).uppercase().takeLast(6)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (brightness > 0.55f) palette.buttonContent else Color.White
                    )
                }

                Spacer(Modifier.height(16.dp))

                ColorSlider(
                    label = stringResource(R.string.custom_color_hue),
                    value = hue,
                    range = 0f..360f,
                    onValueChange = { hue = it }
                )
                ColorSlider(
                    label = stringResource(R.string.custom_color_saturation),
                    value = saturation,
                    range = 0f..1f,
                    onValueChange = { saturation = it }
                )
                ColorSlider(
                    label = stringResource(R.string.custom_color_brightness),
                    value = brightness,
                    range = 0f..1f,
                    onValueChange = { brightness = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(preview.toArgb()) }) {
                Text(
                    text = stringResource(R.string.custom_color_apply),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.custom_color_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
            }
        }
    )
}

@Composable
private fun ColorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalAppThemePalette.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Text(
                text = if (range.endInclusive > 1f) {
                    value.toInt().toString()
                } else {
                    "${(value * 100).toInt()}%"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
            )
        )
    }
}
