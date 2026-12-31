package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// How much of the dock its page's preview shows.
class DockPreviewTest {

    @Test
    fun asManyRowsShowAsFit() {
        val rows = listOf(88, 88, 88)
        assertEquals(2, DockRowsFit.rows(rows, around = 24, most = 209))
        assertEquals(2, DockRowsFit.rows(rows, around = 24, most = 200))
        assertEquals(1, DockRowsFit.rows(rows, around = 25, most = 200))
        assertEquals(3, DockRowsFit.rows(rows, around = 24, most = 288))
    }

    @Test
    fun rowsAreCountedFromTheBottomOne() =
        assertEquals(2, DockRowsFit.rows(listOf(60, 60, 100), around = 20, most = 200))

    @Test
    fun theBottomRowAlwaysShows() = assertEquals(1, DockRowsFit.rows(listOf(140, 140), around = 24, most = 104))

    private val change = DockRowsChange()
    private val one = LauncherPrefs(dock = DockPrefs(dockRows = 1))

    @Test
    fun theWholeDockShowsWhileItsRowsAreTheLastChange() {
        change.follow(one)
        assertFalse(change.shown)
        change.follow(one.withDock { copy(dockRows = 3) })
        assertTrue(change.shown)
        change.follow(one.withDock { copy(dockRows = 3) })
        assertTrue(change.shown)
        change.follow(one.withDock { copy(dockRows = 3, dockCount = 6) })
        assertFalse(change.shown)
    }

    // Between rows the folded dock doesn't show, so the expanded one is drawn.
    @Test
    fun rowSpacingShowsTheExpandedDock() {
        val folding = LauncherPrefs(dock = DockPrefs(dockRows = 1, dockExpandable = true, dockExpandedRows = 3))
        change.follow(folding)
        change.follow(SurfaceSpacing.with(folding, SurfaceId.DOCK) { it.copy(gap = 12) })
        assertTrue(change.shown)
        assertTrue(change.expanded)
    }

    @Test
    fun foldingThePreviewEndsIt() {
        change.follow(one)
        change.follow(one.withDock { copy(dockRows = 2) })
        change.fold()
        assertFalse(change.shown)
        change.follow(one.withDock { copy(dockRows = 2) })
        assertFalse(change.shown)
        change.follow(one.withDock { copy(dockRows = 3) })
        assertTrue(change.shown)
    }

    @Test
    fun anotherPageEndsIt() {
        change.follow(one)
        change.follow(one.withDock { copy(dockRows = 2) })
        change.follow(null)
        assertFalse(change.shown)
        change.follow(one)
        assertFalse(change.shown)
    }

    @Test
    fun theFoldedDockIsWhatItDraws() {
        val folded = one.withDock { copy(dockRows = 2, dockExpandable = true, dockExpandedRows = 5) }
        change.follow(folded)
        assertEquals(2, change.rows(folded))
        // Another fold: the whole folded dock, not the expanded one.
        val higher = folded.withDock { copy(dockRows = 3) }
        change.follow(higher)
        assertTrue(change.shown)
        assertFalse(change.expanded)
        assertEquals(3, change.rows(higher))
    }

    @Test
    fun theExpandedDockShowsWhileItsRowsAreTheLastChange() {
        val folded = one.withDock { copy(dockRows = 2, dockExpandable = true, dockExpandedRows = 3) }
        change.follow(folded)
        val expands = folded.withDock { copy(dockExpandedRows = 4) }
        change.follow(expands)
        assertTrue(change.shown)
        assertTrue(change.expanded)
        assertEquals(4, change.rows(expands))
        val other = expands.withDock { copy(dockCount = 6) }
        change.follow(other)
        assertFalse(change.expanded)
        assertEquals(2, change.rows(other))
    }

    @Test
    fun expandableDockTurnedOffShowsFolded() {
        change.follow(expandable)
        val off = expandable.withDock { copy(dockExpandable = false) }
        change.follow(off)
        assertTrue(change.shown)
        assertFalse(change.expanded)
        assertEquals(2, change.rows(off))
    }

    @Test
    fun foldingThePreviewFoldsItsDock() {
        change.follow(expandable)
        val more = expandable.withDock { copy(dockExpandedRows = 5) }
        change.follow(more)
        assertEquals(5, change.rows(more))
        change.fold()
        assertEquals(2, change.rows(more))
    }

    private val expandable = one.withDock { copy(dockRows = 2, dockExpandable = true, dockExpandedRows = 4) }

    @Test
    fun expandableDockTurnedOnShowsTheExpandedDock() {
        val off = expandable.withDock { copy(dockExpandable = false) }
        change.follow(off)
        assertEquals(2, change.rows(off))
        change.follow(expandable)
        assertTrue(change.expanded)
        assertEquals(4, change.rows(expandable))
    }

    @Test
    fun whatIsBehindTheExpandedDockShowsWithIt() {
        change.follow(expandable)
        for (behind in listOf(
            expandable.withDock { copy(dockBehindDim = 70) }, expandable.withDock { copy(dockBehindBlur = 30) }
        )) {
            change.fold()
            change.follow(behind)
            assertTrue(change.expanded)
            assertEquals(4, change.rows(behind))
        }
        // Close after launching shows in neither.
        change.follow(expandable.withDock { copy(dockBehindBlur = 30, dockCloseOnLaunch = false) })
        assertFalse(change.expanded)
    }

    @Test
    fun dockRowsRaisedShowsTheFoldedDockThoughTheExpandedSizeIsPushed() {
        change.follow(expandable)
        val raised = expandable.withDock { copy(dockRows = 4, dockExpandedRows = 5) }
        change.follow(raised)
        assertTrue(change.shown)
        assertFalse(change.expanded)
        assertEquals(4, change.rows(raised))
    }
}
