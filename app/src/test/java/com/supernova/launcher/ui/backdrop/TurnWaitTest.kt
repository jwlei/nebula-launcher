package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The wallpaper's picture waits for a turn of the screen to be over: one taken
// in it is dropped, after a blink of the home screen for nothing.
class TurnWaitTest {

    private val upright = ScreenWay(1080, 2424, rotation = 0)
    private val sideways = ScreenWay(1080, 2424, rotation = 3)
    private val unfolded = ScreenWay(2076, 2152, rotation = 0)

    private val wait = TurnWait().apply { begin(upright) }

    @Test
    fun aPictureIsTakenAsAskedWhileTheScreenStandsStill() {
        assertFalse(wait.turnedSince(upright))
        assertEquals(600L, wait.delay(600, now = 5000))
    }

    // Asked for by a report of the wallpaper's colours, say.
    @Test
    fun noneIsAskedForUntilTheTurnedHomeScreenIsDrawn() {
        wait.turned(sideways, now = 5000)
        assertNull(wait.delay(600, now = 5000))
        wait.drawn(now = 5400)
        assertEquals(TurnWait.TURN_MS, wait.delay(600, now = 5400))
    }

    @Test
    fun theRestOfTheTurnIsWaitedOutWhateverAsks() {
        wait.turned(sideways, now = 5000)
        wait.drawn(now = 5400)
        assertEquals(TurnWait.TURN_MS - 100, wait.delay(0, now = 5500))
        assertEquals(600L, wait.delay(600, now = 5300 + TurnWait.TURN_MS))
    }

    @Test
    fun aFoldableOpenedOrClosedIsGivenLonger() {
        wait.turned(unfolded, now = 5000)
        wait.drawn(now = 5400)
        assertEquals(TurnWait.FOLD_MS, wait.delay(600, now = 5400))
    }

    // Opened on its side, the phone turns once more a second later: one wait,
    // as long as the opening's, and one picture.
    @Test
    fun theTurnAfterTheOpeningIsWaitedOutAsLong() {
        wait.turned(unfolded, now = 5000)
        wait.drawn(now = 5400)
        wait.turned(unfolded.copy(rotation = 3), now = 6200)
        assertNull(wait.delay(0, now = 6200))
        wait.drawn(now = 6500)
        assertEquals(TurnWait.FOLD_MS, wait.delay(0, now = 6500))
        // One long after is a turn like any other.
        wait.turned(unfolded, now = 60_000)
        wait.drawn(now = 60_100)
        assertEquals(TurnWait.TURN_MS, wait.delay(0, now = 60_100))
    }

    @Test
    fun aDroppedPictureIsFollowedByALongerWait() {
        wait.turned(upright, now = 5000, least = 3000)
        wait.drawn(now = 5100)
        assertEquals(3000L, wait.delay(600, now = 5100))
    }

    @Test
    fun aTurnNobodyToldOfIsSeen() {
        assertTrue(wait.turnedSince(sideways))
        assertTrue(wait.turnedSince(unfolded))
        wait.turned(unfolded, now = 5000)
        assertFalse(wait.turnedSince(unfolded))
    }

    // The home screen made anew as the phone unfolds: it finds the screen
    // turned since the one before it.
    @Test
    fun aHomeScreenMadeAnewKeepsWhatIsKnown() {
        wait.begin(unfolded)
        assertTrue(wait.turnedSince(unfolded))
    }

    @Test
    fun aDroppedPictureIsAskedForOnceMoreUntilTheNextTurnOrReturn() {
        assertTrue(wait.again())
        assertFalse(wait.again())
        wait.renew()
        assertTrue(wait.again())
    }
}
