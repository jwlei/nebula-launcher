package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A name 200 wide that goes down to 180 with its letters at their closest.
class LabelSqueezeTest {

    private fun spacing(room: Float) = LabelSqueeze.spacing(natural = 200f, closest = 180f, room = room)

    @Test
    fun `a name that fits keeps its own spacing`() {
        assertEquals(0f, spacing(room = 240f))
    }

    @Test
    fun `a name a little too wide is squeezed by what it is over, and no more`() {
        // Half of the 20 there is to gain, the pixel of slack included.
        assertEquals(LabelSqueeze.CLOSEST / 2, spacing(room = 191f)!!, 0.0001f)
        assertTrue(spacing(room = 198f)!! > spacing(room = 185f)!!)
    }

    @Test
    fun `the letters go no closer than the closest`() {
        assertEquals(LabelSqueeze.CLOSEST, spacing(room = 181f)!!, 0.0001f)
    }

    @Test
    fun `a name too wide even then is left to fade`() {
        assertNull(spacing(room = 180f))
        assertNull(spacing(room = 100f))
    }

    // A script whose letters join takes no spacing: both widths are the same.
    @Test
    fun `a name spacing does nothing for is left to fade`() {
        assertNull(LabelSqueeze.spacing(natural = 200f, closest = 200f, room = 195f))
    }
}
