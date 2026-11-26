package com.shadowstudiolabs.newyear2027.domain

/**
 * Music playback is controlled by one small policy so it can be unit tested
 * without an audio device.
 *
 * - [started] flips true the first time the home screen is shown and never
 *   flips back while navigating between screens, which is what prevents the
 *   track from restarting.
 * - [foreground] pauses in the background and resumes on return.
 * - [released] wins over everything.
 */
data class MusicConditions(
    val enabled: Boolean,
    val foreground: Boolean,
    val started: Boolean,
    val released: Boolean
)

object MusicPlaybackPolicy {
    fun shouldPlay(conditions: MusicConditions): Boolean =
        conditions.enabled &&
            conditions.foreground &&
            conditions.started &&
            !conditions.released
}
