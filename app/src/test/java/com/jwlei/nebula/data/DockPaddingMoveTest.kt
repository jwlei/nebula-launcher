package com.jwlei.nebula.data

import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

// The dock background's own top and bottom padding, carried into its icons'.
class DockPaddingMoveTest {

    private fun dock(top: Int?, bottom: Int?, style: DockBgStyle = DockBgStyle.ROUNDED) = SurfaceSpacing.with(
        LauncherPrefs(dock = DockPrefs(dockBgStyle = style, dockPaddingV = 30, dockMargin = 20)), SurfaceId.DOCK
    ) { it.copy(paddingBottom = 4, bgMarginSide = SIDE, bgPaddingTop = top, bgPaddingBottom = bottom) }

    private fun ends(prefs: LauncherPrefs) =
        DockFrame.of(prefs, 1f, edgeToEdge = false, behindNav = false).let { listOf(it.padTop, it.padBottom) }

    @Test
    fun `with nothing set nothing moves`() {
        val prefs = dock(null, null)
        assertSame(prefs, DockPaddingMove.carried(prefs))
    }

    // Drawn 14 over the icons whatever Top padding said, and 12 under them.
    @Test
    fun `a dock keeps the room it showed`() {
        val moved = DockPaddingMove.carried(dock(14, 12))
        assertEquals(listOf(14, 12), ends(moved))
        assertEquals(20, SurfaceSpacing.dockBottomMargin(moved))
        val set = SurfaceSpacing.of(moved, SurfaceId.DOCK)
        assertNull(set.bgPaddingTop)
        assertNull(set.bgPaddingBottom)
        assertSame(moved, DockPaddingMove.carried(moved))
    }

    // The icons were 20 + 12 up, the background reaching 6 further down.
    @Test
    fun `a background past its icons' padding keeps both where they were`() {
        val moved = DockPaddingMove.carried(dock(null, 18))
        assertEquals(listOf(38, 18), ends(moved))
        assertEquals(14, SurfaceSpacing.dockBottomMargin(moved))
    }

    // How high over the screen's bottom or the navigation bar the icons are.
    private fun icons(prefs: LauncherPrefs) = SurfaceSpacing.dockBottomMargin(prefs) + ends(prefs)[1]

    @Test
    fun `the icons stay put past what the margin and the padding go to`() {
        listOf(-16, -12, 0, 30, 48).forEach { reach ->
            assertEquals("$reach", 32, icons(DockPaddingMove.carried(dock(null, reach))))
        }
    }

    // On no margin of its own: the icons are where their padding says.
    @Test
    fun `a dock that rests on something keeps its icons' room`() {
        val resting = SurfaceSpacing.with(dock(null, 0), SurfaceId.DOCK) { it.copy(bgMarginSide = 0) }
        val bars = SearchBarConfig().let {
            it.copy(desktop = it.desktop.copy(placement = SearchBarPlacement.PERSISTENT.name))
        }
        val overBar = dock(null, 0).withSearch { copy(searchBarConfig = bars.encode()) }
        listOf(resting, overBar).forEach { before ->
            val moved = DockPaddingMove.carried(before)
            assertEquals(12, ends(moved)[1])
            assertEquals(20, SurfaceSpacing.dockBottomMargin(moved))
            assertNull(SurfaceSpacing.of(moved, SurfaceId.DOCK).bgPaddingBottom)
        }
    }

    @Test
    fun `one end set leaves the other`() = assertEquals(listOf(0, 12), ends(DockPaddingMove.carried(dock(0, null))))

    @Test
    fun `with no background the icons stay`() {
        val moved = DockPaddingMove.carried(dock(14, 18, DockBgStyle.NONE))
        assertEquals(listOf(30, 4), ends(moved))
    }

    private companion object {
        // In from the sides: not resting on the navigation bar.
        const val SIDE = 10
    }
}
