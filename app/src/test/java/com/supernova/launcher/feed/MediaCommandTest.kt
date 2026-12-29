package com.supernova.launcher.feed

import android.media.session.PlaybackState
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaCommandTest {
    @Test
    fun directControlsTakePrecedenceOverToggle() {
        val actions = PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        MediaCommand.entries.forEach { assertNull(it.fallbackKey(actions)) }
    }

    @Test
    fun toggleOnlyAndKeyOnlySessions() {
        val toggle = PlaybackState.ACTION_PLAY_PAUSE
        assertEquals(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, MediaCommand.PLAY.fallbackKey(toggle))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, MediaCommand.PAUSE.fallbackKey(toggle))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PLAY, MediaCommand.PLAY.fallbackKey(0))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PAUSE, MediaCommand.PAUSE.fallbackKey(0))
        assertEquals(KeyEvent.KEYCODE_MEDIA_NEXT, MediaCommand.NEXT.fallbackKey(toggle))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PREVIOUS, MediaCommand.PREVIOUS.fallbackKey(toggle))
    }

    // Nebula: a player that declares nothing is asked directly first, and the
    // key follows only when that changed nothing.
    @Test
    fun aPlayerThatAnsweredTheDirectCallGetsNoKey() {
        val paused = seen(PlaybackState.STATE_PAUSED)
        val playing = seen(PlaybackState.STATE_PLAYING)
        assertTrue(MediaCommand.PLAY.answered(paused, playing))
        assertTrue(MediaCommand.PLAY.answered(paused, seen(PlaybackState.STATE_BUFFERING)))
        assertTrue(MediaCommand.PAUSE.answered(playing, paused))
        assertTrue(MediaCommand.NEXT.answered(playing, seen(PlaybackState.STATE_PLAYING, track = "b")))
        // Previous started the same track over.
        assertTrue(MediaCommand.PREVIOUS.answered(playing, seen(PlaybackState.STATE_PLAYING, place = 60_000)))
        assertTrue(MediaCommand.PREVIOUS.answered(playing, seen(PlaybackState.STATE_PLAYING, place = null)))
    }

    @Test
    fun aPlayerThatDidNothingGetsTheKey() {
        val playing = seen(PlaybackState.STATE_PLAYING)
        assertFalse(MediaCommand.PLAY.answered(seen(null), seen(null)))
        assertFalse(MediaCommand.PAUSE.answered(playing, playing))
        // A report of its place in between is no answer.
        assertFalse(MediaCommand.NEXT.answered(playing, seen(PlaybackState.STATE_PLAYING, place = 10_040)))
        val placeless = seen(PlaybackState.STATE_PLAYING, place = null)
        assertFalse(MediaCommand.PREVIOUS.answered(placeless, seen(PlaybackState.STATE_PLAYING, place = 9)))
    }

    @Test
    fun theirPlaceStandsStillWhileATrackPlaysOn() {
        fun place(state: Int, position: Long, at: Long) = MediaCommand.Seen.place(state, position, at, 1f)
        val playing = PlaybackState.STATE_PLAYING
        assertEquals(place(playing, position = 5_000, at = 70_000), place(playing, position = 5_500, at = 70_500))
        assertEquals(5_000L, place(PlaybackState.STATE_PAUSED, position = 5_000, at = 70_000))
        assertNull(place(playing, position = 0, at = 70_000))
    }

    private fun seen(state: Int?, track: String = "a", place: Long? = 10_000) =
        MediaCommand.Seen(state, listOf(track), place)
}
