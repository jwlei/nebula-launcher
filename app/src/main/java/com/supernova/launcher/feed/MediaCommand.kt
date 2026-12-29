package com.supernova.launcher.feed

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import com.supernova.launcher.runLogged
import kotlin.math.abs

internal enum class MediaCommand(private val action: Long, private val key: Int) {
    PLAY(PlaybackState.ACTION_PLAY, KeyEvent.KEYCODE_MEDIA_PLAY),
    PAUSE(PlaybackState.ACTION_PAUSE, KeyEvent.KEYCODE_MEDIA_PAUSE),
    NEXT(PlaybackState.ACTION_SKIP_TO_NEXT, KeyEvent.KEYCODE_MEDIA_NEXT),
    PREVIOUS(PlaybackState.ACTION_SKIP_TO_PREVIOUS, KeyEvent.KEYCODE_MEDIA_PREVIOUS);

    // A player can expose a toggle without separate play and pause actions.
    // Use the session's own media keys so another player never receives them.
    fun fallbackKey(actions: Long): Int? = when {
        actions and action != 0L -> null
        (this == PLAY || this == PAUSE) && actions and PlaybackState.ACTION_PLAY_PAUSE != 0L ->
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        else -> key
    }

    // Nebula: Android's own session callback drops a key whose action the
    // player did not declare (MediaSession.Callback.onMediaButtonEvent), while
    // a direct call reaches the player whatever it declared. So a player that
    // declares nothing is asked directly first, and gets the key only when
    // that did nothing: both at once would skip two tracks in one that takes both.
    fun send(controller: MediaController) {
        val actions = controller.playbackState?.actions ?: 0L
        val fallback = fallbackKey(actions)
        when (fallback) {
            null -> ask(controller)
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> press(controller, fallback)
            else -> {
                val before = Seen.of(controller)
                ask(controller)
                Handler(Looper.getMainLooper()).postDelayed({
                    runLogged("media key") {
                        if (!answered(before, Seen.of(controller))) press(controller, fallback)
                    }
                }, ANSWER_MS)
            }
        }
    }

    private fun ask(controller: MediaController) {
        val controls = controller.transportControls
        when (this) {
            PLAY -> controls.play()
            PAUSE -> controls.pause()
            NEXT -> controls.skipToNext()
            PREVIOUS -> controls.skipToPrevious()
        }
    }

    private fun press(controller: MediaController, key: Int) {
        controller.dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        controller.dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_UP, key))
    }

    // Nebula: whether the player did something between the two looks. Previous
    // may start the same track over, which shows in its place alone.
    internal fun answered(before: Seen, after: Seen): Boolean = when (this) {
        PLAY, PAUSE -> after.state != before.state
        NEXT, PREVIOUS -> after.state != before.state || after.track != before.track || before.jumpedTo(after)
    }

    // place: where the player is in its track, as a number that stands still
    // while it plays on; null at the very start, or where it does not say.
    internal data class Seen(val state: Int?, val track: List<String?>, val place: Long?) {

        fun jumpedTo(after: Seen): Boolean =
            place != null && (after.place == null || abs(after.place - place) > JUMP_MS)

        companion object {
            fun of(controller: MediaController): Seen {
                val metadata = controller.metadata
                val track = TRACK.map { metadata?.getString(it) }
                val state = controller.playbackState
                return Seen(state?.state, track, state?.let {
                    place(it.state, it.position, it.lastPositionUpdateTime, it.playbackSpeed)
                })
            }

            fun place(state: Int, position: Long, updatedAt: Long, speed: Float): Long? = when {
                position <= 0 -> null
                state == PlaybackState.STATE_PLAYING && speed > 0f -> updatedAt - (position / speed).toLong()
                else -> position
            }
        }
    }

    private companion object {
        const val ANSWER_MS = 500L
        const val JUMP_MS = 1500L
        val TRACK = listOf(
            MediaMetadata.METADATA_KEY_MEDIA_ID, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_ARTIST
        )
    }
}
