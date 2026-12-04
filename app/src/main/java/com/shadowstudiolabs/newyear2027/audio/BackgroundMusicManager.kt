package com.shadowstudiolabs.newyear2027.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.shadowstudiolabs.newyear2027.data.local.SettingsDataStore
import com.shadowstudiolabs.newyear2027.domain.AppTheme
import com.shadowstudiolabs.newyear2027.domain.MusicConditions
import com.shadowstudiolabs.newyear2027.domain.MusicPlaybackPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * One app-scoped ExoPlayer for the whole session. Navigation never touches the
 * player, so the music keeps playing while the user browses postcards or
 * settings. It pauses in the background, resumes on return, and is released
 * when the activity finishes.
 *
 * The player is also the single source of theme music: selecting a new theme
 * stops the old track and loads the matching bundled soundtrack. There is
 * never more than one player, so two tracks can never overlap.
 */
class BackgroundMusicManager(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val scope: CoroutineScope
) {

    private var player: ExoPlayer? = null
    private var enabled: Boolean = true
    private var foreground: Boolean = false
    private var started: Boolean = false
    private var released: Boolean = false
    private var noisyReceiverRegistered: Boolean = false
    private var selectedTheme: AppTheme = AppTheme.DEFAULT
    private var loadedMusicAsset: String? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                player?.pause()
            }
        }
    }

    init {
        scope.launch {
            settingsDataStore.settings
                .map { it.theme to it.musicEnabled }
                .distinctUntilChanged()
                .collect { (theme, musicEnabled) ->
                    val themeChanged = theme != selectedTheme
                    selectedTheme = theme
                    enabled = musicEnabled
                    if (themeChanged) loadThemeTrack(theme)
                    updatePlayback()
                }
        }
    }

    /** Called from MainActivity.onCreate; re-arms a manager released at finish. */
    fun startSession() {
        released = false
        ensurePlayer()
        updatePlayback()
    }

    fun onForeground() {
        foreground = true
        if (released) released = false
        ensurePlayer()
        registerNoisyReceiver()
        updatePlayback()
    }

    fun onBackground() {
        foreground = false
        updatePlayback()
        unregisterNoisyReceiver()
    }

    /** First display of the home screen starts the track; later calls are no-ops. */
    fun onHomeActive() {
        started = true
        ensurePlayer()
        updatePlayback()
    }

    fun release() {
        released = true
        started = false
        unregisterNoisyReceiver()
        player?.release()
        player = null
        loadedMusicAsset = null
    }

    private fun updatePlayback() {
        val shouldPlay = MusicPlaybackPolicy.shouldPlay(
            MusicConditions(
                enabled = enabled,
                foreground = foreground,
                started = started,
                released = released
            )
        )
        player?.playWhenReady = shouldPlay
    }

    private fun loadThemeTrack(theme: AppTheme) {
        val exoPlayer = player ?: return
        val uri = assetUri(theme)
        if (loadedMusicAsset == uri) return
        loadedMusicAsset = uri
        runCatching {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.repeatMode = Player.REPEAT_MODE_ALL
            exoPlayer.prepare()
            exoPlayer.playWhenReady = false
        }.onFailure { throwable ->
            Log.e(TAG, "Unable to switch the theme soundtrack", throwable)
        }
    }

    private fun ensurePlayer(): ExoPlayer? {
        if (released) return null
        player?.let { return it }
        return try {
            val uri = assetUri(selectedTheme)
            val exoPlayer = ExoPlayer.Builder(context).build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true
                )
                setMediaItem(MediaItem.fromUri(uri))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = VOLUME
                playWhenReady = false
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        Log.e(TAG, "Background music playback error", error)
                    }
                })
                prepare()
            }
            loadedMusicAsset = uri
            player = exoPlayer
            exoPlayer
        } catch (throwable: Throwable) {
            Log.e(TAG, "Unable to create the music player", throwable)
            null
        }
    }

    private fun assetUri(theme: AppTheme): String = "asset:///${theme.musicAsset}"

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                context,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { context.unregisterReceiver(noisyReceiver) }
        noisyReceiverRegistered = false
    }

    private companion object {
        const val TAG = "BackgroundMusic"
        const val VOLUME = 0.55f
    }
}
