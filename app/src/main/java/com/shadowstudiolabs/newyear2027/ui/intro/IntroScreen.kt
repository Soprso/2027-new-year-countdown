package com.shadowstudiolabs.newyear2027.ui.intro

import android.graphics.Color as AndroidColor
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

private const val INTRO_ASSET_URI = "asset:///video/intro.mp4"

/**
 * Aspect ratio of the shipped intro film. The MP4 is 720x1280 (9:16); it is
 * used as the first-frame fallback so the PlayerView is already measured to
 * the correct shape before ExoPlayer reports its video size.
 */
private const val INTRO_VIDEO_ASPECT = 720f / 1280f

/**
 * Hides the status and navigation bars for the duration of the intro and
 * restores them when the video finishes, so the film fills the whole display.
 */
@Composable
private fun ImmersiveIntro() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}


@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
@Composable
fun IntroScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val onFinishedLatest by rememberUpdatedState(onFinished)
    var resumePositionMs by rememberSaveable { mutableLongStateOf(0L) }
    var finished by rememberSaveable { mutableStateOf(false) }
    // Start with the known file aspect so the very first layout is already
    // correct, then follow ExoPlayer if the media reports something different.
    var videoAspect by remember { mutableFloatStateOf(INTRO_VIDEO_ASPECT) }
    val player = remember(context) { ExoPlayer.Builder(context).build() }

    // If the intro already completed before an Activity recreation, leave
    // immediately instead of replaying the video from the beginning.
    LaunchedEffect(finished) {
        if (finished) onFinishedLatest()
    }

    if (!finished) ImmersiveIntro()

    DisposableEffect(player) {
        if (finished) {
            return@DisposableEffect onDispose { player.release() }
        }

        var completionSent = false
        val listener = object : Player.Listener {
            private fun finish() {
                if (completionSent) return
                completionSent = true
                finished = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) finish()
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width <= 0 || videoSize.height <= 0) return
                val rotated = videoSize.unappliedRotationDegrees == 90 ||
                    videoSize.unappliedRotationDegrees == 270
                val w = if (rotated) videoSize.height else videoSize.width
                val h = if (rotated) videoSize.width else videoSize.height
                if (w > 0 && h > 0) videoAspect = w.toFloat() / h.toFloat()
            }

            override fun onPlayerError(error: PlaybackException) {
                finish()
            }
        }

        try {
            player.addListener(listener)
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus = */ true
            )
            player.setMediaItem(MediaItem.fromUri(Uri.parse(INTRO_ASSET_URI)))
            player.repeatMode = Player.REPEAT_MODE_OFF
            player.prepare()
            if (resumePositionMs > 0L) player.seekTo(resumePositionMs)
            player.playWhenReady = true
        } catch (_: RuntimeException) {
            finished = true
            completionSent = true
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
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Fit the complete 9:16 film inside the display. Doing the fit
            // here (instead of relying on the player's first measure) means
            // the surface already has the final size on frame one, so the
            // opening composition is never cropped and never visibly resizes.
            val safeAspect = videoAspect.coerceAtLeast(0.01f)
            val videoWidth = minOf(maxWidth, maxHeight * safeAspect)
            val videoHeight = videoWidth / safeAspect
            AndroidView(
                modifier = Modifier.size(width = videoWidth, height = videoHeight),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        useController = false
                        // FIT preserves the whole picture. ZOOM used to crop
                        // the portrait 9:16 film to fill a taller screen.
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(AndroidColor.BLACK)
                        setBackgroundColor(AndroidColor.BLACK)
                        keepScreenOn = true
                        this.player = player
                    }
                },
                update = { playerView ->
                    if (playerView.player !== player) playerView.player = player
                    if (playerView.resizeMode != AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                }
            )
        }
    }
}
