package com.supernova.launcher.ui

import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Open drawer by letter: one touch, from the swipe on the home screen to the
// lift, that the drawer's letters follow.
class LetterHoldTest {

    private class Letters : LetterHold.Column {
        override var ready = true
        var some = true
        val held = mutableListOf<Float>()
        val lifts = mutableListOf<Boolean>()

        override fun holdAt(y: Float): Boolean {
            if (some) held += y
            return some
        }

        override fun letGo(flick: Boolean) {
            lifts += flick
        }
    }

    private val letters = Letters()
    private val hold = LetterHold(letters)

    private fun move(y: Float, time: Long = LATER) = hold.onTouch(MotionEvent.ACTION_MOVE, y, time)
    private fun send(action: Int, time: Long = LATER) = hold.onTouch(action, 0f, time)

    // The swipe opened the drawer, and the finger was at `y` then.
    private fun swiped(y: Float) {
        hold.begin()
        move(y, time = 0L)
    }

    @Test
    fun `the letters follow the finger from where the swipe opened the drawer, and stay as it lifts`() {
        swiped(900f)
        assertTrue(move(700f))
        assertTrue(send(MotionEvent.ACTION_UP))
        assertEquals(listOf(900f, 700f), letters.held)
        assertEquals(listOf(false), letters.lifts)
    }

    @Test
    fun `a finger that stays put has its letter once the drawer is laid out`() {
        letters.ready = false
        swiped(900f)
        hold.aim()
        assertEquals(emptyList<Float>(), letters.held)
        letters.ready = true
        hold.aim()
        assertEquals(listOf(900f), letters.held)
    }

    @Test
    fun `letters that come in late are taken up`() {
        letters.some = false
        swiped(900f)
        letters.some = true
        hold.aim()
        assertEquals(listOf(900f), letters.held)
    }

    @Test
    fun `a jump still waiting for its layout doesn't hold up the next letter`() {
        swiped(900f)
        letters.ready = false
        move(700f)
        assertEquals(listOf(900f, 700f), letters.held)
    }

    @Test
    fun `gone before the drawer was laid out, it only opens`() {
        letters.ready = false
        swiped(900f)
        assertTrue(send(MotionEvent.ACTION_UP, time = 30L))
        letters.ready = true
        hold.aim()
        assertEquals(emptyList<Float>(), letters.held)
        assertEquals(listOf(true), letters.lifts)
    }

    @Test
    fun `a finger gone at once was a flick, one that stayed picked a letter`() {
        swiped(900f)
        send(MotionEvent.ACTION_UP, time = LetterHold.FLICK_MS - 1)
        swiped(900f)
        send(MotionEvent.ACTION_UP, time = LetterHold.FLICK_MS)
        assertEquals(listOf(true, false), letters.lifts)
    }

    @Test
    fun `a second finger ends it, and the rest of the touch goes nowhere`() {
        swiped(900f)
        assertTrue(send(MotionEvent.ACTION_POINTER_DOWN))
        assertTrue(move(500f))
        assertTrue(send(MotionEvent.ACTION_POINTER_UP))
        assertTrue(send(MotionEvent.ACTION_UP))
        assertEquals(listOf(900f), letters.held)
        assertEquals(listOf(false), letters.lifts)
    }

    @Test
    fun `a drawer closed under the finger ends it, and the rest of the touch goes nowhere`() {
        swiped(900f)
        hold.end()
        assertTrue(move(500f))
        hold.aim()
        assertTrue(send(MotionEvent.ACTION_UP))
        assertEquals(listOf(900f), letters.held)
        assertEquals(listOf(false), letters.lifts)
    }

    @Test
    fun `a touch the system takes lets go`() {
        swiped(900f)
        assertTrue(send(MotionEvent.ACTION_CANCEL, time = 10L))
        assertEquals(listOf(false), letters.lifts)
    }

    @Test
    fun `the next touch is the drawer's own`() {
        for (ending in listOf(MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL)) {
            swiped(900f)
            send(ending)
            assertFalse(send(MotionEvent.ACTION_DOWN))
            assertFalse(move(500f))
            assertFalse(send(MotionEvent.ACTION_UP))
        }
    }

    @Test
    fun `a touch whose lift never came doesn't take the next one`() {
        swiped(900f)
        assertFalse(send(MotionEvent.ACTION_DOWN))
        assertFalse(move(500f))
        assertEquals(listOf(900f), letters.held)
        assertEquals(listOf(false), letters.lifts)
    }

    @Test
    fun `other touches are left alone`() {
        assertFalse(send(MotionEvent.ACTION_DOWN))
        assertFalse(move(500f))
        assertFalse(send(MotionEvent.ACTION_UP))
        assertEquals(emptyList<Boolean>(), letters.lifts)
    }

    @Test
    fun `the finger is level with its letter, and past an end it is the end's`() {
        // A drawer 100 down the screen, its list 200 down that: the column is
        // 1000 high from there, its ten letters on the middle 600 of it.
        val tops = sequenceOf(0, 200, 100, 0)
        fun letterAt(y: Float) = AlphabetMath.position(LetterHold.onColumn(y, tops), 200f, 800f, TEN).toInt()
        assertEquals(0, letterAt(501f))
        assertEquals(1, letterAt(561f))
        assertEquals(9, letterAt(1099f))
        assertEquals(0, letterAt(20f))
        assertEquals(9, letterAt(1900f))
    }

    private companion object {
        const val LATER = 1000L
        const val TEN = 10
    }
}
