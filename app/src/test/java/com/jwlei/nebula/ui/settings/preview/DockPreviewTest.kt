package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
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
        val folded = one.withDock { copy(dockRows = 2, dockExpandedRows = 5) }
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
        val folded = one.withDock { copy(dockRows = 2) }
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
    fun aDockSetNotToExpandShowsFolded() {
        val expands = one.withDock { copy(dockRows = 2, dockExpandedRows = 4) }
        change.follow(expands)
        val off = expands.withDock { copy(dockExpandedRows = 0) }
        change.follow(off)
        assertTrue(change.shown)
        assertFalse(change.expanded)
        assertEquals(2, change.rows(off))
    }

    @Test
    fun foldingThePreviewFoldsItsDock() {
        val folded = one.withDock { copy(dockRows = 2) }
        change.follow(folded)
        val expands = folded.withDock { copy(dockExpandedRows = 5) }
        change.follow(expands)
        change.fold()
        assertEquals(2, change.rows(expands))
    }
}
