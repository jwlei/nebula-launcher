package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.MenuHintMath.Edge
import com.supernova.launcher.ui.MenuHintMath.Hidden
import com.supernova.launcher.ui.MenuHintMath.Thumb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MenuScrollHintTest {

    @Test
    fun theHintIsOnAndASoftEdgeUntilTurnedOff() {
        assertEquals(MenuHintLook.SOFT_EDGE, MenuHintLook.of(LauncherPrefs()))
        assertNull(MenuHintLook.of(DrawerExtras.with(LauncherPrefs()) { copy(menuScrollHint = false) }))
    }

    @Test
    fun aMenuThatFitsHasNothingPastItsEdges() {
        assertFalse(MenuHintMath.hidden(scrolled = 0, height = 500, rows = 500).any)
        assertFalse(MenuHintMath.hidden(scrolled = 0, height = 500, rows = 300).any)
    }

    @Test
    fun eachEdgeHasTheRowsScrolledPastIt() {
        assertEquals(Hidden(above = 0, below = 300), MenuHintMath.hidden(scrolled = 0, height = 500, rows = 800))
        assertEquals(Hidden(above = 100, below = 200), MenuHintMath.hidden(scrolled = 100, height = 500, rows = 800))
        assertEquals(Hidden(above = 300, below = 0), MenuHintMath.hidden(scrolled = 300, height = 500, rows = 800))
    }

    // Rows that went (a notification swiped away) leave it scrolled too far
    // until its next layout.
    @Test
    fun scrolledPastItsEndIsAtItsEnd() {
        assertEquals(Hidden(above = 50, below = 0), MenuHintMath.hidden(scrolled = 200, height = 500, rows = 550))
    }

    @Test
    fun anEdgeTakesNoMoreThanIsHiddenPastIt() {
        assertEquals(Edge(cut = 0f, fade = 28f), MenuHintMath.edge(hidden = 300, cut = 0f, fade = 28f))
        assertEquals(Edge(cut = 0f, fade = 7f), MenuHintMath.edge(hidden = 7, cut = 0f, fade = 28f))
        assertEquals(Edge(cut = 0f, fade = 0f), MenuHintMath.edge(hidden = 0, cut = 0f, fade = 28f))
        assertEquals(Edge(cut = 5f, fade = 0f), MenuHintMath.edge(hidden = 5, cut = 20f, fade = 0f))
        // Both of them, in step.
        assertEquals(Edge(cut = 5f, fade = 10f), MenuHintMath.edge(hidden = 15, cut = 10f, fade = 20f))
        assertEquals(Edge(cut = 0f, fade = 0f), MenuHintMath.edge(hidden = 300, cut = 0f, fade = 0f))
    }

    @Test
    fun theArrowIsGoneBeforeTheEndIsReached() {
        assertEquals(1f, MenuHintMath.shade(hidden = 100, gone = 10f))
        assertEquals(0.5f, MenuHintMath.shade(hidden = 15, gone = 10f))
        assertEquals(0f, MenuHintMath.shade(hidden = 10, gone = 10f))
        assertEquals(0f, MenuHintMath.shade(hidden = 0, gone = 10f))
    }

    // The arrow in the middle of 8, 3 either way: nothing shows for 3 past it.
    @Test
    fun rowsThatFadeAreGoneUnderTheArrowAndComeInBeyondIt() {
        val cut = MenuHintMath.ground(at = 8f, reach = 3f, gap = 3f)
        assertEquals(14f, cut)
        assertEquals(Edge(cut = 14f, fade = 16f), MenuHintMath.edge(hidden = 300, cut, fade = 16f))
        assertEquals(Edge(cut = 14f, fade = 16f), MenuHintMath.edge(hidden = 30, cut, fade = 16f))
        assertEquals(Edge(cut = 7f, fade = 8f), MenuHintMath.edge(hidden = 15, cut, fade = 16f))
        assertEquals(Edge(cut = 0f, fade = 0f), MenuHintMath.edge(hidden = 0, cut, fade = 16f))
    }

    @Test
    fun theArrowNeverShowsOverARow() {
        val farSide = 11f
        val cut = MenuHintMath.ground(at = 8f, reach = 3f, gap = 3f)
        val gone = MenuHintMath.hiddenFor(farSide, cut, fade = 16f)
        for (hidden in 0..100) {
            val shown = MenuHintMath.shade(hidden, gone, over = 10f) > 0f
            if (shown) assertTrue(MenuHintMath.edge(hidden, cut, fade = 16f).cut >= farSide, "with $hidden hidden")
        }
        assertEquals(1f, MenuHintMath.shade(hidden = 36, gone, over = 10f), "with a row hidden")
        assertEquals(0f, MenuHintMath.hiddenFor(farSide, cut = 0f, fade = 16f))
    }

    @Test
    fun theThumbIsTheShareInViewAndGoesFromEndToEnd() {
        fun thumb(above: Int, below: Int) = MenuHintMath.thumb(400f, height = 500, Hidden(above, below), shortest = 24f)
        assertEquals(Thumb(top = 0f, length = 200f), thumb(0, 500))
        assertEquals(Thumb(top = 100f, length = 200f), thumb(250, 250))
        assertEquals(Thumb(top = 200f, length = 200f), thumb(500, 0))
    }

    @Test
    fun theThumbIsNeverTooShortToSeeNorLongerThanItsTrack() {
        assertEquals(24f, MenuHintMath.thumb(100f, height = 100, Hidden(0, 9_900), shortest = 24f).length)
        assertEquals(10f, MenuHintMath.thumb(10f, height = 100, Hidden(0, 9_900), shortest = 24f).length)
    }
}
