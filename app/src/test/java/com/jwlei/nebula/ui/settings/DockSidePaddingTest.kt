package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The dock's Side padding, one row over the two values that were a row each
// (Horizontal padding and the icons' Side margin).
class DockSidePaddingTest {

    private fun dock(
        background: DockBgStyle = DockBgStyle.ROUNDED,
        padding: Int = 0,
        margin: Int = 10,
        ownSide: Int? = 0
    ): LauncherPrefs = SurfaceSpacing.with(
        LauncherPrefs(dock = DockPrefs(dockBgStyle = background, dockPaddingH = padding, dockMargin = margin)),
        SurfaceId.DOCK
    ) { it.copy(bgMarginSide = ownSide) }

    // All of the dock that shows: its frame at two px a dp, its background's
    // side and its gap to the screen's bottom.
    private fun drawn(prefs: LauncherPrefs): List<Int> {
        val side = DockFrame.bgSide(prefs)
        val frame = DockFrame.of(prefs, 2f, edgeToEdge = side == 0, behindNav = false)
        return listOf(
            frame.margin, frame.padSide, frame.padTop, frame.padBottom, frame.lift, side,
            SurfaceSpacing.dockBottomMargin(prefs)
        )
    }

    @Test
    fun itReadsWhatHoldsTheIconsIn() {
        assertEquals(26, DockSidePadding.of(dock(padding = 6, margin = 20)))
        // The margin counts under a background only, once that has a side of its own.
        assertEquals(6, DockSidePadding.of(dock(background = DockBgStyle.NONE, padding = 6, margin = 20)))
        assertEquals(6, DockSidePadding.of(dock(padding = 6, margin = 20, ownSide = null)))
        assertEquals(0, DockSidePadding.of(LauncherPrefs()))
    }

    // Whatever a dock from before has stored, the row's value written back
    // draws the same dock.
    @Test
    fun theValueItReadsDrawsTheSameDock() {
        val docks = DockBgStyle.entries.flatMap { background ->
            listOf(0, 8, 48).flatMap { padding ->
                listOf(0, 10, 96).flatMap { margin ->
                    listOf(null, 0, 12, 96).map { ownSide -> dock(background, padding, margin, ownSide) }
                }
            }
        }
        docks.forEach { before ->
            val after = DockSidePadding.with(before, DockSidePadding.of(before))
            assertEquals(drawn(before), drawn(after), "$before")
            assertEquals(DockSidePadding.of(before), DockSidePadding.of(after))
        }
    }

    // Moved, it is the icons' alone: the background and the bottom margin stay.
    @Test
    fun movingItMovesTheIconsAlone() {
        val moved = DockSidePadding.with(dock(padding = 6, margin = 20, ownSide = 8), 30)

        assertEquals(30, DockSidePadding.of(moved))
        assertEquals(8, DockFrame.bgSide(moved))
        assertEquals(20, SurfaceSpacing.dockBottomMargin(moved))
    }

    // One value once it is set: a background switched on or off keeps it.
    @Test
    fun setItIsTheSameWithAndWithoutABackground() {
        val bare = DockSidePadding.with(dock(background = DockBgStyle.NONE, margin = 20, ownSide = 8), 12)

        assertEquals(12, DockSidePadding.of(bare))
        assertEquals(12, DockSidePadding.of(bare.withDock { copy(dockBgStyle = DockBgStyle.ROUNDED) }))
    }

    // A margin waiting for a background goes with a reset, though the row
    // reads 0 already, and an Undo brings it back.
    @Test
    fun aResetTakesTheWaitingMarginAndAnUndoReturnsIt() {
        val before = dock(background = DockBgStyle.NONE, margin = 20, ownSide = 8)
        val fresh = LauncherPrefs()
        assertTrue(DockSidePadding.differs(before, fresh))

        val reset = DockSidePadding.copied(from = fresh, onto = before)
        assertFalse(DockSidePadding.differs(reset, fresh))
        assertEquals(0, DockSidePadding.of(reset.withDock { copy(dockBgStyle = DockBgStyle.ROUNDED) }))

        val undone = DockSidePadding.copied(from = before, onto = reset)
        assertEquals(20, DockSidePadding.of(undone.withDock { copy(dockBgStyle = DockBgStyle.ROUNDED) }))
        assertEquals(20, SurfaceSpacing.dockBottomMargin(undone))
    }
}
