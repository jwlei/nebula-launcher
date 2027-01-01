package com.jwlei.nebula.ui

import com.jwlei.nebula.ui.theme.ContrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// How faint a locked row's label gets (LockedLook.strength).
class LockedLookTest {

    @Test
    fun `strong text fades as far as it goes`() {
        assertEquals(0.6f, LockedLook.strength(WHITE, DARK), 0f)
        assertEquals(0.6f, LockedLook.strength(INK, WHITE), 0f)
    }

    @Test
    fun `weaker text fades less, and can still be read`() {
        val grey = 0xFF767676.toInt()
        val strength = LockedLook.strength(grey, WHITE)
        assertTrue("$strength", strength > 0.6f && strength < 1f)
        val drawn = ContrastRatio.mix(WHITE, grey, strength)
        assertTrue(ContrastRatio.of(drawn, WHITE) >= ContrastRatio.TEXT_MIN)
    }

    @Test
    fun `text that is see-through already counts as it is drawn`() {
        val faint = (INK and 0xFFFFFF) or (0x99 shl 24)
        assertTrue(LockedLook.strength(faint, WHITE) > LockedLook.strength(INK, WHITE))
    }

    @Test
    fun `text below the limit to begin with isn't faded at all`() {
        assertEquals(1f, LockedLook.strength(0xFFC0C0C0.toInt(), WHITE), 0f)
    }

    @Test
    fun `on the bare wallpaper it stays stronger`() {
        assertEquals(0.7f, LockedLook.strength(WHITE, 0x10202020), 0f)
    }

    private companion object {
        const val WHITE = -1
        const val DARK = 0xFF202426.toInt()
        const val INK = 0xFF11161D.toInt()
    }
}
