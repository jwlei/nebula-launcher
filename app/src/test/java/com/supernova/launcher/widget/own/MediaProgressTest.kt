package com.supernova.launcher.widget.own

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The Media player widget's bar: worked out at each drawing and each step
// from the session's last report; the widget is redrawn only on a seek or a
// new track.
class MediaProgressTest {

    private val track = MediaProgress(durationMs = 200_000, positionMs = 50_000, updatedAtMs = 10_000, speed = 1f)

    @Test
    fun movesOnWhilePlayingAndStandsStillPaused() {
        assertEquals(250, track.at(nowMs = 10_000, playing = true))
        assertEquals(300, track.at(nowMs = 20_000, playing = true))
        assertEquals(250, track.at(nowMs = 20_000, playing = false))
    }

    @Test
    fun neverPastTheEnd() {
        assertEquals(MediaProgress.MAX, track.at(nowMs = 10_000_000, playing = true))
    }

    // The bar takes no more steps once there is nowhere to go.
    @Test
    fun stopsMovingAtTheEndAndWithoutSpeed() {
        assertTrue(track.moves(nowMs = 20_000))
        assertFalse(track.moves(nowMs = 160_000))
        assertFalse(MediaProgress(200_000, 50_000, 10_000, speed = 0f).moves(nowMs = 20_000))
    }

    @Test
    fun aLaterReportOfTheSamePlayKeepsTheAnchorAndASeekMovesIt() {
        val later = MediaProgress(200_000, 60_000, 20_000, 1f)
        assertEquals(track.anchor(playing = true), later.anchor(playing = true))
        val seeked = MediaProgress(200_000, 120_000, 20_000, 1f)
        assertNotEquals(track.anchor(playing = true), seeked.anchor(playing = true))
    }

    @Test
    fun noBarWithoutALengthOrAPosition() {
        assertNull(MediaProgress.of(0, 1_000, 0, 1f))
        assertNull(MediaProgress.of(200_000, -1, 0, 1f))
    }
}
