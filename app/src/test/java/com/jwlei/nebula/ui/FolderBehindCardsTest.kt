package com.jwlei.nebula.ui

import com.jwlei.nebula.ui.FolderBehind.Strength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The shade behind a folder, as another opens in its place.
class FolderBehindCardsTest {

    private class Shade(var full: Strength) : FolderBehindCards.Shade {
        override var isUp = false
        val told = mutableListOf<String>()

        override fun show() {
            isUp = true
            told += "show"
        }

        override fun fadeIn(durationMs: Long) {
            told += "in"
        }

        override fun fadeOut(durationMs: Long) {
            told += "out"
        }

        override fun clear(durationMs: Long) {
            told += "clear"
        }

        override fun dismiss() {
            isUp = false
            told += "gone"
        }

        override fun turnTo(strength: Strength) {
            full = strength
            told += "turn"
        }
    }

    private val made = mutableListOf<Shade>()
    private val cards = FolderBehindCards { strength -> Shade(strength).also(made::add) }

    private fun open(strength: Strength = DARK) = cards.next(strength)?.apply {
        show()
        fadeIn(MS)
    }

    @Test
    fun `a card out of the way keeps its shade to come back to`() {
        val card = open()
        card?.clear(MS)
        assertTrue(made.single().isUp)
        card?.fadeIn(MS)
        assertEquals(listOf("show", "in", "clear", "in"), made.single().told)
    }

    @Test
    fun `a folder opened in another's place takes over its shade`() {
        val outer = open()
        outer?.fadeOut(MS)
        val inner = open(LIGHT)
        // The outer card's window goes a while after.
        outer?.dismiss()

        assertEquals(1, made.size)
        assertEquals(listOf("show", "in", "out", "turn", "in"), made.single().told)
        assertEquals(LIGHT, made.single().full)

        inner?.fadeOut(MS)
        inner?.dismiss()
        assertEquals(listOf("out", "gone"), made.single().told.takeLast(2))
    }

    @Test
    fun `a folder opened once the last is gone has a shade of its own`() {
        open()?.apply {
            fadeOut(MS)
            dismiss()
        }
        open()
        assertEquals(2, made.size)
        assertEquals(listOf("show", "in"), made.last().told)
    }

    @Test
    fun `one still open keeps its shade, and closes it`() {
        val under = open()
        open()
        assertEquals(2, made.size)
        under?.dismiss()
        assertEquals("gone", made.first().told.last())
        assertTrue(made.last().isUp)
    }

    @Test
    fun `with nothing behind the next, the last one goes on fading`() {
        val outer = open()
        outer?.fadeOut(MS)
        assertNull(open(Strength.NONE))
        outer?.dismiss()
        assertEquals(listOf("show", "in", "out", "gone"), made.single().told)
    }

    // From one folder's to the next's, never lighter than the lighter of them.
    @Test
    fun `between two amounts it goes straight from one to the other`() {
        val parts = (0..10).map { DARK.towards(LIGHT, it / 10f) }
        assertEquals(DARK, parts.first())
        assertEquals(LIGHT, parts.last())
        assertTrue(parts.all { it.shade in LIGHT.shade..DARK.shade && it.radiusPx in DARK.radiusPx..LIGHT.radiusPx })
        assertEquals(List(11) { DARK }, (0..10).map { DARK.towards(DARK, it / 10f) })
    }

    private companion object {
        const val MS = 200L
        val DARK = Strength(shade = 179, radiusPx = 0)
        val LIGHT = Strength(shade = 76, radiusPx = 40)
    }
}
