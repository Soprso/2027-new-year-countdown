package com.shadowstudiolabs.newyear2027.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shadowstudiolabs.newyear2027.AppContainer
import com.shadowstudiolabs.newyear2027.AppViewModelFactories
import com.shadowstudiolabs.newyear2027.BuildConfig
import com.shadowstudiolabs.newyear2027.R
import com.shadowstudiolabs.newyear2027.core.theme.LocalAppThemePalette
import com.shadowstudiolabs.newyear2027.core.utils.findActivity
import com.shadowstudiolabs.newyear2027.core.utils.openExternalUrl
import com.shadowstudiolabs.newyear2027.ui.components.AppSnackbarHost
import com.shadowstudiolabs.newyear2027.ui.components.FestiveBackground
import com.shadowstudiolabs.newyear2027.ui.components.GlassCard
import com.shadowstudiolabs.newyear2027.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    container: AppContainer,
    onOpenThemes: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    val viewModel: SettingsViewModel = viewModel(
        factory = remember(container) { AppViewModelFactories.settings(container) }
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val privacyRequired by viewModel.privacyOptionsRequired.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        FestiveBackground(snow = false) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = navBarBottom + 110.dp)
            ) {
                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.buttonBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.buttonContent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                brush = palette.headingBrush,
                                fontFamily = palette.displayFont,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                SectionLabel(stringResource(R.string.settings_appearance_title))
                Spacer(Modifier.height(10.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    SettingRow(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.settings_theme_row),
                        subtitle = stringResource(palette.nameRes),
                        onClick = onOpenThemes
                    )
                }

                Spacer(Modifier.height(26.dp))

                SectionLabel(stringResource(R.string.settings_audio_title))
                Spacer(Modifier.height(10.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingIcon(Icons.Rounded.MusicNote)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_music_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_music_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = settings.musicEnabled,
                            onCheckedChange = viewModel::setMusicEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.buttonContent,
                                checkedTrackColor = palette.accent,
                                checkedBorderColor = palette.accent,
                                uncheckedThumbColor = palette.textSecondary,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.06f),
                                uncheckedBorderColor = Color.White.copy(alpha = 0.16f)
                            )
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                SectionLabel(stringResource(R.string.settings_privacy_title))
                Spacer(Modifier.height(10.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    SettingRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = stringResource(R.string.settings_privacy_policy),
                        subtitle = stringResource(R.string.settings_privacy_policy_subtitle),
                        onClick = {
                            if (!context.openExternalUrl(BuildConfig.PRIVACY_POLICY_URL)) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.settings_browser_missing)
                                    )
                                }
                            }
                        }
                    )

                    if (privacyRequired) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .height(1.dp)
                                .background(palette.accent.copy(alpha = 0.12f))
                        ) {}
                        SettingRow(
                            icon = Icons.Rounded.Shield,
                            title = stringResource(R.string.settings_ad_privacy),
                            subtitle = stringResource(R.string.settings_ad_privacy_subtitle),
                            onClick = {
                                val target = activity
                                if (target == null) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(
                                                R.string.settings_ad_privacy_unavailable
                                            )
                                        )
                                    }
                                } else {
                                    container.consentManager.showPrivacyOptions(target) { success ->
                                        if (!success) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    context.getString(
                                                        R.string.settings_ad_privacy_unavailable
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                SectionLabel(stringResource(R.string.settings_about_title))
                Spacer(Modifier.height(10.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    SettingRow(
                        icon = Icons.Rounded.Info,
                        title = stringResource(R.string.settings_about_row),
                        subtitle = stringResource(R.string.settings_about_row_subtitle),
                        onClick = onOpenAbout
                    )
                }

                Spacer(Modifier.height(26.dp))

                SectionLabel(stringResource(R.string.settings_support_title))
                Spacer(Modifier.height(10.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    SettingRow(
                        icon = Icons.Rounded.Star,
                        title = stringResource(R.string.settings_rate_row),
                        subtitle = stringResource(R.string.settings_rate_row_subtitle),
                        onClick = {
                            if (!context.openPlayStoreListing()) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.settings_play_store_unavailable
                                        )
                                    )
                                }
                            }
                        }
                    )
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.settings_offline_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textDim,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textDim,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + 90.dp)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalAppThemePalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.accentSecondary.copy(alpha = 0.9f))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent
        )
    }
}

@Composable
private fun SettingIcon(icon: ImageVector) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        palette.accent.copy(alpha = 0.16f),
                        palette.accentSecondary.copy(alpha = 0.08f)
                    )
                )
            )
            .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalAppThemePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIcon(icon)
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
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

private const val PLAY_STORE_MARKET_URI =
    "market://details?id=com.shadowstudiolabs.newyear2027"
private const val PLAY_STORE_WEB_URL =
    "https://play.google.com/store/apps/details?id=com.shadowstudiolabs.newyear2027"

/**
 * Opens the Google Play listing for this app. Tries the Play Store app first
 * and falls back to the exact HTTPS listing in a browser. Returns false only
 * when neither target could be launched.
 */
private fun Context.openPlayStoreListing(): Boolean {
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_MARKET_URI)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val openedInStore = try {
        startActivity(marketIntent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }
    return openedInStore || openExternalUrl(PLAY_STORE_WEB_URL)
}
