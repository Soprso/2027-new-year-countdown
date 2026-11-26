package com.shadowstudiolabs.newyear2027.ui.intro

import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

private const val INTRO_ASSET_URI = "asset:///video/intro.mp4"

@Composable
fun IntroScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val onFinishedLatest by rememberUpdatedState(onFinished)
    var resumePositionMs by rememberSaveable { mutableLongStateOf(0L) }
    var finished by rememberSaveable { mutableStateOf(false) }
    val player = remember(context) { ExoPlayer.Builder(context).build() }

    DisposableEffect(player) {
        var completionSent = false
        val listener = object : Player.Listener {
            private fun finish() {
                if (completionSent) return
                completionSent = true
                finished = true
                onFinishedLatest()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) finish()
            }

            override fun onPlayerError(error: PlaybackException) {
                finish()
            }
        }

        try {
            player.addListener(listener)
            player.setMediaItem(MediaItem.fromUri(Uri.parse(INTRO_ASSET_URI)))
            player.repeatMode = Player.REPEAT_MODE_OFF
            player.prepare()
            if (resumePositionMs > 0L) player.seekTo(resumePositionMs)
            player.playWhenReady = true
        } catch (_: RuntimeException) {
            finished = true
            completionSent = true
            onFinishedLatest()
        }

        onDispose {
            resumePositionMs = player.currentPosition.coerceAtLeast(0L)
            player.removeListener(listener)
            player.release()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (!finished) {
            player.pause()
            resumePositionMs = player.currentPosition.coerceAtLeast(0L)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!finished) player.play()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(AndroidColor.BLACK)
                    setBackgroundColor(AndroidColor.BLACK)
                    keepScreenOn = true
                    this.player = player
                }
            },
            update = { playerView ->
                if (playerView.player !== player) playerView.player = player
            }
        )
    }
}
