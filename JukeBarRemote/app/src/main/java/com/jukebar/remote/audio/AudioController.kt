package com.jukebar.remote.audio

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

/** Standard media-key actions, dispatched to whichever app currently owns media playback on the phone. */
enum class MediaAction(val keyCode: Int) {
    PlayPause(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
    Next(KeyEvent.KEYCODE_MEDIA_NEXT),
    Previous(KeyEvent.KEYCODE_MEDIA_PREVIOUS),
}

/**
 * Thin wrapper over public [AudioManager] APIs.
 *
 * Volume is the phone's STREAM_MUSIC volume. When the soundbar is connected over A2DP and supports
 * AVRCP absolute volume, Android forwards this level to the soundbar. If the soundbar does not
 * support absolute volume, only the phone-side signal level changes.
 */
class AudioController(context: Context) {
    private val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val stream = AudioManager.STREAM_MUSIC

    fun maxVolume(): Int = am.getStreamMaxVolume(stream)

    fun volume(): Int = am.getStreamVolume(stream)

    fun isMuted(): Boolean = am.isStreamMute(stream)

    fun isPlaying(): Boolean = am.isMusicActive

    fun setVolume(level: Int) {
        try {
            am.setStreamVolume(stream, level.coerceIn(0, maxVolume()), 0)
        } catch (_: SecurityException) {
            // Not expected for the music stream; ignore rather than crash.
        }
    }

    fun step(up: Boolean) {
        try {
            am.adjustStreamVolume(
                stream,
                if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                0,
            )
        } catch (_: SecurityException) {
        }
    }

    fun setMuted(muted: Boolean) {
        try {
            am.adjustStreamVolume(
                stream,
                if (muted) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE,
                0,
            )
        } catch (_: SecurityException) {
        }
    }

    fun send(action: MediaAction) {
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, action.keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, action.keyCode))
    }
}
