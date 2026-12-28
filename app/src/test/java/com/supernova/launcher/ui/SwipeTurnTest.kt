package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SwipeTurnTest {

    private val left = -1f
    private val right = 1f

    private fun side(moved: Float, velocity: Float = 0f, setOut: Float) =
        SwipeTurn.side(moved, velocity, setOut, far = 500f)

    @Test
    fun `a fling or a far move the way it set out turns that way`() {
        assertEquals(-1, side(moved = -80f, velocity = -900f, setOut = left))
        assertEquals(1, side(moved = 80f, velocity = 900f, setOut = right))
        assertEquals(-1, side(moved = -600f, setOut = left))
        assertEquals(0, side(moved = -400f, setOut = left))
    }

    @Test
    fun `brought back at speed it stays, short of the start, on it or past it`() {
        for (moved in listOf(-200f, -20f, 0f, 20f, 200f)) {
            assertEquals("$moved", 0, side(moved, velocity = 900f, setOut = left))
            assertEquals("$moved", 0, side(-moved, velocity = -900f, setOut = right))
        }
    }

    @Test
    fun `brought far past its start it turns there, at speed or not`() {
        assertEquals(1, side(moved = 600f, velocity = 900f, setOut = left))
        assertEquals(1, side(moved = 600f, setOut = left))
    }

    // A press that caught the pages still moving can be lifted in the slop.
    @Test
    fun `a fling that never set out goes the way it flew`() {
        assertEquals(1, side(moved = 10f, velocity = 900f, setOut = 0f))
    }

    @Test
    fun `the way it set out is the first past the slop`() {
        val setOut = SwipeSetOut(slop = 16)
        setOut.down(100f)
        setOut.move(110f)
        assertEquals(0f, setOut.way)
        setOut.move(80f)
        setOut.move(300f)
        assertEquals(left, setOut.way)
        setOut.down(300f)
        assertEquals(0f, setOut.way)
    }
}
